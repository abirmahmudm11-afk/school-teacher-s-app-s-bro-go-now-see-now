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

    fun authStateFlow(auth: FirebaseAuth = Firebase.auth): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        auth.addAuthStateListener(listener)
        trySend(auth.currentUser)
        awaitClose { auth.removeAuthStateListener(listener) }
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
            Log.w("Auth", "Auto sign-in cancelled: ${e.message}", e)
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
            Log.w("Auth", "Google sign-in cancelled or dismissed: ${e.message}", e)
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
            runCatching {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            }.onFailure {
                Log.w(TAG, "CredentialManager clearCredentialState warning", it)
            }
            Firebase.auth.signOut()
        }
    }
}
