package com.yourpackage.name

import android.app.Activity
import android.util.Log
import com.google.firebase.FirebaseException
import com.google.firebase.auth.*
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

/**
 * Complete example of implementing Two-Factor Authentication (2FA) with Firebase
 * 
 * PREREQUISITES:
 * 1. Firebase App Check must be working (no 403 errors)
 * 2. User must be signed in
 * 3. Phone number must be verified
 */
class TwoFactorAuthExample(private val activity: Activity) {
    
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    
    companion object {
        private const val TAG = "TwoFactorAuth"
    }
    
    /**
     * Step 1: Enroll a phone number for 2FA
     * This adds a second factor to the user's account
     */
    suspend fun enrollPhoneNumber2FA(phoneNumber: String): Result<String> {
        return try {
            val user = auth.currentUser
                ?: return Result.failure(Exception("No user signed in"))
            
            Log.d(TAG, "Starting 2FA enrollment for phone: $phoneNumber")
            
            // Get multi-factor session
            val multiFactorSession = user.multiFactor.session.await()
            
            // Configure phone auth options
            val phoneAuthOptions = PhoneAuthOptions.newBuilder()
                .setPhoneNumber(phoneNumber)
                .setTimeout(60L, TimeUnit.SECONDS)
                .setActivity(activity)
                .setCallbacks(object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                    override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                        Log.d(TAG, "Phone verification completed automatically")
                        // Auto-verification succeeded
                    }
                    
                    override fun onVerificationFailed(e: FirebaseException) {
                        Log.e(TAG, "Phone verification failed", e)
                    }
                    
                    override fun onCodeSent(
                        verificationId: String,
                        token: PhoneAuthProvider.ForceResendingToken
                    ) {
                        Log.d(TAG, "Verification code sent. ID: $verificationId")
                        // Save verificationId to complete enrollment later
                    }
                })
                .setMultiFactorSession(multiFactorSession)
                .build()
            
            // Send verification code
            PhoneAuthProvider.verifyPhoneNumber(phoneAuthOptions)
            
