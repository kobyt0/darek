# Firebase App Check Architecture & Flow

## 🏗️ System Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                      Your Android App                        │
│                                                              │
│  ┌────────────────────────────────────────────────────┐    │
│  │           MyApplication.onCreate()                  │    │
│  │                                                     │    │
│  │  1. FirebaseApp.initializeApp()                    │    │
│  │  2. FirebaseAppCheck.getInstance()                 │    │
│  │  3. Install Provider:                              │    │
│  │     - Debug: DebugAppCheckProviderFactory          │    │
│  │     - Prod: PlayIntegrityAppCheckProviderFactory   │    │
│  └────────────────────────────────────────────────────┘    │
│                           │                                  │
│                           ▼                                  │
│  ┌────────────────────────────────────────────────────┐    │
│  │              App Check Token Request                │    │
│  │                                                     │    │
│  │  FirebaseAppCheck.getAppCheckToken()               │    │
│  └────────────────────────────────────────────────────┘    │
└───────────────────────────┬──────────────────────────────────┘
                            │
                            ▼
        ┌───────────────────────────────────────┐
        │     Play Integrity API (Google)       │
        │                                       │
        │  Verifies:                            │
        │  • App signature (SHA-256)            │
        │  • Package name                       │
        │  • Device integrity                   │
        │  • Play Store installation            │
        └───────────────────┬───────────────────┘
                            │
                            ▼
        ┌───────────────────────────────────────┐
        │      Firebase App Check Service       │
        │                                       │
        │  Validates:                           │
        │  • Play Integrity token               │
        │  • Debug token (if debug mode)        │
        │  • SHA-256 fingerprint                │
        │  • Package name match                 │
        └───────────────────┬───────────────────┘
                            │
                ┌───────────┴───────────┐
                │                       │
                ▼                       ▼
        ┌───────────┐           ┌───────────┐
        │  ✓ Valid  │           │  ✗ Invalid│
        │  Token    │           │  403 Error│
        └─────┬─────┘           └───────────┘
              │
              ▼
    ┌─────────────────────┐
    │  Firebase Services  │
    │  • Firestore        │
    │  • Auth (2FA)       │
    │  • Storage          │
    │  • Functions        │
    └─────────────────────┘
```

---

## 🔄 App Check Flow (Debug Mode)

```
┌──────────────┐
│  App Starts  │
└──────┬───────┘
       │
       ▼
┌─────────────────────────────────────┐
│  MyApplication.onCreate()           │
│  • Initialize Firebase              │
│  • Check BuildConfig.DEBUG = true   │
│  • Install DebugAppCheckProvider    │
└──────────────┬──────────────────────┘
               │
               ▼
┌─────────────────────────────────────┐
│  Debug Token Generated              │
│  • Printed to Logcat                │
│  • Format: XXXXXXXX-XXXX-...        │
└──────────────┬──────────────────────┘
               │
               ▼
┌─────────────────────────────────────┐
│  Developer Action Required          │
│  1. Copy token from Logcat          │
│  2. Add to Firebase Console         │
│  3. Wait 5-10 minutes               │
└──────────────┬──────────────────────┘
               │
               ▼
┌─────────────────────────────────────┐
│  App Check Token Request            │
│  • Sends debug token                │
│  • Firebase validates token         │
└──────────────┬──────────────────────┘
               │
       ┌───────┴────────┐
       │                │
       ▼                ▼
┌──────────┐    ┌──────────────┐
│ ✓ Valid  │    │ ✗ 403 Error  │
│ Token    │    │ Token not    │
│ Returned │    │ registered   │
└──────────┘    └──────────────┘
```

---

## 🚀 App Check Flow (Production Mode)

```
┌──────────────┐
│  App Starts  │
└──────┬───────┘
       │
       ▼
┌─────────────────────────────────────┐
│  MyApplication.onCreate()           │
│  • Initialize Firebase              │
│  • Check BuildConfig.DEBUG = false  │
│  • Install PlayIntegrityProvider    │
└──────────────┬──────────────────────┘
               │
               ▼
┌─────────────────────────────────────┐
│  App Check Token Request            │
│  • Collects app signature           │
│  • Collects package name            │
│  • Collects device info             │
└──────────────┬──────────────────────┘
               │
               ▼
┌─────────────────────────────────────┐
│  Play Integrity API Call            │
│  • Sends app attestation data       │
│  • Google verifies:                 │
│    - App signature matches SHA-256  │
│    - Package name matches           │
│    - App from Play Store            │
│    - Device is genuine              │
└──────────────┬──────────────────────┘
               │
       ┌───────┴────────┐
       │                │
       ▼                ▼
