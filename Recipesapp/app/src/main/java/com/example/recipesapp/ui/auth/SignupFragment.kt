// Package declaration - organizes classes into ui.auth namespace
package com.example.recipesapp.ui.auth

// Import Android Bundle for state management
import android.os.Bundle
// Import Patterns utility for email validation (regex patterns)
import android.util.Patterns
// Import LayoutInflater to convert XML to View objects
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
// Import Toast for showing messages
import android.widget.Toast
// Import Fragment base class
import androidx.fragment.app.Fragment
// Import lifecycle scope for coroutines
import androidx.lifecycle.lifecycleScope
// Import R for accessing app resources
import com.example.recipesapp.R
// Import User data model
import com.example.recipesapp.data.model.User
// Import generated View Binding for fragment_signup.xml
import com.example.recipesapp.databinding.FragmentSignupBinding
// Import API classes for backend communication
import com.example.recipesapp.data.remote.AuthRetrofitInstance
import com.example.recipesapp.data.remote.SignupRequest
// Import SessionManager for auto-login after signup
import com.example.recipesapp.util.SessionManager
// Import UserStorageManager for saving new users
import com.example.recipesapp.util.UserStorageManager
// Import coroutines for async API calls
import kotlinx.coroutines.launch

/**
 * SignupFragment - Handles user registration UI and logic
 *
 * Purpose:
 * - Display signup form (full name, email, username, password, confirm password)
 * - Validate all user inputs
 * - Check for duplicate username/email
 * - Save new user to SharedPreferences
 * - Auto-login after successful registration
 * - Navigate to HomeFragment
 *
 * Validation Rules:
 * - Full name: min 3 characters, required
 * - Email: valid format (regex), required, unique
 * - Username: min 4 characters, alphanumeric + underscore only, unique
 * - Password: min 6 characters, required
 * - Confirm Password: must match password
 *
 * Flow:
 * 1. User fills form
 * 2. Click "Sign Up" button
 * 3. Validate all fields
 * 4. Check username/email not already registered
 * 5. Create User object
 * 6. Save to UserStorageManager (SharedPreferences)
 * 7. Auto-login (save session)
 * 8. Navigate to Home
 */
class SignupFragment : Fragment() {

    /**
     * View Binding - type-safe access to views
     * _binding: Nullable backing property
     * Set to null in onDestroyView to prevent memory leaks
     */
    private var _binding: FragmentSignupBinding? = null

    /**
     * binding: Non-null getter using backing property
     * !! operator throws exception if accessed after view destroyed
     * Only safe to use between onCreateView and onDestroyView
     */
    private val binding get() = _binding!!

    /**
     * UserStorageManager instance
     * Purpose: Save new users, check for duplicates
     * Storage: SharedPreferences (JSON array of User objects)
     */
    private lateinit var userStorageManager: UserStorageManager

    /**
     * SessionManager instance
     * Purpose: Auto-login after successful registration
     * Creates session without requiring login screen
     */
    private lateinit var sessionManager: SessionManager

    /**
     * onCreateView - Inflate the fragment's layout
     *
     * @param inflater - Converts fragment_signup.xml to View objects
     * @param container - Parent view (fragment_container)
     * @param savedInstanceState - Saved state from recreation
     * @return View - Root view of the fragment
     */
    override fun onCreateView(
        inflater: LayoutInflater, // System service for inflating layouts
        container: ViewGroup?, // Parent container from MainActivity
        savedInstanceState: Bundle? // Saved state (rotation, etc.)
    ): View {
        // Inflate layout using View Binding (no findViewById needed)
        _binding = FragmentSignupBinding.inflate(inflater, container, false)
        // Return root view to be displayed
        return binding.root
    }

    /**
     * onViewCreated - Called after view creation, safe to access views
     *
     * @param view - The inflated view
     * @param savedInstanceState - Previously saved state
     *
     * Setup:
     * 1. Initialize managers (UserStorage, Session)
     * 2. Setup button click listeners
     */
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        // Call parent implementation (required)
        super.onViewCreated(view, savedInstanceState)