            Result.success("Verification code sent to $phoneNumber")
            
        } catch (e: Exception) {
            Log.e(TAG, "Failed to enroll 2FA", e)
            Result.failure(e)
        }
    }
    
    /**
     * Step 2: Complete 2FA enrollment with verification code
     * Call this after user receives and enters the SMS code
     */
    suspend fun complete2FAEnrollment(
        verificationId: String,
        verificationCode: String,
        displayName: String = "Phone 2FA"
    ): Result<String> {
        return try {
            val user = auth.currentUser
                ?: return Result.failure(Exception("No user signed in"))
            
            Log.d(TAG, "Completing 2FA enrollment with code")
            
            // Create phone auth credential
            val credential = PhoneAuthProvider.getCredential(verificationId, verificationCode)
            
            // Create multi-factor assertion
            val multiFactorAssertion = PhoneMultiFactorGenerator.getAssertion(credential)
            
            // Enroll the second factor
            user.multiFactor.enroll(multiFactorAssertion, displayName).await()
            
            Log.d(TAG, "✓ 2FA enrollment successful!")
            Result.success("2FA enabled successfully")
            
        } catch (e: Exception) {
            Log.e(TAG, "Failed to complete 2FA enrollment", e)
            Result.failure(e)
        }
    }
    
    /**
     * Step 3: Sign in with 2FA
     * When user has 2FA enabled, sign-in requires two steps
     */
    suspend fun signInWith2FA(
        email: String,
        password: String,
        onNeed2FACode: (resolver: MultiFactorResolver) -> Unit
    ): Result<AuthResult> {
        return try {
            Log.d(TAG, "Attempting sign in with email: $email")
            
            // Try to sign in
            val result = auth.signInWithEmailAndPassword(email, password).await()
            
            Log.d(TAG, "✓ Sign in successful (no 2FA required or already verified)")
            Result.success(result)
            
        } catch (e: FirebaseAuthMultiFactorException) {
            // 2FA is required
            Log.d(TAG, "2FA verification required")
            
            val resolver = e.resolver
            
            // Get enrolled factors
            val hints = resolver.hints
            if (hints.isEmpty()) {
                return Result.failure(Exception("No 2FA methods available"))
            }
            
            Log.d(TAG, "Available 2FA methods: ${hints.size}")
            hints.forEachIndexed { index, hint ->
                Log.d(TAG, "  $index: ${hint.displayName} (${hint.factorId})")
            }
            
            // Callback to UI to get verification code
            onNeed2FACode(resolver)
            
            Result.failure(Exception("2FA verification required"))
            
        } catch (e: Exception) {
            Log.e(TAG, "Sign in failed", e)
            Result.failure(e)
        }
    }
    
    /**
     * Step 4: Complete 2FA sign-in with verification code
     * Call this after user enters the SMS code during sign-in
     */
    suspend fun complete2FASignIn(
        resolver: MultiFactorResolver,
        verificationId: String,
        verificationCode: String
    ): Result<AuthResult> {
        return try {
            Log.d(TAG, "Completing 2FA sign in with code")
            
            // Create phone auth credential
            val credential = PhoneAuthProvider.getCredential(verificationId, verificationCode)
            
            // Create multi-factor assertion
            val multiFactorAssertion = PhoneMultiFactorGenerator.getAssertion(credential)
            
            // Complete sign in
            val result = resolver.resolveSignIn(multiFactorAssertion).await()
            
            Log.d(TAG, "✓ 2FA sign in successful!")
            Result.success(result)
            
        } catch (e: Exception) {
            Log.e(TAG, "Failed to complete 2FA sign in", e)
            Result.failure(e)
        }
    }
    
    /**
     * Send 2FA verification code during sign-in
     */
    fun send2FAVerificationCode(
        resolver: MultiFactorResolver,
        selectedHintIndex: Int = 0
    ) {
        val selectedHint = resolver.hints[selectedHintIndex]
        
        val phoneAuthOptions = PhoneAuthOptions.newBuilder()
            .setMultiFactorHint(selectedHint)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                    Log.d(TAG, "2FA verification completed automatically")
                }
                
                override fun onVerificationFailed(e: FirebaseException) {
                    Log.e(TAG, "2FA verification failed", e)
                }
                
                override fun onCodeSent(
                    verificationId: String,
                    token: PhoneAuthProvider.ForceResendingToken
                ) {
                    Log.d(TAG, "2FA code sent. ID: $verificationId")
                    // Save verificationId to complete sign-in later
                }
            })
            .setMultiFactorSession(resolver.session)
            .build()
        
        PhoneAuthProvider.verifyPhoneNumber(phoneAuthOptions)
    }
    
    /**
     * Check if current user has 2FA enabled
     */
    fun is2FAEnabled(): Boolean {
        val user = auth.currentUser ?: return false
        val enrolledFactors = user.multiFactor.enrolledFactors
        return enrolledFactors.isNotEmpty()
    }
    
    /**
     * Get list of enrolled 2FA methods
     */
    fun getEnrolled2FAMethods(): List<MultiFactorInfo> {
        val user = auth.currentUser ?: return emptyList()
        return user.multiFactor.enrolledFactors
    }
    
    /**
     * Unenroll (remove) a 2FA method
     */
    suspend fun unenroll2FA(multiFactorInfo: MultiFactorInfo): Result<String> {
        return try {
            val user = auth.currentUser
                ?: return Result.failure(Exception("No user signed in"))
            
            Log.d(TAG, "Unenrolling 2FA method: ${multiFactorInfo.displayName}")
            
            user.multiFactor.unenroll(multiFactorInfo).await()
            
            Log.d(TAG, "✓ 2FA method unenrolled successfully")
            Result.success("2FA method removed")
            
        } catch (e: Exception) {
            Log.e(TAG, "Failed to unenroll 2FA", e)
            Result.failure(e)
        }
    }
    
    /**
     * Example: Complete workflow for enabling 2FA
     */
    suspend fun enable2FAWorkflow(phoneNumber: String): Result<String> {
        return try {
            // Step 1: Check if user is signed in
            val user = auth.currentUser
                ?: return Result.failure(Exception("User must be signed in first"))
            
            // Step 2: Check if 2FA is already enabled
            if (is2FAEnabled()) {
                return Result.failure(Exception("2FA is already enabled"))
            }
            
            // Step 3: Start enrollment
            val enrollResult = enrollPhoneNumber2FA(phoneNumber)
            if (enrollResult.isFailure) {
                return enrollResult
            }
            
            // Step 4: Wait for user to enter code (handled by UI)
            // Then call complete2FAEnrollment(verificationId, code)
            
            Result.success("Verification code sent. Complete enrollment with the code.")
            
        } catch (e: Exception) {
            Log.e(TAG, "2FA workflow failed", e)
            Result.failure(e)
        }
    }
}

/**
 * Usage Example in Activity/Fragment:
 * 
 * val twoFactorAuth = TwoFactorAuthExample(this)
 * 
 * // Enable 2FA
 * lifecycleScope.launch {
 *     val result = twoFactorAuth.enrollPhoneNumber2FA("+1234567890")
 *     if (result.isSuccess) {
 *         // Show UI to enter verification code
 *         // Then call: twoFactorAuth.complete2FAEnrollment(verificationId, code)
 *     }
 * }
 * 
 * // Sign in with 2FA
 * lifecycleScope.launch {
 *     twoFactorAuth.signInWith2FA("user@example.com", "password") { resolver ->
 *         // 2FA required - send code
 *         twoFactorAuth.send2FAVerificationCode(resolver)
 *         // Show UI to enter code
 *         // Then call: twoFactorAuth.complete2FASignIn(resolver, verificationId, code)
 *     }
 * }
 * 
 * // Check if 2FA is enabled
 * if (twoFactorAuth.is2FAEnabled()) {
 *     println("2FA is enabled")
 * }
 */
