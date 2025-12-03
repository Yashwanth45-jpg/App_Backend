// Package declaration - organizes classes into ui.auth namespace
package com.example.recipesapp.ui.auth

// Import Android Bundle for saving state
import android.os.Bundle
// Import LayoutInflater to convert XML to View objects
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
// Import Toast for showing short messages
import android.widget.Toast
// Import Fragment base class
import androidx.fragment.app.Fragment
// Import lifecycle scope for coroutines
import androidx.lifecycle.lifecycleScope
// Import R for accessing resources
import com.example.recipesapp.R
// Import generated View Binding class for fragment_login.xml
import com.example.recipesapp.databinding.FragmentLoginBinding
// Import API classes for backend communication
import com.example.recipesapp.data.remote.AuthRetrofitInstance
import com.example.recipesapp.data.remote.LoginRequest
// Import SessionManager for handling login session
import com.example.recipesapp.util.SessionManager
// Import UserStorageManager for fallback local storage
import com.example.recipesapp.util.UserStorageManager
// Import coroutines for async API calls
import kotlinx.coroutines.launch

/**
 * LoginFragment - Handles user login UI and logic
 *
 * Purpose:
 * - Display login form (username, password)
 * - Validate user input
 * - Check credentials against stored users
 * - Save session on successful login
 * - Navigate to HomeFragment after login
 *
 * Flow:
 * 1. User enters username and password
 * 2. Click "Login" button
 * 3. Validate input (not empty)
 * 4. Check credentials with UserStorageManager
 * 5. If valid → Save session → Navigate to Home
 * 6. If invalid → Show error message
 */
class LoginFragment : Fragment() {

    /**
     * View Binding - type-safe access to layout views
     *
     * private var _binding: nullable binding instance
     * - Set to null in onDestroyView to prevent memory leaks
     * - Nullable because view can be destroyed while fragment is alive
     */
    private var _binding: FragmentLoginBinding? = null

    /**
     * Backing property pattern for safe binding access
     * private val binding: non-null getter
     * - !! operator = throws exception if accessed after view destroyed
     * - Only use between onCreateView and onDestroyView
     * - Prevents null checks everywhere: binding.loginButton vs _binding?.loginButton
     */
    private val binding get() = _binding!!

    /**
     * SessionManager instance
     * lateinit = initialized later (in onViewCreated)
     * Purpose: Save/check login session using SharedPreferences
     */
    private lateinit var sessionManager: SessionManager

    /**
     * UserStorageManager instance
     * Purpose: Validate username/password against registered users
     * Storage: SharedPreferences (stores JSON array of users)
     */
    private lateinit var userStorageManager: UserStorageManager

    /**
     * onCreateView - Called to create the fragment's view hierarchy
     *
     * @param inflater - Converts XML layout to View objects
     * @param container - Parent view that fragment UI will be attached to
     * @param savedInstanceState - Previously saved state (null on first creation)
     * @return View - The root view of the fragment
     *
     * Process:
     * 1. Inflate fragment_login.xml using View Binding
     * 2. Store in _binding variable
     * 3. Return root view to be displayed
     */
    override fun onCreateView(
        inflater: LayoutInflater, // System service to inflate layouts
        container: ViewGroup?, // Parent container (fragment_container in MainActivity)
        savedInstanceState: Bundle? // Saved state from rotation/recreation
    ): View {
        // Inflate layout using View Binding (type-safe, no findViewById needed)
        _binding = FragmentLoginBinding.inflate(inflater, container, false)
        // Return the root view (entire layout)
        return binding.root
    }

    /**
     * onViewCreated - Called after view is created, safe to access views
     *
     * @param view - The view returned from onCreateView
     * @param savedInstanceState - Previously saved state
     *
     * Setup order:
     * 1. Initialize managers (SessionManager, UserStorageManager)
     * 2. Check if user already logged in → navigate to home
     * 3. Setup click listeners for buttons
     */
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        // Call parent implementation first (required)
        super.onViewCreated(view, savedInstanceState)

        /**
         * Initialize SessionManager with Context
         * requireContext() = Fragment method returning Activity's context
         * Context needed for: SharedPreferences access
         */
        sessionManager = SessionManager(requireContext())

        /**
         * Initialize UserStorageManager with Context
         * Used to: Validate credentials against stored users
         */
        userStorageManager = UserStorageManager(requireContext())