┌──────────────┐  ┌─────────────────┐
│ ✓ Verified   │  │ ✗ 403 Error     │
│ Play         │  │ Attestation     │
│ Integrity    │  │ Failed          │
│ Token        │  │                 │
└──────┬───────┘  └─────────────────┘
       │
       ▼
┌─────────────────────────────────────┐
│  Firebase App Check Validation     │
│  • Validates Play Integrity token   │
│  • Checks SHA-256 in Firebase       │
│  • Checks package name              │
└──────────────┬──────────────────────┘
               │
       ┌───────┴────────┐
       │                │
       ▼                ▼
┌──────────┐    ┌──────────────┐
│ ✓ Valid  │    │ ✗ 403 Error  │
│ App Check│    │ SHA-256 not  │
│ Token    │    │ registered   │
└──────────┘    └──────────────┘
```

---

## 🔐 Two-Factor Authentication Flow

```
┌─────────────────────┐
│  User Signs In      │
│  (Email + Password) │
└──────────┬──────────┘
           │
           ▼
┌─────────────────────────────────┐
│  Check if 2FA is Enabled        │
└──────────┬──────────────────────┘
           │
    ┌──────┴──────┐
    │             │
    ▼             ▼
┌─────────┐  ┌──────────────────┐
│ No 2FA  │  │  2FA Enabled     │
│ Sign In │  │  Request Code    │
│ Success │  └────────┬─────────┘
└─────────┘           │
                      ▼
           ┌──────────────────────┐
           │  Send SMS Code       │
           │  via Firebase Auth   │
           └──────────┬───────────┘
                      │
                      ▼
           ┌──────────────────────┐
           │  User Enters Code    │
           └──────────┬───────────┘
                      │
              ┌───────┴────────┐
              │                │
              ▼                ▼
       ┌──────────┐    ┌──────────┐
       │ ✓ Valid  │    │ ✗ Invalid│
       │ Code     │    │ Code     │
       │ Sign In  │    │ Retry    │
       │ Success  │    │          │
       └──────────┘    └──────────┘
```

---

## 🔧 Configuration Dependencies

```
┌─────────────────────────────────────────────────────────┐
│                  Firebase Console                        │
│                                                          │
│  ┌────────────────────────────────────────────────┐    │
│  │  Project Settings                              │    │
│  │  • Android app registered                      │    │
│  │  • Package name: com.yourpackage.name          │    │
│  │  • SHA-256 fingerprint added                   │    │
│  │  • google-services.json downloaded             │    │
│  └────────────────────────────────────────────────┘    │
│                                                          │
│  ┌────────────────────────────────────────────────┐    │
│  │  App Check                                     │    │
│  │  • App registered                              │    │
│  │  • Provider: Play Integrity                    │    │
│  │  • Debug tokens added                          │    │
│  │  • Enforcement: Unenforced (testing)           │    │
│  └────────────────────────────────────────────────┘    │
└─────────────────────────────────────────────────────────┘
                            │
                            ▼
┌─────────────────────────────────────────────────────────┐
│              Google Cloud Console                        │
│                                                          │
│  ┌────────────────────────────────────────────────┐    │
│  │  APIs & Services                               │    │
│  │  • Play Integrity API: ENABLED                 │    │
│  │  • Project linked to Firebase                  │    │
│  └────────────────────────────────────────────────┘    │
└─────────────────────────────────────────────────────────┘
                            │
                            ▼
┌─────────────────────────────────────────────────────────┐
│              Google Play Console                         │
│              (Production Only)                           │
│                                                          │
│  ┌────────────────────────────────────────────────┐    │
│  │  App Registration                              │    │
│  │  • App uploaded (internal testing minimum)     │    │
│  │  • Package name matches                        │    │
│  │  • Signed with release keystore                │    │
│  └────────────────────────────────────────────────┘    │
└─────────────────────────────────────────────────────────┘
                            │
                            ▼
┌─────────────────────────────────────────────────────────┐
│                  Your Android App                        │
│                                                          │
│  ┌────────────────────────────────────────────────┐    │
│  │  build.gradle                                  │    │
│  │  • applicationId matches package name          │    │
│  │  • Firebase dependencies added                 │    │
│  │  • google-services plugin applied              │    │
│  └────────────────────────────────────────────────┘    │
│                                                          │
│  ┌────────────────────────────────────────────────┐    │
│  │  app/google-services.json                      │    │
│  │  • Downloaded from Firebase Console            │    │
│  │  • Package name matches                        │    │
│  └────────────────────────────────────────────────┘    │
│                                                          │
│  ┌────────────────────────────────────────────────┐    │
│  │  MyApplication.kt                              │    │
│  │  • Initializes Firebase                        │    │
│  │  • Installs App Check provider                 │    │
│  └────────────────────────────────────────────────┘    │
│                                                          │
│  ┌────────────────────────────────────────────────┐    │
│  │  AndroidManifest.xml                           │    │
│  │  • android:name=".MyApplication"               │    │
│  │  • Package name matches                        │    │
│  └────────────────────────────────────────────────┘    │
└─────────────────────────────────────────────────────────┘
```

---

## ⚠️ Common Failure Points

```
┌─────────────────────────────────────────────────────────┐
│  403 Error: App attestation failed                       │
└─────────────────────────────────────────────────────────┘
                            │
        ┌───────────────────┼───────────────────┐
        │                   │                   │
        ▼                   ▼                   ▼
