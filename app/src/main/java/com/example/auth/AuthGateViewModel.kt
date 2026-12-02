package com.example.auth

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.SchoolDatabase
import com.example.data.local.UserEntity
import com.example.data.remote.FirebaseSchoolDataSource
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class AuthGateState(
    val firebaseUser: FirebaseUser? = Firebase.auth.currentUser,
    val verifiedStaff: UserEntity? = null,
    val isSigningIn: Boolean = false,
    val isVerifyingAccess: Boolean = false,
    val emailLinkSentTo: String? = null,
    val authError: String? = null,
    val autoSignInAttempted: Boolean = false
)

class AuthGateViewModel(application: Application) : AndroidViewModel(application) {
    private val db = SchoolDatabase.getInstance(application)
    private val remoteDataSource = FirebaseSchoolDataSource(application)
    private val verifyMutex = Mutex()
    private var verifiedUid: String? = null
    private var lastHandledAuthLink: String? = null

    private val _authState = MutableStateFlow(
        AuthGateState(
            firebaseUser = Firebase.auth.currentUser,
            emailLinkSentTo = FirebaseAuthHelper.getPendingEmail(application)
        )
    )
    val authState: StateFlow<AuthGateState> = _authState.asStateFlow()

    init {
        viewModelScope.launch {
            FirebaseAuthHelper.authStateFlow().collect { user ->
                _authState.update { it.copy(firebaseUser = user) }
                if (user == null) {
                    verifiedUid = null
                    _authState.update { it.copy(verifiedStaff = null, isVerifyingAccess = false) }
                } else {
                    verifySignedInUser(user)
                }
            }
        }
    }

    fun tryAutoSignIn(activity: Activity) {
        if (_authState.value.autoSignInAttempted || _authState.value.firebaseUser != null) return
        _authState.update { it.copy(autoSignInAttempted = true) }
        viewModelScope.launch {
            val result = FirebaseAuthHelper.attemptAutoSignIn(activity)
            val user = result.getOrNull()
            if (user != null) {
                verifySignedInUser(user)
            }
        }
    }

    fun sendEmailSignInLink(email: String) {
        if (_authState.value.isSigningIn || _authState.value.isVerifyingAccess) return
        _authState.update { it.copy(isSigningIn = true, authError = null) }
        viewModelScope.launch {
            val result = FirebaseAuthHelper.sendEmailSignInLink(getApplication(), email)
            result.onSuccess { cleanEmail ->
                _authState.update {
                    it.copy(
                        isSigningIn = false,
                        emailLinkSentTo = cleanEmail,
                        authError = null
                    )
                }
            }.onFailure { err ->
                _authState.update {
                    it.copy(
                        isSigningIn = false,
                        authError = err.localizedMessage ?: "ইমেইল সাইন-ইন লিংক পাঠানো যায়নি"
                    )
                }
            }
        }
    }

    fun handleIncomingAuthIntent(intent: Intent?) {
        val link = intent?.data?.toString() ?: return
        if (link == lastHandledAuthLink) return
        if (!Firebase.auth.isSignInWithEmailLink(link)) return
        lastHandledAuthLink = link
        verifyPastedEmailLink(_authState.value.emailLinkSentTo.orEmpty(), link)
    }

    fun verifyPastedEmailLink(email: String, link: String) {
        if (_authState.value.isSigningIn || _authState.value.isVerifyingAccess) return
        val cleanLink = link.trim()
        if (cleanLink.isBlank()) {
            _authState.update { it.copy(authError = "ইমেইলে প্রাপ্ত সাইন-ইন লিংকটি দিন") }
            return
        }
        _authState.update { it.copy(isSigningIn = true, authError = null) }
        viewModelScope.launch {
            val result = FirebaseAuthHelper.completeEmailLinkSignIn(
                context = getApplication(),
                link = cleanLink,
                fallbackEmail = email.ifBlank { _authState.value.emailLinkSentTo }
            )
            result.onSuccess { user ->
                _authState.update { it.copy(isSigningIn = false, emailLinkSentTo = null) }
                verifySignedInUser(user)
            }.onFailure { err ->
                _authState.update {
                    it.copy(
                        isSigningIn = false,
                        authError = err.localizedMessage ?: "ইমেইল লিংক যাচাই করা যায়নি"
                    )
                }
            }
        }
    }

    fun signInWithGoogle(activity: Activity) {
        if (_authState.value.isSigningIn || _authState.value.isVerifyingAccess) return
        _authState.update { it.copy(isSigningIn = true, authError = null) }
        viewModelScope.launch {
            val result = FirebaseAuthHelper.onGoogleSignInClicked(activity)
            result.onSuccess { user ->
                _authState.update { it.copy(isSigningIn = false, emailLinkSentTo = null) }
                verifySignedInUser(user)
            }.onFailure { err ->
                val message = if (err is SignInCancelledException) null else (err.localizedMessage ?: "Google লগইন ব্যর্থ হয়েছে")
                _authState.update {
                    it.copy(
                        isSigningIn = false,
                        authError = message
                    )
                }
            }
        }
    }

    private suspend fun verifySignedInUser(user: FirebaseUser) {
        verifyMutex.withLock {
            if (Firebase.auth.currentUser?.uid != user.uid) return
            if (verifiedUid == user.uid && _authState.value.verifiedStaff != null) return

            _authState.update { it.copy(isVerifyingAccess = true, authError = null) }
            val localUsers = runCatching { db.userDao().observeAllUsers().first() }.getOrDefault(emptyList())
            val staffResult = remoteDataSource.verifyAndResolveStaff(user, localUsers)
            staffResult.onSuccess { staffUser ->
                verifiedUid = user.uid
                db.userDao().upsertUser(staffUser)
                _authState.update {
                    it.copy(
                        verifiedStaff = staffUser,
                        isVerifyingAccess = false,
                        emailLinkSentTo = null,
                        authError = null
                    )
                }
            }.onFailure { err ->
                verifiedUid = null
                val deniedMsg = err.localizedMessage
                    ?: "এই ইমেইল বিদ্যালয়ের অনুমোদিত তালিকায় নেই।"
                FirebaseAuthHelper.signOut(getApplication())
                _authState.update {
                    it.copy(
                        firebaseUser = null,
                        verifiedStaff = null,
                        isVerifyingAccess = false,
                        authError = deniedMsg
                    )
                }
            }
        }
    }

    fun clearError() {
        _authState.update { it.copy(authError = null) }
    }

    fun resetEmailLink() {
        FirebaseAuthHelper.clearPendingEmail(getApplication())
        _authState.update { it.copy(emailLinkSentTo = null, authError = null) }
    }

    fun signOut(context: Context, onBeforeSignOut: () -> Unit = {}) {
        viewModelScope.launch {
            verifiedUid = null
            FirebaseAuthHelper.signOut(context, onBeforeSignOut)
            _authState.update {
                it.copy(
                    firebaseUser = null,
                    verifiedStaff = null,
                    isSigningIn = false,
                    isVerifyingAccess = false,
                    emailLinkSentTo = null
                )
            }
        }
    }
}
