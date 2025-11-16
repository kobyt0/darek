package com.yourpackage.name

import android.app.Application
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

/**
 * Application class for Firebase App Check initialization
 * 
 * IMPORTANT: Add this to your AndroidManifest.xml:
 * <application android:name=".MyApplication" ...>
 */
class MyApplication : Application() {
    
    companion object {
        private const val TAG = "MyApplication"
    }
    
    override fun onCreate() {
        super.onCreate()
        
        Log.d(TAG, "Initializing Firebase and App Check...")
        
        // Initialize Firebase first
        FirebaseApp.initializeApp(this)
        
        // Initialize App Check with appropriate provider
        setupAppCheck()
    }
    
    private fun setupAppCheck() {
        val firebaseAppCheck = FirebaseAppCheck.getInstance()
        
        // Choose provider based on build type
        if (BuildConfig.DEBUG) {
            // DEBUG MODE: Use Debug Provider
            // This will print a debug token to Logcat that you need to add to Firebase Console
            Log.w(TAG, "Using DEBUG App Check Provider")
            Log.w(TAG, "Look for 'App Check debug token' in Logcat and add it to Firebase Console")
            
            firebaseAppCheck.installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
        } else {
            // PRODUCTION MODE: Use Play Integrity
            Log.i(TAG, "Using Play Integrity App Check Provider")
            
            firebaseAppCheck.installAppCheckProviderFactory(
                PlayIntegrityAppCheckProviderFactory.getInstance()
            )
        }
        
        Log.d(TAG, "App Check initialized successfully")
    }
}
