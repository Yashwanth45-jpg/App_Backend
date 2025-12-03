// Package declaration - organizes classes into data.remote namespace
package com.example.recipesapp.data.remote

// Import Retrofit annotations for HTTP methods
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST

/**
 * AuthApiService - Interface defining authentication API endpoints
 *
 * Purpose:
 * - Define HTTP endpoints for authentication (login, signup)
 * - Used by Retrofit to generate implementation at runtime
 *
 * Retrofit automatically:
 * - Converts request objects to JSON
 * - Makes HTTP request to backend
 * - Converts JSON response to response objects
 * - Handles network errors
 */
interface AuthApiService {

    /**
     * Login endpoint
     * POST /auth/login
     *
     * @param request - Contains email and password
     * @return Response<AuthResponse> - Contains token and user data
     *
     * Flow:
     * 1. Send email + password to backend
     * 2. Backend validates credentials
     * 3. Backend returns JWT token + user info
     * 4. App stores token for future requests
     */
    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): Response<AuthResponse>

    /**
     * Signup endpoint
     * POST /auth/signup
     *
     * @param request - Contains name, email, password
     * @return Response<AuthResponse> - Contains token and user data
     *
     * Flow:
     * 1. Send user details to backend
     * 2. Backend creates new user (hashes password)
     * 3. Backend returns JWT token + user info
     * 4. App stores token and auto-login
     */
    @POST("auth/signup")
    suspend fun signup(@Body request: SignupRequest): Response<AuthResponse>

    /**
     * Get current user profile
     * GET /api/users/me
     *
     * @param token - JWT token in Authorization header
     * @return Response<UserResponse> - User profile data
     *
     * Used to verify token and get user info
     */
    @GET("api/users/me")
    suspend fun getCurrentUser(@Header("Authorization") token: String): Response<UserResponse>
}

/**
 * LoginRequest - Data class for login API request body
 *
 * @property email - User's email address
 * @property password - User's password (sent securely over HTTPS)
 *
 * Converted to JSON:
 * {
 *   "email": "user@example.com",
 *   "password": "password123"
 * }
 */
data class LoginRequest(
    val email: String,
    val password: String
)

/**
 * SignupRequest - Data class for signup API request body
 *
 * @property name - User's full name
 * @property email - User's email address
 * @property password - User's password (hashed by backend)
 *
 * Converted to JSON:
 * {
 *   "name": "John Doe",
 *   "email": "john@example.com",
 *   "password": "password123"
 * }
 */
data class SignupRequest(
    val name: String,
    val email: String,
    val password: String
)

/**
 * AuthResponse - Data class for authentication API response
 *
 * @property success - Whether request was successful
 * @property message - Success or error message
 * @property token - JWT token for authentication
 * @property user - User data object
 *
 * Example JSON response:
 * {
 *   "success": true,
 *   "message": "Login successful",
 *   "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
 *   "user": {
 *     "id": "123",
 *     "name": "John Doe",
 *     "email": "john@example.com",
 *     "provider": "local"
 *   }
 * }
 */
data class AuthResponse(
    val success: Boolean,
    val message: String,
    val token: String?,
    val user: UserData?
)

/**
 * UserResponse - Data class for user profile API response
 *
 * @property success - Whether request was successful
 * @property user - User data object
 */
data class UserResponse(
    val success: Boolean,
    val user: UserData?
)

/**
 * UserData - Data class representing user information
 *
 * @property id - Unique user identifier
 * @property name - User's full name
 * @property email - User's email address
 * @property provider - Authentication provider ("local" or "microsoft")
 */
data class UserData(
    val id: String,
    val name: String,
    val email: String,
    val provider: String
)