        /**
         * Initialize UserStorageManager
         * requireContext() = Fragment's context (from MainActivity)
         * Used for: Accessing SharedPreferences to store users
         */
        userStorageManager = UserStorageManager(requireContext())

        /**
         * Initialize SessionManager
         * Used for: Auto-login after successful signup
         */
        sessionManager = SessionManager(requireContext())

        // Setup UI button listeners
        setupClickListeners()
    }

    /**
     * Setup click listeners for buttons
     *
     * Buttons:
     * 1. Sign Up button → validate and create account
     * 2. Login link → navigate to login screen
     */
    private fun setupClickListeners() {
        /**
         * Sign Up button listener
         * When clicked: Validate all inputs and create account
         */
        binding.signupButton.setOnClickListener {
            validateAndSignup() // Call validation and signup method
        }

        /**
         * Login link listener
         * When clicked: Navigate to LoginFragment
         * Use case: User already has account, wants to login instead
         */
        binding.loginLink.setOnClickListener {
            navigateToLogin() // Navigate to login screen
        }
    }

    /**
     * Validate all inputs and create account
     *
     * Validation order (fail-fast approach):
     * 1. Full name: not empty, min 3 chars
     * 2. Email: not empty, valid format
     * 3. Username: not empty, min 4 chars, alphanumeric, not taken
     * 4. Password: not empty, min 6 chars
     * 5. Confirm password: not empty, matches password
     *
     * If all validations pass → performSignup()
     */
    private fun validateAndSignup() {
        /**
         * Clear previous errors before new validation
         * Removes red error text from all TextInputLayouts
         */
        clearErrors()

        /**
         * Get input values and trim whitespace
         * trim() removes leading/trailing spaces
         * Example: "  john  " → "john"
         */
        val fullName = binding.fullNameInput.text.toString().trim()
        val email = binding.emailInput.text.toString().trim()
        val username = binding.usernameInput.text.toString().trim()
        val password = binding.passwordInput.text.toString().trim()
        val confirmPassword = binding.confirmPasswordInput.text.toString().trim()

        /**
         * when{} statement - checks conditions top-to-bottom
         * First matching condition executes, then returns (exits function)
         * Like if-else chain but more readable
         */
        when {
            /**
             * Validation 1: Full name required
             */
            fullName.isEmpty() -> {
                // Show error on TextInputLayout (red text below field)
                binding.fullNameInputLayout.error = "Full name is required"
                return // Stop validation, wait for user to fix
            }

            /**
             * Validation 2: Full name minimum length
             * Prevents single letters like "A"
             */
            fullName.length < 3 -> {
                binding.fullNameInputLayout.error = "Name must be at least 3 characters"
                return
            }

            /**
             * Validation 3: Email required
             */
            email.isEmpty() -> {
                binding.emailInputLayout.error = "Email is required"
                return
            }

            /**
             * Validation 4: Valid email format
             * Patterns.EMAIL_ADDRESS = Android regex for email validation
             * Checks for: name@domain.com format
             * matcher(email).matches() = returns true if email is valid
             */
            !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> {
                binding.emailInputLayout.error = "Invalid email format"
                return
            }

            /**
             * Validation 5: Username required
             */
            username.isEmpty() -> {
                binding.usernameInputLayout.error = "Username is required"
                return
            }

            /**
             * Validation 6: Username minimum length
             * Prevents very short usernames like "abc"
             */
            username.length < 4 -> {
                binding.usernameInputLayout.error = "Username must be at least 4 characters"
                return
            }

            /**
             * Validation 7: Username format (alphanumeric + underscore only)
             * Regex("^[a-zA-Z0-9_]+$") means:
             * ^ = start of string
             * [a-zA-Z0-9_]+ = one or more letters, numbers, or underscore
             * $ = end of string
             *
             * Valid: john_doe, user123, MY_USER
             * Invalid: john-doe, user@123, my user (spaces/special chars)
             */
            !username.matches(Regex("^[a-zA-Z0-9_]+$")) -> {
                binding.usernameInputLayout.error = "Username can only contain letters, numbers and underscore"
                return
            }

            /**
             * Validation 8: Username uniqueness
             * Check if username already exists in UserStorage
             * userStorageManager.usernameExists():
             * 1. Reads all users from SharedPreferences
             * 2. Checks if any user has this username
             * 3. Returns true if exists, false if available
             */
            userStorageManager.usernameExists(username) -> {
                binding.usernameInputLayout.error = "Username already exists"
                return
            }

            /**
             * Validation 9: Email uniqueness
             * Prevents multiple accounts with same email
             */
            userStorageManager.emailExists(email) -> {
                binding.emailInputLayout.error = "Email already registered"
                return
            }

            /**
             * Validation 10: Password required
             */
            password.isEmpty() -> {
                binding.passwordInputLayout.error = "Password is required"
                return
            }

            /**
             * Validation 11: Password minimum length
             * 6 characters = minimum for basic security
             * Production: Should be 8+ with complexity requirements
             */
            password.length < 6 -> {
                binding.passwordInputLayout.error = "Password must be at least 6 characters"
                return
            }

            /**
             * Validation 12: Confirm password required
             */
            confirmPassword.isEmpty() -> {
                binding.confirmPasswordInputLayout.error = "Please confirm password"
                return
            }

            /**
             * Validation 13: Passwords match
             * Prevents typos in password entry
             */
            password != confirmPassword -> {
                binding.confirmPasswordInputLayout.error = "Passwords do not match"
                return
            }

            /**
             * All validations passed!
             * else = default case when no validation fails
             */
            else -> {
                // Show loading state
                binding.signupButton.isEnabled = false
                binding.signupButton.text = "Creating account..."

                // Create account via backend API
                performSignup(fullName, email, password)
            }
        }
    }

    /**
     * Create user account via backend API after successful validation
     *
     * @param fullName - User's full name
     * @param email - User's email address
     * @param password - User's password (will be hashed by backend)
     *
     * Flow:
     * 1. Show loading state (disable button)
     * 2. Make API call to POST /auth/signup
     * 3. Backend validates, hashes password, creates user
     * 4. Backend returns JWT token + user data
     * 5. Save token to SessionManager
     * 6. Save session (auto-login)
     * 7. Show success message
     * 8. Navigate to home screen
     *
     * Uses coroutines (lifecycleScope.launch):
     * - Runs on background thread
     * - Automatically cancelled if fragment destroyed
     * - No memory leaks
     */
    private fun performSignup(fullName: String, email: String, password: String) {
        /**
         * Launch coroutine for API call (async operation)
         * lifecycleScope = tied to fragment lifecycle
         * Automatically cancelled when fragment is destroyed
         */
        lifecycleScope.launch {
            try {
                /**
                 * Make API call to backend
                 * POST /auth/signup
                 * Body: { "name": "...", "email": "...", "password": "..." }
                 *
                 * suspend function = runs on background thread
                 * Retrofit handles:
                 * - Converting SignupRequest to JSON
                 * - Making HTTP request
                 * - Converting JSON response to AuthResponse
                 */
                val response = AuthRetrofitInstance.authApi.signup(
                    SignupRequest(
                        name = fullName,
                        email = email,
                        password = password
                    )
                )

                /**
                 * Check if API call was successful
                 * response.isSuccessful = HTTP 200-299 status code
                 * response.body()?.success = backend's success flag
                 */
                if (response.isSuccessful && response.body()?.success == true) {
                    // Success: Extract data from response
                    val authResponse = response.body()!!
                    val token = authResponse.token ?: ""
                    val user = authResponse.user

                    /**
                     * Save authentication token to SessionManager
                     * Token format: "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
                     * Used for future authenticated API requests
                     */
                    sessionManager.saveToken(token)

                    /**
                     * Auto-login after successful registration
                     * Saves session so user doesn't have to login manually
                     * Stores: isLoggedIn = true, username, email
                     */
                    sessionManager.saveLoginSession(
                        username = user?.name ?: fullName,
                        email = email
                    )

                    /**
                     * Show success message
                     * Toast = temporary popup at bottom of screen
                     * LENGTH_LONG = 3.5 seconds display
                     */
                    Toast.makeText(
                        context,
                        "Account created successfully! Welcome, $fullName!",
                        Toast.LENGTH_LONG
                    ).show()

                    /**
                     * Navigate to home screen
                     * User is now registered and logged in
                     */
                    navigateToHome()
                } else {
                    /**
                     * API call failed
                     * Possible reasons:
                     * - Email already registered
                     * - Server error (500)
                     * - Validation error
                     */
                    val errorMessage = response.body()?.message
                        ?: "Failed to create account. Please try again."

                    // Show error message to user
                    showError(errorMessage)

                    // Reset button state
                    binding.signupButton.isEnabled = true
                    binding.signupButton.text = "Sign Up"
                }
            } catch (e: Exception) {
                /**
                 * Exception handling
                 * Catches:
                 * - Network errors (no internet, timeout)
                 * - JSON parsing errors
                 * - Unknown errors
                 */
                // Show error message to user
                showError("Network error: ${e.localizedMessage ?: "Please check your connection"}")

                // Reset button state
                binding.signupButton.isEnabled = true
                binding.signupButton.text = "Sign Up"
            }
        }
    }

    /**
     * Clear all error messages from form
     *
     * Called at start of validation to remove old errors
     * Sets error = null on all TextInputLayouts
     * Hides error message TextView
     */
    private fun clearErrors() {
        // Clear TextInputLayout errors (red text below fields)
        binding.fullNameInputLayout.error = null
        binding.emailInputLayout.error = null
        binding.usernameInputLayout.error = null
        binding.passwordInputLayout.error = null
        binding.confirmPasswordInputLayout.error = null

        // Hide error message TextView
        binding.errorMessage.visibility = View.GONE
    }

    /**
     * Show error message to user
     *
     * @param message - Error message to display
     *
     * Displays in TextView below form (red text)
     */
    private fun showError(message: String) {
        // Access errorMessage TextView
        binding.errorMessage.apply {
            // Set error text
            text = message
            // Make TextView visible
            visibility = View.VISIBLE
        }
    }

    /**
     * Navigate to HomeFragment
     *
     * Called after successful registration
     * No back stack = user can't press back to return to signup
     */
    private fun navigateToHome() {
        // Get FragmentManager from MainActivity
        parentFragmentManager.beginTransaction()
            // Replace SignupFragment with HomeFragment
            .replace(R.id.fragment_container, com.example.recipesapp.ui.home.HomeFragment.newInstance())
            // Commit transaction (apply changes)
            .commit()
    }

    /**
     * Navigate to LoginFragment
     *
     * Called when user clicks "Already have account? Login"
     */
    private fun navigateToLogin() {
        // Get FragmentManager from MainActivity
        parentFragmentManager.beginTransaction()
            // Replace SignupFragment with LoginFragment
            .replace(R.id.fragment_container, LoginFragment.newInstance())
            // Commit transaction
            .commit()
    }

    /**
     * onDestroyView - Fragment's view being destroyed
     *
     * Reasons:
     * - Screen rotation
     * - Navigating away
     * - Activity destroyed
     *
     * Important: Set _binding to null to prevent memory leak
     */
    override fun onDestroyView() {
        // Call parent implementation
        super.onDestroyView()

        /**
         * Release binding reference
         * Prevents: Fragment (alive) → View (destroyed) → Activity Context (leaked)
         * After this, accessing binding will crash (NPE) - catches bugs early
         */
        _binding = null
    }

    /**
     * Companion object - static members
     *
     * Factory method pattern for fragment creation
     */
    companion object {
        /**
         * Create new SignupFragment instance
         *
         * @return SignupFragment
         *
         * Usage: SignupFragment.newInstance()
         * Allows passing arguments via Bundle if needed later
         */
        fun newInstance() = SignupFragment()
    }
}