┌──────────────┐  ┌──────────────┐  ┌──────────────┐
│ SHA-256      │  │ Package Name │  │ Play         │
│ Not Added    │  │ Mismatch     │  │ Integrity    │
│              │  │              │  │ Not Enabled  │
│ FIX:         │  │ FIX:         │  │              │
│ Add to       │  │ Verify all   │  │ FIX:         │
│ Firebase     │  │ locations    │  │ Enable in    │
│ Console      │  │ match        │  │ Cloud        │
│              │  │              │  │ Console      │
└──────────────┘  └──────────────┘  └──────────────┘

        │                   │                   │
        ▼                   ▼                   ▼
┌──────────────┐  ┌──────────────┐  ┌──────────────┐
│ Debug Token  │  │ App Not in   │  │ Wrong        │
│ Not Added    │  │ Play Console │  │ Provider     │
│              │  │ (Production) │  │              │
│ FIX:         │  │              │  │ FIX:         │
│ Add token    │  │ FIX:         │  │ Use Debug    │
│ from Logcat  │  │ Upload to    │  │ provider for │
│ to Firebase  │  │ internal     │  │ debug builds │
│              │  │ testing      │  │              │
└──────────────┘  └──────────────┘  └──────────────┘
```

---

## ✅ Success Path

```
┌─────────────────────────────────────────────────────────┐
│  All Configuration Correct                               │
└─────────────────────────────────────────────────────────┘
                            │
                            ▼
┌─────────────────────────────────────────────────────────┐
│  App Starts → MyApplication.onCreate()                   │
└─────────────────────────────────────────────────────────┘
                            │
                            ▼
┌─────────────────────────────────────────────────────────┐
│  Firebase Initialized → App Check Provider Installed     │
└─────────────────────────────────────────────────────────┘
                            │
                            ▼
┌─────────────────────────────────────────────────────────┐
│  Token Request → Play Integrity / Debug Token Sent       │
└─────────────────────────────────────────────────────────┘
                            │
                            ▼
┌─────────────────────────────────────────────────────────┐
│  Firebase Validates → ✓ Token Approved                   │
└─────────────────────────────────────────────────────────┘
                            │
                            ▼
┌─────────────────────────────────────────────────────────┐
│  App Check Token Returned → Cached for Future Requests   │
└─────────────────────────────────────────────────────────┘
                            │
                            ▼
┌─────────────────────────────────────────────────────────┐
│  All Firebase Services Available                         │
│  • Firestore ✓                                          │
│  • Authentication ✓                                     │
│  • Storage ✓                                            │
│  • Functions ✓                                          │
│  • 2FA Enabled ✓                                        │
└─────────────────────────────────────────────────────────┘
```

---

## 🎯 Key Takeaways

1. **App Check is a security layer** that verifies your app before allowing Firebase access
2. **Play Integrity API** is Google's service for app attestation
3. **Debug mode** uses tokens for development, **Production** uses Play Integrity
4. **SHA-256 fingerprint** is critical - it identifies your app's signature
5. **Package name** must match everywhere (build.gradle, Firebase, Play Console)
6. **Configuration takes time** - wait 5-10 minutes for changes to propagate
7. **2FA requires App Check** to work properly and securely

---

## 📊 Verification Checklist

```
┌─────────────────────────────────────────────────────────┐
│  Before Testing                                          │
├─────────────────────────────────────────────────────────┤
│  [ ] SHA-256 added to Firebase Console                  │
│  [ ] Play Integrity API enabled                         │
│  [ ] Debug token added (debug builds)                   │
│  [ ] Package name matches everywhere                    │
│  [ ] google-services.json is current                    │
│  [ ] MyApplication in AndroidManifest                   │
│  [ ] Dependencies added to build.gradle                 │
│  [ ] Project cleaned and rebuilt                        │
│  [ ] App uninstalled and reinstalled                    │
│  [ ] Waited 10 minutes after config changes             │
└─────────────────────────────────────────────────────────┘
```

---

**This architecture ensures secure, verified access to Firebase services! 🔒**
