// Package declaration - organizes classes into util namespace
package com.example.recipesapp.util

// Import Android Context - provides access to app resources
import android.content.Context
// Import SharedPreferences - persistent key-value storage
import android.content.SharedPreferences
// Import User data model - represents registered user
import com.example.recipesapp.data.model.User
// Import Gson - Google's JSON parsing library
import com.google.gson.Gson
// Import TypeToken - helps Gson parse complex types like List<User>
import com.google.gson.reflect.TypeToken

/**
 * UserStorageManager - Manages user registration and validation
 * Purpose: Store registered users in SharedPreferences as JSON
 * Used by: SignupFragment, LoginFragment
 * Storage format: List of User objects serialized as JSON string
 */
class UserStorageManager(context: Context) { // Constructor takes Context for SharedPreferences

    // SharedPreferences instance for storing user data
    // File name: "UserStorage.xml"
    private val prefs: SharedPreferences = context.getSharedPreferences(
        PREF_NAME, // File name constant
        Context.MODE_PRIVATE // Only this app can access
    )

    // Gson instance - converts objects to/from JSON
    // Used to serialize List<User> to JSON string
    private val gson = Gson()

    // Companion object - static constants
    companion object {
        // SharedPreferences file name
        private const val PREF_NAME = "UserStorage"
        // Key for storing users list as JSON
        private const val KEY_USERS = "users"
    }

    /**
     * Get all registered users
     * Returns: List of User objects from SharedPreferences
     * Process: JSON string → Gson → List<User>
     */
    fun getAllUsers(): List<User> {
        // Read JSON string from SharedPreferences
        // Returns null if key doesn't exist
        val json = prefs.getString(KEY_USERS, null) ?: return emptyList()

        // Create TypeToken for List<User> (Gson needs this for generics)
        val type = object : TypeToken<List<User>>() {}.type

        // Convert JSON string to List<User>
        // Returns null if JSON is invalid, then fallback to empty list
        return gson.fromJson(json, type) ?: emptyList()
    }

    /**
     * Save a new user (registration)
     * Returns: true if successful, false if username/email already exists
     * Process: Check duplicates → Add to list → Convert to JSON → Save
     */
    fun saveUser(user: User): Boolean {
        // Get current users and convert to mutable list
        val users = getAllUsers().toMutableList()

        // Check if username already exists
        // any{} returns true if at least one element matches
        if (users.any { it.username == user.username }) {
            return false // Username taken
        }

        // Check if email already exists
        if (users.any { it.email == user.email }) {
            return false // Email already registered
        }

        // Add new user to list
        users.add(user)

        // Convert list to JSON string
        val json = gson.toJson(users)

        // Save to SharedPreferences
        // edit() → putString() → apply()
        prefs.edit().putString(KEY_USERS, json).apply()

        return true // Registration successful
    }

    /**
     * Validate user credentials (login)
     * Returns: User object if credentials match, null otherwise
     * Used by: LoginFragment during login process
     */
    fun validateUser(username: String, password: String): User? {
        // Get all registered users
        val users = getAllUsers()

        // Find user with matching username AND password
        // find{} returns first matching element or null
        return users.find { it.username == username && it.password == password }
    }

    /**
     * Check if username exists
     * Returns: true if username is taken, false if available
     * Used by: SignupFragment to validate unique username
     */
    fun usernameExists(username: String): Boolean {
        // Check if any user has this username
        return getAllUsers().any { it.username == username }
    }

    /**
     * Check if email exists
     * Returns: true if email is already registered, false if available
     * Used by: SignupFragment to validate unique email
     */
    fun emailExists(email: String): Boolean {
        // Check if any user has this email
        return getAllUsers().any { it.email == email }
    }
}

