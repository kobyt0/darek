# Firebase App Check + 2FA Solution for Android Kotlin

## 📋 Overview

This repository contains a complete solution for fixing the **"App attestation failed (403)"** error in Firebase App Check with Play Integrity API, plus a complete Two-Factor Authentication (2FA) implementation.

## 🎯 What's Included

### Documentation Files
1. **QUICK_FIX_CHECKLIST.md** - 5-minute quick fix guide
2. **STEP_BY_STEP_FIX.md** - Detailed step-by-step instructions
3. **FIREBASE_APP_CHECK_SOLUTION.md** - Comprehensive technical guide
4. **This README** - Overview and getting started

### Code Files
1. **MyApplication.kt** - Application class with App Check initialization
2. **MainActivity.kt** - Example activity with App Check verification
3. **TwoFactorAuthExample.kt** - Complete 2FA implementation
4. **build.gradle.kts** - App-level Gradle configuration
5. **project_build.gradle.kts** - Project-level Gradle configuration
6. **AndroidManifest.xml** - Manifest configuration
7. **proguard-rules.pro** - ProGuard rules for release builds

## 🚀 Quick Start

### 1. Prerequisites
- Android Studio (latest version)
- Firebase project created
- Google account with access to Firebase Console and Google Cloud Console

### 2. Setup (5 minutes)

#### A. Get SHA-256 Fingerprint
```bash
keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android -keypass android
```

#### B. Add to Firebase Console
1. Firebase Console → Settings → Your Android App
2. Add SHA-256 fingerprint

