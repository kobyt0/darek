package com.yourpackage.name

import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {
    
    private lateinit var auth: FirebaseAuth
    
    companion object {
        private const val TAG = "MainActivity"
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        
        // Initialize Firebase Auth
        auth = FirebaseAuth.getInstance()
        
        // Verify App Check is working
        verifyAppCheck()
    }
    
    /**
     * Verifies that App Check is properly configured and working
     * This should be called on app startup to ensure everything is set up correctly
     */
    private fun verifyAppCheck() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                Log.d(TAG, "Requesting App Check token...")
                
                // Request an App Check token
                val appCheckToken = FirebaseAppCheck.getInstance()
                    .getAppCheckToken(false) // false = use cached token if available
                    .await()
                
                // Success!
                val tokenPreview = appCheckToken.token.take(20) + "..."
                Log.d(TAG, "✓ App Check token obtained successfully!")
                Log.d(TAG, "Token preview: $tokenPreview")
                Log.d(TAG, "App Check is working correctly!")
                
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@MainActivity,
                        "✓ App Check is working!",
                        Toast.LENGTH_LONG
                    ).show()
                }
                
            } catch (e: Exception) {
                // Failed - log detailed error information
                Log.e(TAG, "✗ App Check failed!", e)
                Log.e(TAG, "Error message: ${e.message}")
                Log.e(TAG, "Error cause: ${e.cause}")
                
                // Check for specific error types
                when {
                    e.message?.contains("403") == true -> {
                        Log.e(TAG, "")
                        Log.e(TAG, "=== 403 ERROR - APP ATTESTATION FAILED ===")
                        Log.e(TAG, "This means Firebase cannot verify your app.")
                        Log.e(TAG, "")
                        Log.e(TAG, "SOLUTIONS:")
                        Log.e(TAG, "1. Add your SHA-256 fingerprint to Firebase Console")
                        Log.e(TAG, "   Run: keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android -keypass android")
                        Log.e(TAG, "")
                        Log.e(TAG, "2. If using debug build, add the debug token to Firebase Console")
                        Log.e(TAG, "   Look for 'App Check debug token' in Logcat above")
                        Log.e(TAG, "")
                        Log.e(TAG, "3. Verify package name matches in:")
                        Log.e(TAG, "   - build.gradle (applicationId)")
                        Log.e(TAG, "   - Firebase Console")
                        Log.e(TAG, "   - google-services.json")
                        Log.e(TAG, "")
                        Log.e(TAG, "4. Enable Play Integrity API in Google Cloud Console")
                        Log.e(TAG, "   https://console.cloud.google.com/apis/library/playintegrity.googleapis.com")
                        Log.e(TAG, "")
                        Log.e(TAG, "5. Wait 5-10 minutes after making changes")
                        Log.e(TAG, "==========================================")
                        Log.e(TAG, "")
                    }
                    e.message?.contains("NETWORK") == true -> {
                        Log.e(TAG, "Network error - check your internet connection")
                    }
                    else -> {
                        Log.e(TAG, "Unknown error - check Firebase configuration")
                    }
                }
                
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@MainActivity,
                        "✗ App Check failed: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }
    
    /**
     * Example: Sign in with email and password
     */
    private fun signInWithEmail(email: String, password: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val result = auth.signInWithEmailAndPassword(email, password).await()
                Log.d(TAG, "Sign in successful: ${result.user?.email}")
                
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@MainActivity,
                        "Signed in successfully!",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Sign in failed", e)
                
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@MainActivity,
                        "Sign in failed: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }
    
    /**
     * Example: Check if user has 2FA enabled
     */
    private fun check2FAStatus() {
        val user = auth.currentUser
        if (user == null) {
            Log.w(TAG, "No user signed in")
            return
        }
        
        val multiFactorInfo = user.multiFactor.enrolledFactors
        
        if (multiFactorInfo.isEmpty()) {
            Log.d(TAG, "2FA is NOT enabled for this user")
        } else {
            Log.d(TAG, "2FA is enabled with ${multiFactorInfo.size} factor(s)")
            multiFactorInfo.forEach { factor ->
                Log.d(TAG, "Factor: ${factor.displayName} (${factor.factorId})")
            }
        }
    }
}
