# Firebase App Check - Play Integrity Setup Guide

## Problem
Error: `App attestation failed (403)` when using Firebase App Check with Play Integrity API

## Root Causes & Solutions

### 1. SHA-256 Fingerprint Configuration

**This is the most common cause.** Firebase needs your app's SHA-256 certificate fingerprint.

#### Get Your SHA-256 Fingerprint

**For Debug Build:**
```bash
keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android -keypass android
```

**For Release Build:**
```bash
keytool -list -v -keystore /path/to/your/release.keystore -alias your-key-alias
```

#### Add to Firebase Console
1. Go to Firebase Console → Project Settings
2. Select your Android app
3. Scroll to "SHA certificate fingerprints"
4. Click "Add fingerprint"
5. Paste your SHA-256 fingerprint
6. **Important:** Add BOTH debug and release fingerprints

---

### 2. Play Integrity API Setup

#### Step 1: Enable Play Integrity API
1. Go to [Google Cloud Console](https://console.cloud.google.com/)
2. Select your Firebase project
3. Navigate to "APIs & Services" → "Library"
4. Search for "Play Integrity API"
5. Click "Enable"

#### Step 2: Link Google Play Console
1. Your app MUST be registered in Google Play Console (even as internal testing)
2. The package name must match exactly

#### Step 3: Get Debug Token (for development)
1. Run your app in debug mode
2. Check Logcat for the Play Integrity token:
```
FirebaseAppCheck: App Check debug token: XXXXXXXX-XXXX-XXXX-XXXX-XXXXXXXXXXXX
```
3. Go to Firebase Console → App Check
4. Click on your app → "Manage debug tokens"
5. Add the token from Logcat

---

### 3. Correct Implementation in Kotlin

#### build.gradle (Project level)
```gradle
buildscript {
    dependencies {
        classpath 'com.google.gms:google-services:4.4.0'
    }
}
```

#### build.gradle (App level)
```gradle
plugins {
    id 'com.android.application'
    id 'org.jetbrains.kotlin.android'
    id 'com.google.gms.google-services'
}

android {
    namespace 'com.yourpackage.name'
    compileSdk 34

    defaultConfig {
        applicationId "com.yourpackage.name"  // Must match Firebase Console
        minSdk 21
        targetSdk 34
        versionCode 1
        versionName "1.0"
    }

    buildTypes {
        debug {
            // Enable debug logging
            buildConfigField "Boolean", "FIREBASE_APP_CHECK_DEBUG", "true"
        }
        release {
            buildConfigField "Boolean", "FIREBASE_APP_CHECK_DEBUG", "false"
            minifyEnabled true
            proguardFiles getDefaultProguardFile('proguard-android-optimize.txt'), 'proguard-rules.pro'
        }
    }
}

dependencies {
    // Firebase BOM (Bill of Materials)
    implementation platform('com.google.firebase:firebase-bom:32.7.0')
    
    // Firebase App Check with Play Integrity
    implementation 'com.google.firebase:firebase-appcheck-playintegrity'
    
    // Firebase Authentication (for 2FA)
    implementation 'com.google.firebase:firebase-auth-ktx'
    
    // Other Firebase services you need
    implementation 'com.google.firebase:firebase-firestore-ktx'
}
```

#### Application Class (MyApplication.kt)
```kotlin
package com.yourpackage.name

import android.app.Application
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

class MyApplication : Application() {
    
    override fun onCreate() {
        super.onCreate()
        
        // Initialize Firebase
        FirebaseApp.initializeApp(this)
        
        // Initialize App Check
        val firebaseAppCheck = FirebaseAppCheck.getInstance()
        
        // Use debug provider for debug builds, Play Integrity for release
        if (BuildConfig.DEBUG && BuildConfig.FIREBASE_APP_CHECK_DEBUG) {
            // Debug mode - prints token to Logcat
            firebaseAppCheck.installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
        } else {
            // Production mode - uses Play Integrity
            firebaseAppCheck.installAppCheckProviderFactory(
                PlayIntegrityAppCheckProviderFactory.getInstance()
            )
        }
    }
}
```

#### AndroidManifest.xml
```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    package="com.yourpackage.name">

    <uses-permission android:name="android.permission.INTERNET" />

    <application
        android:name=".MyApplication"
        android:allowBackup="true"
        android:icon="@mipmap/ic_launcher"
        android:label="@string/app_name"
        android:roundIcon="@mipmap/ic_launcher_round"
        android:supportsRtl="true"
        android:theme="@style/Theme.YourApp">
        
        <activity
            android:name=".MainActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
```

#### MainActivity.kt (Example with 2FA)
```kotlin
package com.yourpackage.name

import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.PhoneMultiFactorGenerator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class MainActivity : AppCompatActivity() {
    
    private lateinit var auth: FirebaseAuth
    private val TAG = "MainActivity"
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        
        auth = FirebaseAuth.getInstance()
        
        // Verify App Check is working
        verifyAppCheck()
    }
    
    private fun verifyAppCheck() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val appCheckToken = FirebaseAppCheck.getInstance()
                    .getAppCheckToken(false)
                    .await()
                
                Log.d(TAG, "App Check token obtained successfully: ${appCheckToken.token}")
                Log.d(TAG, "App Check is working! ✓")
                
            } catch (e: Exception) {
                Log.e(TAG, "App Check failed: ${e.message}", e)
                Log.e(TAG, "Error details: ${e.cause}")
            }
        }
    }
    
    // Example: Enable 2FA for current user
    private fun enable2FA(phoneNumber: String) {
        val user = auth.currentUser
        if (user == null) {
            Log.e(TAG, "No user signed in")
            return
        }
        
        // Multi-factor authentication setup
        val multiFactorSession = user.multiFactor.session
        
        // Continue with PhoneAuthProvider setup...
        // (Full 2FA implementation would go here)
    }
}
```

---

### 4. Firebase Console Configuration

#### Enable App Check
1. Go to Firebase Console → App Check
2. Click "Apps" tab
3. Select your Android app
4. Click "Register" if not already registered
5. Choose "Play Integrity" as the provider
6. Click "Save"

#### Configure Enforcement
1. In App Check, go to "APIs" tab
2. For each service (Firestore, Auth, etc.):
   - Click the service
   - Choose enforcement mode:
     - **Unenforced**: Logs violations but allows requests (recommended for testing)
     - **Enforced**: Blocks requests without valid App Check token

---

### 5. Troubleshooting Steps

#### Step 1: Verify Package Name
```bash
# Check your app's package name
grep "applicationId" app/build.gradle
```
Must match Firebase Console exactly.

#### Step 2: Verify SHA-256 is Added
```bash
# Get your current SHA-256
keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android -keypass android | grep SHA256
```
Compare with Firebase Console → Project Settings → Your App → SHA fingerprints

#### Step 3: Check google-services.json
- Download fresh `google-services.json` from Firebase Console
- Place in `app/` directory
- Verify package name inside matches your app

#### Step 4: Enable Debug Logging
Add to your Application class:
```kotlin
FirebaseApp.initializeApp(this)
FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
    DebugAppCheckProviderFactory.getInstance()
)
```

Check Logcat for:
```
adb logcat | grep -i "appcheck\|playintegrity\|firebase"
```

#### Step 5: Wait for Token Propagation
After adding a debug token to Firebase Console, it can take **up to 24 hours** to propagate. For immediate testing:
- Clear app data
- Uninstall and reinstall the app
- Wait 5-10 minutes and try again

#### Step 6: Verify Play Integrity API is Enabled
```bash
# Check if Play Integrity API is enabled in your Google Cloud project
# Go to: https://console.cloud.google.com/apis/library/playintegrity.googleapis.com
```

---

### 6. Common Mistakes

❌ **Wrong:** Using production token in debug build
✓ **Correct:** Use DebugAppCheckProviderFactory for debug builds

❌ **Wrong:** Package name mismatch between app and Firebase
✓ **Correct:** Ensure applicationId matches exactly

❌ **Wrong:** Missing SHA-256 fingerprint
✓ **Correct:** Add both debug and release SHA-256 to Firebase

❌ **Wrong:** App not in Google Play Console
✓ **Correct:** Register app in Play Console (even as internal test)

❌ **Wrong:** Expecting immediate token validation
✓ **Correct:** Wait up to 24 hours for token propagation

---

### 7. Testing Checklist

- [ ] Play Integrity API enabled in Google Cloud Console
- [ ] SHA-256 fingerprint added to Firebase Console
- [ ] Package name matches in all places
- [ ] google-services.json is up to date
- [ ] App registered in Google Play Console
- [ ] Debug token added to Firebase Console (for debug builds)
- [ ] App Check initialized in Application class
- [ ] Waited 5-10 minutes after configuration changes
- [ ] Cleared app data and reinstalled

---

### 8. Production Deployment

For production builds:

1. **Generate signed APK/AAB**
2. **Upload to Google Play Console** (at least to internal testing)
3. **Get release SHA-256** and add to Firebase
4. **Switch to PlayIntegrityAppCheckProviderFactory** (no debug provider)
5. **Test with release build** before publishing

---

### 9. Verification Command

Run this after setup:
```bash
adb logcat -c && adb logcat | grep -i "appcheck"
```

You should see:
```
FirebaseAppCheck: App Check token obtained successfully
```

NOT:
```
FirebaseAppCheck: Error getting App Check token
```

---

## Quick Fix Summary

1. **Add SHA-256 fingerprint** to Firebase Console
2. **Enable Play Integrity API** in Google Cloud Console
3. **Use DebugAppCheckProviderFactory** for debug builds
4. **Add debug token** from Logcat to Firebase Console
5. **Wait 10 minutes** and test again
6. **Verify package name** matches everywhere

## Need More Help?

If still failing after following all steps:
1. Share your Logcat output
2. Verify Firebase project ID matches
3. Check if billing is enabled (required for some Firebase features)
4. Ensure you're using the latest Firebase SDK versions
