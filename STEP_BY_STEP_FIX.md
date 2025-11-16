# Step-by-Step Fix for "App attestation failed (403)"

## The Problem
You're getting this error:
```
Error: com.google.firebase.FirebaseException: Error returned from API. 
code: 403 
body: App attestation failed.
```

This means Firebase App Check cannot verify your app's authenticity through Play Integrity API.

---

## The Solution (Follow in Order)

### STEP 1: Get Your SHA-256 Fingerprint

Open Terminal/Command Prompt and run:

**For Debug Build:**
```bash
keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android -keypass android
```

**For Windows:**
```bash
keytool -list -v -keystore "%USERPROFILE%\.android\debug.keystore" -alias androiddebugkey -storepass android -keypass android
```

Look for the line that says:
```
SHA256: AA:BB:CC:DD:EE:FF:00:11:22:33:44:55:66:77:88:99:AA:BB:CC:DD:EE:FF:00:11:22:33:44:55:66:77:88:99
```

**Copy this SHA-256 value!**

---

### STEP 2: Add SHA-256 to Firebase Console

1. Go to [Firebase Console](https://console.firebase.google.com/)
2. Select your project
3. Click the gear icon ⚙️ → **Project Settings**
4. Scroll down to "Your apps" section
5. Click on your Android app
6. Scroll to "SHA certificate fingerprints"
7. Click **"Add fingerprint"**
8. Paste your SHA-256 fingerprint
9. Click **Save**

**Important:** Add BOTH debug and release SHA-256 fingerprints if you have them.

---

### STEP 3: Enable Play Integrity API

1. Go to [Google Cloud Console](https://console.cloud.google.com/)
2. Make sure you're in the **same project** as your Firebase project
3. Click on "APIs & Services" → "Library"
4. Search for **"Play Integrity API"**
5. Click on it
6. Click **"Enable"**

---

### STEP 4: Update Your Code

#### 4.1: Update build.gradle (App level)

Replace your app's `build.gradle` or `build.gradle.kts` with the provided `build.gradle.kts` file.

Key dependencies needed:
```gradle
implementation(platform("com.google.firebase:firebase-bom:32.7.0"))
implementation("com.google.firebase:firebase-appcheck-playintegrity")
implementation("com.google.firebase:firebase-appcheck-debug")
implementation("com.google.firebase:firebase-auth-ktx")
```

#### 4.2: Create Application Class

Create `MyApplication.kt` in your project (use the provided file).

This initializes App Check when your app starts.

#### 4.3: Update AndroidManifest.xml

Add this line to your `<application>` tag:
```xml
<application
    android:name=".MyApplication"
    ...>
```

---

### STEP 5: Get Debug Token (For Development)

1. Run your app in **debug mode**
2. Open **Logcat** in Android Studio
3. Filter by "AppCheck" or "FirebaseAppCheck"
4. Look for a line like:
```
FirebaseAppCheck: App Check debug token: XXXXXXXX-XXXX-XXXX-XXXX-XXXXXXXXXXXX
```

5. **Copy this token!**

---

### STEP 6: Add Debug Token to Firebase

1. Go to [Firebase Console](https://console.firebase.google.com/)
2. Select your project
3. Click **"App Check"** in the left menu
4. Click on the **"Apps"** tab
5. Find your Android app and click on it
6. Click **"Manage debug tokens"**
7. Click **"Add debug token"**
8. Paste the token from Logcat
9. Give it a name (e.g., "My Debug Device")
10. Click **"Save"**

---

### STEP 7: Verify Package Name

Make sure your package name is **exactly the same** in:

1. **build.gradle** (applicationId):
```gradle
applicationId = "com.yourpackage.name"
```

2. **Firebase Console** → Project Settings → Your App → Package name

3. **google-services.json** → Look for "package_name"

If they don't match, update them to match!

---

### STEP 8: Download Fresh google-services.json

1. Go to Firebase Console → Project Settings
2. Scroll to "Your apps"
3. Click on your Android app
4. Click **"google-services.json"** download button
5. Replace the old `google-services.json` in your `app/` folder with this new one

---

### STEP 9: Clean and Rebuild

In Android Studio:
1. Click **Build** → **Clean Project**
2. Wait for it to finish
3. Click **Build** → **Rebuild Project**
4. Wait for it to finish

---

### STEP 10: Test

1. **Uninstall** the app from your device/emulator
2. Run the app again from Android Studio
3. Check Logcat for:
```
✓ App Check token obtained successfully!
```

If you still see the 403 error, **wait 5-10 minutes** and try again. Firebase changes can take time to propagate.

---

## Still Not Working?

### Checklist:
- [ ] SHA-256 fingerprint added to Firebase Console
- [ ] Play Integrity API enabled in Google Cloud Console
- [ ] Debug token added to Firebase Console (for debug builds)
- [ ] Package name matches everywhere
- [ ] google-services.json is up to date
- [ ] Waited at least 10 minutes after making changes
- [ ] Cleaned and rebuilt the project
- [ ] Uninstalled and reinstalled the app

### Advanced Debugging:

Run this command to see detailed logs:
```bash
adb logcat -c && adb logcat | grep -i "appcheck\|playintegrity\|firebase"
```

Look for specific error messages and search for them in the Firebase documentation.

---

## For Production Builds

When you're ready to release:

1. Generate a **signed APK/AAB**
2. Get the **release SHA-256** fingerprint:
```bash
keytool -list -v -keystore /path/to/your/release.keystore -alias your-key-alias
```
3. Add the release SHA-256 to Firebase Console
4. Upload your app to **Google Play Console** (at least to internal testing)
5. Remove or disable the debug provider in production builds

---

## Common Mistakes

❌ Using production Play Integrity in debug builds without proper setup
✓ Use DebugAppCheckProviderFactory for debug builds

❌ Forgetting to add SHA-256 fingerprint
✓ Add both debug and release SHA-256 to Firebase

❌ Package name mismatch
✓ Verify package name is identical everywhere

❌ Not waiting for changes to propagate
✓ Wait 5-10 minutes after making Firebase Console changes

❌ App not registered in Google Play Console (for production)
✓ Upload to Play Console internal testing track

---

## Success Indicators

When everything is working, you'll see in Logcat:
```
MyApplication: Initializing Firebase and App Check...
MyApplication: App Check initialized successfully
MainActivity: Requesting App Check token...
MainActivity: ✓ App Check token obtained successfully!
MainActivity: App Check is working correctly!
```

And your app will show a toast message: **"✓ App Check is working!"**

---

## Need More Help?

If you're still stuck:
1. Share your full Logcat output
2. Verify your Firebase project ID
3. Check if billing is enabled (some features require it)
4. Make sure you're using the latest Firebase SDK versions
5. Try creating a new test project to isolate the issue
