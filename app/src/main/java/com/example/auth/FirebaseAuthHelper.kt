package com.example.auth

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.ActionCodeSettings
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class SignInCancelledException : Exception("লগইন বাতিল করা হয়েছে")

class UnauthorizedStaffException(val email: String) :
    Exception("এই ইমেইল ($email) বিদ্যালয়ের অনুমোদিত শিক্ষক বা কর্মকর্তা তালিকায় নেই।")

object FirebaseAuthHelper {
    private const val TAG = "FirebaseAuthHelper"
    private const val AUTH_PREFS = "auth_prefs"
    private const val KEY_PENDING_EMAIL = "pending_email_link"
    private const val EMAIL_LINK_URL = "https://school-connect-3deaf.firebaseapp.com/emailSignIn"

    fun authStateFlow(auth: FirebaseAuth = Firebase.auth): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        auth.addAuthStateListener(listener)
        trySend(auth.currentUser)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    fun getPendingEmail(context: Context): String? {
        return context.getSharedPreferences(AUTH_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_PENDING_EMAIL, null)
            ?.trim()
            ?.takeIf { it.isNotBlank() }
    }

    fun clearPendingEmail(context: Context) {
        savePendingEmail(context, null)
    }

    private fun savePendingEmail(context: Context, email: String?) {
        val editor = context.getSharedPreferences(AUTH_PREFS, Context.MODE_PRIVATE).edit()
        if (email.isNullOrBlank()) {
            editor.remove(KEY_PENDING_EMAIL)
        } else {
            editor.putString(KEY_PENDING_EMAIL, email.trim().lowercase())
        }
        editor.apply()
    }

    suspend fun sendEmailSignInLink(context: Context, email: String): Result<String> {
        val cleanEmail = email.trim().lowercase()
        if (cleanEmail.isBlank() || !android.util.Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            return Result.failure(IllegalArgumentException("সঠিক ইমেইল ঠিকানা লিখুন"))
        }
        return try {
            val actionCodeSettings = ActionCodeSettings.newBuilder()
                .setUrl(EMAIL_LINK_URL)
                .setHandleCodeInApp(true)
                .setAndroidPackageName(context.packageName, true, null)
                .build()
            Firebase.auth.sendSignInLinkToEmail(cleanEmail, actionCodeSettings).await()
            savePendingEmail(context, cleanEmail)
            Result.success(cleanEmail)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to send email sign-in link", e)
            Result.failure(IllegalStateException("ইমেইল লিংক পাঠানো যায়নি: ${e.localizedMessage ?: "Firebase Console-এ Email link সক্রিয় আছে কি না যাচাই করুন"}"))
        }
    }

    suspend fun completeEmailLinkSignIn(
        context: Context,
        link: String,
        fallbackEmail: String? = null
    ): Result<FirebaseUser> {
        val cleanLink = link.trim()
        if (!Firebase.auth.isSignInWithEmailLink(cleanLink)) {
            return Result.failure(IllegalArgumentException("বৈধ সাইন-ইন লিংক নয়"))
        }
        val email = (getPendingEmail(context) ?: fallbackEmail?.trim()?.lowercase())
            ?.takeIf { it.isNotBlank() }
            ?: return Result.failure(IllegalStateException("ইমেইল ঠিকানা পাওয়া যায়নি; অনুগ্রহ করে আবার ইমেইল লিখুন।"))
        return try {
            val authResult = Firebase.auth.signInWithEmailLink(email, cleanLink).await()
            val user = authResult.user
                ?: return Result.failure(IllegalStateException("ইমেইল সাইন-ইন সম্পন্ন হয়নি"))
            runCatching { user.getIdToken(true).await() }
            savePendingEmail(context, null)
            Result.success(user)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Email link sign-in failed", e)
            Result.failure(IllegalStateException("ইমেইল লিংক যাচাই ব্যর্থ হয়েছে: ${e.localizedMessage ?: "লিংকটির মেয়াদ শেষ বা অবৈধ"}"))
        }
    }

    suspend fun attemptAutoSignIn(activity: Activity): Result<FirebaseUser?> {
        return try {
            val webClientId = activity.getString(R.string.default_web_client_id)
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(true)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val credentialManager = CredentialManager.create(activity)
            val response = credentialManager.getCredential(activity, request)
            val credential = response.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
                val authResult = Firebase.auth.signInWithCredential(firebaseCredential).await()
                Result.success(authResult.user)
            } else {
                Result.success(null)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: NoCredentialException) {
            Log.d(TAG, "No authorized Google credentials available for silent sign-in")
            Result.success(null)
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Auto sign-in cancelled", e)
            Result.success(null)
        } catch (e: Exception) {
            Log.w(TAG, "Silent auto sign-in skipped", e)
            Result.success(null)
        }
    }

    suspend fun onGoogleSignInClicked(activity: Activity): Result<FirebaseUser> {
        return try {
            val webClientId = activity.getString(R.string.default_web_client_id)
            val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(webClientId)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(signInWithGoogleOption)
                .build()

            val credentialManager = CredentialManager.create(activity)
            val response = credentialManager.getCredential(activity, request)
            val credential = response.credential

            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
                val authResult = Firebase.auth.signInWithCredential(firebaseCredential).await()
                val user = authResult.user
                    ?: return Result.failure(IllegalStateException("Google সাইন-ইন সম্পন্ন হয়নি"))
                Result.success(user)
            } else {
                Result.failure(IllegalStateException("অসমর্থিত Google ক্রেডেনশিয়াল ধরন"))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google sign-in cancelled by user", e)
            Result.failure(SignInCancelledException())
        } catch (e: NoCredentialException) {
            Log.w(TAG, "No Google account available on device", e)
            Result.failure(IllegalStateException("এই ডিভাইসে কোনো Google অ্যাকাউন্ট লগইন করা নেই বা OAuth কনফিগারেশন অনুপস্থিত।"))
        } catch (e: GetCredentialException) {
            Log.e(TAG, "Credential Manager error during Google sign-in", e)
            Result.failure(IllegalStateException("Google লগইন ব্যর্থ হয়েছে: ${e.localizedMessage ?: "পুনরায় চেষ্টা করুন"}"))
        } catch (e: Exception) {
            Log.e(TAG, "Firebase Google sign-in failed", e)
            Result.failure(IllegalStateException("ফায়ারবেস লগইন ত্রুটি: ${e.localizedMessage ?: "পুনরায় চেষ্টা করুন"}"))
        }
    }

    suspend fun signOut(
        context: Context,
        onBeforeSignOut: () -> Unit = {}
    ) {
        withContext(NonCancellable) {
            runCatching { onBeforeSignOut() }
            savePendingEmail(context, null)
            runCatching {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            }.onFailure {
                Log.w(TAG, "CredentialManager clearCredentialState warning", it)
            }
            Firebase.auth.signOut()
        }
    }
}