        /**
         * Auto-login check
         * If user already logged in (session exists), skip login screen
         * Use case: User closes app while logged in, reopens app
         */
        if (sessionManager.isLoggedIn()) {
            // Session exists → go directly to home
            navigateToHome()
            return // Stop further execution
        }

        // User not logged in → setup UI
        setupClickListeners()
    }

    /**
     * Setup click listeners for UI buttons
     *
     * Buttons:
     * 1. Login button → validate and login
     * 2. Register link → navigate to signup screen
     */
    private fun setupClickListeners() {
        /**
         * Login button click listener
         * When clicked: Validate input and attempt login
         */
        binding.loginButton.setOnClickListener {
            validateAndLogin() // Call validation method
        }

        /**
         * Register link click listener
         * When clicked: Navigate to SignupFragment
         * Use case: User doesn't have account yet
         */
        binding.registerLink.setOnClickListener {
            navigateToSignup() // Navigate to signup screen
        }
    }

    /**
     * Validate user input and attempt login via backend API
     *
     * Flow:
     * 1. Validate input (not empty, valid email format)
     * 2. Show loading state (disable button, show progress)
     * 3. Make API call to backend (POST /auth/login)
     * 4. Handle response:
     *    - Success: Save token, save session, navigate home
     *    - Error: Show error message, enable button again
     *
     * Uses coroutines (lifecycleScope.launch):
     * - Runs on background thread (network request)
     * - Automatically cancelled if fragment destroyed
     * - No memory leaks
     */
    private fun validateAndLogin() {
        // Get email from EditText, trim whitespace
        val email = binding.usernameInput.text.toString().trim()
        // Get password from EditText, trim whitespace
        val password = binding.passwordInput.text.toString().trim()

        /**
         * when{} = Kotlin's switch statement
         * Checks conditions top-to-bottom, executes first match
         */
        when {
            // Check if email is empty
            email.isEmpty() -> {
                // Show error on TextInputLayout (red text under field)
                binding.usernameInputLayout.error = "Email is required"
                return // Stop execution, wait for user to fix
            }
            // Check if email format is valid (contains @)
            !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches() -> {
                binding.usernameInputLayout.error = "Please enter a valid email"
                return
            }
            // Check if password is empty
            password.isEmpty() -> {
                // Show error on TextInputLayout
                binding.passwordInputLayout.error = "Password is required"
                return // Stop execution
            }
            // All validations passed → attempt login
            else -> {
                // Clear any previous errors
                binding.usernameInputLayout.error = null
                binding.passwordInputLayout.error = null

                // Show loading state
                binding.loginButton.isEnabled = false
                binding.loginButton.text = "Logging in..."

                // Launch coroutine for API call (async operation)
                lifecycleScope.launch {
                    try {
                        /**
                         * Make API call to backend
                         * POST /auth/login
                         * Body: { "email": "user@example.com", "password": "password123" }
                         *
                         * suspend function = runs on background thread
                         * Retrofit handles:
                         * - Converting LoginRequest to JSON
                         * - Making HTTP request
                         * - Converting JSON response to AuthResponse
                         */
                        val response = AuthRetrofitInstance.authApi.login(
                            LoginRequest(email, password)
                        )

                        /**
                         * Check if API call was successful
                         * response.isSuccessful = HTTP 200-299 status code
                         */
                        if (response.isSuccessful && response.body()?.success == true) {
                            // Success: Extract data from response
                            val authResponse = response.body()!!
                            val token = authResponse.token ?: ""
                            val user = authResponse.user

                            /**
                             * Save authentication token to SessionManager
                             * Token used for future API requests:
                             * - Authorization: Bearer <token>
                             * - Backend verifies token and returns user data
                             */
                            sessionManager.saveToken(token)

                            /**
                             * Save login session to SharedPreferences
                             * Stores: isLoggedIn = true, username, email
                             */
                            sessionManager.saveLoginSession(
                                username = user?.name ?: email.substringBefore("@"),
                                email = email
                            )

                            /**
                             * Show success message
                             * Toast = short popup at bottom of screen
                             */
                            Toast.makeText(
                                context,
                                "Welcome back, ${user?.name ?: "User"}!",
                                Toast.LENGTH_SHORT
                            ).show()

                            /**
                             * Navigate to home screen
                             * User can now see recipes
                             */
                            navigateToHome()
                        } else {
                            /**
                             * API call failed
                             * Possible reasons:
                             * - Invalid credentials (wrong email/password)
                             * - Server error (500)
                             * - Network error
                             */
                            val errorMessage = response.body()?.message
                                ?: "Login failed. Please check your credentials."

                            // Show error message to user
                            showError(errorMessage)

                            // Reset button state
                            binding.loginButton.isEnabled = true
                            binding.loginButton.text = "Login"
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
                        binding.loginButton.isEnabled = true
                        binding.loginButton.text = "Login"
                    }
                }
            }
        }
    }

    /**
     * Perform login after successful validation
     *
     * @param username - Validated username
     * @param email - User's email from stored data
     *
     * Actions:
     * 1. Save session to SharedPreferences
     * 2. Show welcome message
     * 3. Navigate to home screen
     */
    private fun performLogin(username: String, email: String) {
        /**
         * Save login session to SharedPreferences
         * SessionManager.saveLoginSession():
         * 1. Stores isLoggedIn = true
         * 2. Stores username
         * 3. Stores email
         * 4. Saved to: /data/data/com.example.recipesapp/shared_prefs/RecipeAppSession.xml
         */
        sessionManager.saveLoginSession(
            username = username, // Named parameter for clarity
            email = email
        )

        /**
         * Show success message using Toast
         * Toast = short popup message at bottom of screen
         * LENGTH_SHORT = 2 seconds display
         */
        Toast.makeText(context, "Welcome back, $username!", Toast.LENGTH_SHORT).show()

        /**
         * Navigate to home screen
         * User is now logged in and can see recipes
         */
        navigateToHome()
    }

    /**
     * Navigate to HomeFragment
     *
     * Fragment transaction:
     * 1. Get FragmentManager from parent activity
     * 2. Begin transaction
     * 3. Replace current fragment with HomeFragment
     * 4. Commit transaction
     *
     * No addToBackStack() = user can't press back to return to login
     * (Logged in users shouldn't return to login screen)
     */
    private fun navigateToHome() {
        // Get FragmentManager from MainActivity
        parentFragmentManager.beginTransaction()
            // Replace LoginFragment with HomeFragment
            .replace(R.id.fragment_container, com.example.recipesapp.ui.home.HomeFragment.newInstance())
            // Commit the transaction (apply changes)
            .commit()
    }

    /**
     * Navigate to SignupFragment
     *
     * Called when: User clicks "Register" link
     * Fragment transaction with no back stack (standard navigation)
     */
    private fun navigateToSignup() {
        // Get FragmentManager from MainActivity
        parentFragmentManager.beginTransaction()
            // Replace LoginFragment with SignupFragment
            .replace(R.id.fragment_container, SignupFragment.newInstance())
            // Commit the transaction
            .commit()
    }

    /**
     * Show error message to user
     *
     * @param message - Error message to display
     *
     * Displays error in TextView below form
     * (Red text, visible = true)
     */
    private fun showError(message: String) {
        // Access errorMessage TextView using binding
        binding.errorMessage.apply {
            // Set error text
            text = message
            // Make TextView visible
            visibility = View.VISIBLE
        }
    }

    /**
     * onDestroyView - Called when fragment's view is destroyed
     *
     * Reasons for destruction:
     * - Screen rotation
     * - Navigating away from fragment
     * - Activity destroyed
     *
     * Important: Set _binding to null to prevent memory leaks
     * Why? Fragment can outlive its view, so we must release view references
     */
    override fun onDestroyView() {
        // Call parent implementation
        super.onDestroyView()

        /**
         * Release binding reference
         * Prevents memory leak: Fragment holds View → View holds Context → Context leaked
         * After this line, accessing binding will crash (good - catches bugs early)
         */
        _binding = null
    }

    /**
     * Companion object - holds static members (like static in Java)
     *
     * Factory method pattern:
     * - Encapsulates fragment creation
     * - Can pass arguments via Bundle if needed
     * - Standard Android pattern for fragments
     */
    companion object {
        /**
         * Create new instance of LoginFragment
         *
         * @return LoginFragment instance
         *
         * Usage: LoginFragment.newInstance()
         * Better than: LoginFragment() (doesn't allow passing arguments)
         */
        fun newInstance() = LoginFragment()
    }
}

