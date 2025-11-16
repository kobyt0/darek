# 🔥 Firebase App Check - Quick Fix Checklist

## ⚠️ Error: "App attestation failed (403)"

### ✅ 5-Minute Fix

#### 1️⃣ Get SHA-256 Fingerprint
```bash
keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android -keypass android | grep SHA256
```
**→ Copy the SHA-256 value**

---

#### 2️⃣ Add to Firebase Console
1. Firebase Console → ⚙️ Settings → Your Android App
2. Scroll to "SHA certificate fingerprints"
3. Click "Add fingerprint" → Paste → Save

---

#### 3️⃣ Enable Play Integrity API
1. [Google Cloud Console](https://console.cloud.google.com/apis/library/playintegrity.googleapis.com)
2. Select your Firebase project
3. Click "Enable"

---

#### 4️⃣ Get Debug Token
1. Run your app in debug mode
2. Check Logcat for:
```
App Check debug token: XXXXXXXX-XXXX-XXXX-XXXX-XXXXXXXXXXXX
```
3. Copy this token

---

#### 5️⃣ Add Debug Token to Firebase
1. Firebase Console → App Check → Apps
2. Click your app → "Manage debug tokens"
3. Add debug token → Paste → Save

---

#### 6️⃣ Verify Package Name Matches
Check these 3 places have the **SAME** package name:
- [ ] `build.gradle` → `applicationId`
- [ ] Firebase Console → Project Settings → Your App
- [ ] `google-services.json` → `package_name`

---

#### 7️⃣ Update Code

**Add to build.gradle:**
```gradle
implementation(platform("com.google.firebase:firebase-bom:32.7.0"))
implementation("com.google.firebase:firebase-appcheck-playintegrity")
implementation("com.google.firebase:firebase-appcheck-debug")
```

**Create MyApplication.kt:**
```kotlin
class MyApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        FirebaseApp.initializeApp(this)
        
        val appCheck = FirebaseAppCheck.getInstance()
        if (BuildConfig.DEBUG) {
            appCheck.installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
        } else {
            appCheck.installAppCheckProviderFactory(
                PlayIntegrityAppCheckProviderFactory.getInstance()
            )
        }
    }
}
```

**Update AndroidManifest.xml:**
```xml
<application android:name=".MyApplication" ...>
```

---

#### 8️⃣ Clean & Rebuild
```
Build → Clean Project
Build → Rebuild Project
```

---

#### 9️⃣ Test
1. Uninstall app
2. Run again
3. Check Logcat for: `✓ App Check token obtained successfully!`

---

### ⏱️ Still Failing?
**Wait 10 minutes** - Firebase changes take time to propagate.

---

## 🎯 Success Indicators

### ✅ Working:
```
✓ App Check token obtained successfully!
✓ App Check is working correctly!
```

### ❌ Not Working:
```
✗ Error getting App Check token
✗ code: 403 body: App attestation failed
```

---

## 🔍 Debug Command
```bash
adb logcat -c && adb logcat | grep -i "appcheck"
```

---

## 📋 Final Checklist

Before asking for help, verify:
- [ ] SHA-256 added to Firebase Console
- [ ] Play Integrity API enabled
- [ ] Debug token added (for debug builds)
- [ ] Package name matches everywhere
- [ ] Fresh google-services.json downloaded
- [ ] Waited 10+ minutes after changes
- [ ] Cleaned and rebuilt project
- [ ] Uninstalled and reinstalled app

---

## 🚀 For Production

1. Get release SHA-256:
```bash
keytool -list -v -keystore /path/to/release.keystore -alias your-alias
```

2. Add release SHA-256 to Firebase Console

3. Upload to Google Play Console (internal testing minimum)

4. Use PlayIntegrityAppCheckProviderFactory (not Debug)

---

## 💡 Common Mistakes

| ❌ Wrong | ✅ Correct |
|---------|-----------|
| No SHA-256 in Firebase | Add debug & release SHA-256 |
| Package name mismatch | Verify all 3 locations match |
| Using production in debug | Use DebugAppCheckProviderFactory |
| Expecting instant results | Wait 10 minutes for propagation |
| App not in Play Console | Upload to internal testing |

---

## 📞 Still Stuck?

1. Share full Logcat output
2. Verify Firebase project ID matches
3. Check billing is enabled
4. Try latest Firebase SDK versions
5. Test with a new Firebase project

---

**Created by Blackbox AI - Firebase App Check Solution**