#### C. Enable Play Integrity API
1. [Google Cloud Console](https://console.cloud.google.com/apis/library/playintegrity.googleapis.com)
2. Enable the API

#### D. Add Code to Your Project
1. Copy `MyApplication.kt` to your project
2. Copy `MainActivity.kt` (or integrate the verification code)
3. Update `build.gradle.kts` with the dependencies
4. Update `AndroidManifest.xml` to use `MyApplication`

#### E. Get Debug Token
1. Run your app
2. Check Logcat for the debug token
3. Add it to Firebase Console → App Check → Manage debug tokens

#### F. Test
1. Clean and rebuild
2. Run the app
3. Look for "✓ App Check is working!" message

## 📖 Detailed Guides

### For Quick Fix
→ Read **QUICK_FIX_CHECKLIST.md**

### For Step-by-Step Instructions
→ Read **STEP_BY_STEP_FIX.md**

### For Technical Deep Dive
→ Read **FIREBASE_APP_CHECK_SOLUTION.md**

## 🔐 Two-Factor Authentication (2FA)

Once App Check is working, you can implement 2FA using **TwoFactorAuthExample.kt**.

### Basic 2FA Usage

```kotlin
val twoFactorAuth = TwoFactorAuthExample(this)

// Enable 2FA for current user
lifecycleScope.launch {
    val result = twoFactorAuth.enrollPhoneNumber2FA("+1234567890")
    if (result.isSuccess) {
        // Show UI to enter verification code
        // User receives SMS with code
        
        // Complete enrollment
        twoFactorAuth.complete2FAEnrollment(verificationId, userEnteredCode)
    }
}

// Sign in with 2FA
lifecycleScope.launch {
    twoFactorAuth.signInWith2FA("user@example.com", "password") { resolver ->
        // 2FA required - send verification code
        twoFactorAuth.send2FAVerificationCode(resolver)
        
        // Show UI to enter code
        // User receives SMS with code
        
        // Complete sign in
        twoFactorAuth.complete2FASignIn(resolver, verificationId, userEnteredCode)
    }
}

// Check if 2FA is enabled
if (twoFactorAuth.is2FAEnabled()) {
    println("2FA is enabled for this user")
}
```

## 🐛 Troubleshooting

### Still Getting 403 Error?

**Check these:**
1. ✅ SHA-256 fingerprint added to Firebase Console
2. ✅ Play Integrity API enabled in Google Cloud Console
3. ✅ Debug token added to Firebase Console (for debug builds)
4. ✅ Package name matches in all locations
5. ✅ Waited 10+ minutes after making changes
6. ✅ Cleaned and rebuilt the project
7. ✅ Uninstalled and reinstalled the app

### Debug Commands

**View App Check logs:**
```bash
adb logcat -c && adb logcat | grep -i "appcheck"
```

**View all Firebase logs:**
```bash
adb logcat -c && adb logcat | grep -i "firebase"
```

**View Play Integrity logs:**
```bash
adb logcat -c && adb logcat | grep -i "playintegrity"
```

## 📱 Testing

### Debug Build
- Uses `DebugAppCheckProviderFactory`
- Requires debug token in Firebase Console
- Prints debug token to Logcat

### Release Build
- Uses `PlayIntegrityAppCheckProviderFactory`
- Requires app uploaded to Google Play Console
- Requires release SHA-256 in Firebase Console

## 🔒 Security Best Practices

1. **Never commit google-services.json** to public repositories
2. **Use ProGuard** in release builds (proguard-rules.pro included)
3. **Enable App Check enforcement** in production
4. **Rotate debug tokens** regularly
5. **Monitor App Check metrics** in Firebase Console

## 📦 Dependencies

```gradle
// Firebase BOM
implementation(platform("com.google.firebase:firebase-bom:32.7.0"))

// App Check
implementation("com.google.firebase:firebase-appcheck-playintegrity")
implementation("com.google.firebase:firebase-appcheck-debug")

// Authentication (for 2FA)
implementation("com.google.firebase:firebase-auth-ktx")

// Coroutines
implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")
implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.7.3")
```

## 🎓 Understanding the Error

### What is "App attestation failed (403)"?

This error means Firebase App Check cannot verify your app's authenticity through the Play Integrity API. It's a security feature to prevent unauthorized apps from accessing your Firebase services.

### Why does it happen?

1. **Missing SHA-256 fingerprint** - Firebase doesn't recognize your app's signature
2. **Play Integrity API not enabled** - The verification service isn't available
3. **Package name mismatch** - Your app's package doesn't match Firebase configuration
4. **Missing debug token** - Debug builds need explicit token approval
5. **App not in Play Console** - Production builds need to be registered with Google Play

### How does the fix work?

1. **SHA-256 fingerprint** - Identifies your app's signing certificate
2. **Play Integrity API** - Google's service for app verification
3. **Debug token** - Allows testing without full Play Store integration
4. **App Check providers** - Different verification methods for debug vs production

## 🌟 Features

### App Check Implementation
- ✅ Automatic debug/production mode switching
- ✅ Detailed error logging and diagnostics
- ✅ Token verification on app startup
- ✅ User-friendly error messages

### 2FA Implementation
- ✅ Phone number enrollment
- ✅ SMS verification
- ✅ Multi-factor sign-in
- ✅ Factor management (list, remove)
- ✅ Complete workflow examples

## 📊 Success Indicators

When everything is working correctly, you'll see:

```
MyApplication: Initializing Firebase and App Check...
MyApplication: App Check initialized successfully
MainActivity: Requesting App Check token...
MainActivity: ✓ App Check token obtained successfully!
MainActivity: Token preview: eyJhbGciOiJSUzI1NiIs...
MainActivity: App Check is working correctly!
```

And a toast message: **"✓ App Check is working!"**

## 🔄 Migration from Existing Project

If you have an existing project:

1. **Backup your project** first
2. Add the dependencies to your `build.gradle`
3. Create `MyApplication.kt` and update `AndroidManifest.xml`
4. Follow the setup steps in QUICK_FIX_CHECKLIST.md
5. Test thoroughly before deploying

## 📞 Support

### Still having issues?

1. **Read the guides** - Most issues are covered in the documentation
2. **Check Logcat** - Error messages contain valuable information
3. **Verify configuration** - Use the checklists provided
4. **Wait for propagation** - Firebase changes can take 10+ minutes
5. **Try a clean project** - Test with a new Firebase project to isolate issues

### Common Questions

**Q: How long does it take for changes to work?**
A: Usually 5-10 minutes, but can take up to 24 hours for debug tokens.

**Q: Do I need to upload to Play Store?**
A: For production builds, yes (at least to internal testing). Debug builds don't require this.

**Q: Can I use this with other Firebase services?**
A: Yes! App Check works with Firestore, Realtime Database, Storage, Functions, etc.

**Q: Is App Check required?**
A: Not required, but highly recommended for security. Some features (like 2FA) work better with it.

## 📄 License

This code is provided as-is for educational and development purposes. Modify as needed for your project.

## 🙏 Credits

Created by **Blackbox AI** to help developers solve Firebase App Check issues.

---

## 🎯 Next Steps

1. ✅ Fix App Check (follow QUICK_FIX_CHECKLIST.md)
2. ✅ Verify it's working (check Logcat)
3. ✅ Implement 2FA (use TwoFactorAuthExample.kt)
4. ✅ Test thoroughly
5. ✅ Deploy to production

**Good luck! 🚀**
