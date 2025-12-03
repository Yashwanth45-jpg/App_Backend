// Package declaration - organizes classes into namespace
package com.example.recipesapp.util

// Import Android Context - provides access to app resources and services
import android.content.Context
// Import SharedPreferences - key-value storage for persistent data
import android.content.SharedPreferences

/**
 * SessionManager - Manages user login session data
 * Purpose: Store and retrieve user authentication state using SharedPreferences
 * Used by: LoginFragment, HomeFragment, ProfileFragment
 */
class SessionManager(context: Context) { // Constructor takes Context to access SharedPreferences

    // Private property to store SharedPreferences instance
    // Gets or creates SharedPreferences file named "RecipeAppSession"
    // MODE_PRIVATE = only this app can access the file
    private val prefs: SharedPreferences = context.getSharedPreferences(
        PREF_NAME, // File name: "RecipeAppSession.xml"
        Context.MODE_PRIVATE // Access mode: private to this app only
    )

    // Companion object - holds constants (like static in Java)
    // These values don't change throughout the app lifecycle
    companion object {
        // Name of the SharedPreferences file
        private const val PREF_NAME = "RecipeAppSession"
        // Key for storing login status (true/false)
        private const val KEY_IS_LOGGED_IN = "isLoggedIn"
        // Key for storing username
        private const val KEY_USERNAME = "username"
        // Key for storing email address
        private const val KEY_EMAIL = "email"
        // Key for storing JWT authentication token
        private const val KEY_AUTH_TOKEN = "authToken"
    }

    /**
     * Save login session data
     * Called when: User successfully logs in
     * Stores: username, email, and sets isLoggedIn = true
     */
    fun saveLoginSession(username: String, email: String) {
        // prefs.edit() - creates Editor to modify SharedPreferences
        prefs.edit().apply {
            // Store boolean value: isLoggedIn = true
            putBoolean(KEY_IS_LOGGED_IN, true)
            // Store string value: username
            putString(KEY_USERNAME, username)
            // Store string value: email
            putString(KEY_EMAIL, email)
            // apply() - saves changes asynchronously (in background)
            apply()
        }
    }

    /**
     * Check if user is currently logged in
     * Returns: true if user is logged in, false otherwise
     * Called when: App starts, navigating to protected screens
     */
    fun isLoggedIn(): Boolean {
        // Read boolean value from SharedPreferences
        // If key doesn't exist, return default value (false)
        return prefs.getBoolean(KEY_IS_LOGGED_IN, false)
    }

    /**
     * Get stored username
     * Returns: username as String, or null if not found
     * Called when: Displaying welcome message, profile screen
     */
    fun getUsername(): String? {
        // Read string value from SharedPreferences
        // If key doesn't exist, return null
        return prefs.getString(KEY_USERNAME, null)
    }

    /**
     * Get stored email address
     * Returns: email as String, or null if not found
     * Called when: Displaying user profile information
     */
    fun getEmail(): String? {
        // Read string value from SharedPreferences
        // If key doesn't exist, return null
        return prefs.getString(KEY_EMAIL, null)
    }

    /**
     * Save authentication token
     * Called when: User successfully logs in or signs up
     * Stores: JWT token from backend
     * Token used for: Authenticating API requests to backend
     */
    fun saveToken(token: String) {
        // prefs.edit() - creates Editor to modify SharedPreferences
        prefs.edit().apply {
            // Store JWT token string
            putString(KEY_AUTH_TOKEN, token)
            // apply() - saves changes asynchronously
            apply()
        }
    }

    /**
     * Get stored authentication token
     * Returns: JWT token as String, or null if not found
     * Called when: Making authenticated API requests to backend
     * Usage: Authorization: Bearer <token>
     */
    fun getToken(): String? {
        // Read token string from SharedPreferences
        // If key doesn't exist, return null
        return prefs.getString(KEY_AUTH_TOKEN, null)
    }

    /**
     * Clear all session data (logout)
     * Called when: User clicks logout button
     * Effect: Removes all data from SharedPreferences file
     *         Including: isLoggedIn, username, email, authToken
     */
    fun logout() {
        // prefs.edit() - create Editor
        // clear() - remove all key-value pairs
        // apply() - save changes
        prefs.edit().clear().apply()
    }
}

