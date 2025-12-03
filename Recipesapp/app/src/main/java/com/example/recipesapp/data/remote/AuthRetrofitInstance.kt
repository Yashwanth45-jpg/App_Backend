// Package declaration - organizes classes into data.remote namespace
package com.example.recipesapp.data.remote

// Import OkHttp for HTTP client and interceptors
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
// Import Retrofit for REST API client
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
// Import TimeUnit for connection timeout
import java.util.concurrent.TimeUnit

/**
 * AuthRetrofitInstance - Singleton object for authentication API client
 *
 * Purpose:
 * - Create and configure Retrofit instance for auth backend
 * - Provide centralized API instance (single source of truth)
 * - Configure HTTP logging for debugging
 * - Set timeouts for network requests
 *
 * Singleton Pattern:
 * - Only one instance created (lazy initialization)
 * - Shared across entire app
 * - Memory efficient and consistent
 */
object AuthRetrofitInstance {

    /**
     * BASE_URL - Authentication backend server URL
     *
     * IMPORTANT: Update this based on your setup:
     *
     * 1. If backend running on your computer:
     *    - Android Emulator: "http://10.0.2.2:5000/"
     *      (10.0.2.2 = special alias to host machine's localhost)
     *    - Physical Device (same WiFi): "http://YOUR_COMPUTER_IP:5000/"
     *      (Find IP: Windows → cmd → ipconfig → IPv4 Address)
     *
     * 2. If backend deployed to cloud (Heroku, AWS, etc):
     *    - Use deployed URL: "https://yourapp.herokuapp.com/"
     *
     * 3. If using ngrok for testing:
     *    - Use ngrok URL: "https://abc123.ngrok.io/"
     *
     * Current: Configured for Android Emulator
     */
    private const val BASE_URL = "http://10.0.2.2:5000/"

    /**
     * HttpLoggingInterceptor - Logs HTTP requests and responses
     *
     * Levels:
     * - NONE: No logs
     * - BASIC: Request method, URL, response code, time
     * - HEADERS: Basic + headers
     * - BODY: Everything including request/response body
     *
     * Usage:
     * - Development: BODY (see all data)
     * - Production: NONE or BASIC (performance + security)
     */
    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        // Set log level to BODY to see full requests/responses in Logcat
        level = HttpLoggingInterceptor.Level.BODY
    }

    /**
     * OkHttpClient - HTTP client with custom configuration
     *
     * Configurations:
     * - Logging interceptor: Log HTTP traffic
     * - Connect timeout: Time to establish connection (30 seconds)
     * - Read timeout: Time to read response (30 seconds)
     * - Write timeout: Time to write request (30 seconds)
     *
     * Why timeouts?
     * - Prevent app hanging on slow networks
     * - Provide better error handling
     * - Improve user experience
     */
    private val okHttpClient = OkHttpClient.Builder()
        // Add logging interceptor to see network requests in Logcat
        .addInterceptor(loggingInterceptor)
        // Set connection timeout (default 10s, we use 30s for slower networks)
        .connectTimeout(30, TimeUnit.SECONDS)
        // Set read timeout (waiting for server response)
        .readTimeout(30, TimeUnit.SECONDS)
        // Set write timeout (sending request data)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    /**
     * retrofit - Lazy-initialized Retrofit instance
     *
     * by lazy { }:
     * - Initialized only when first accessed
     * - Thread-safe (synchronized)
     * - Initialized once, reused always
     *
     * Configuration:
     * - baseUrl: Root URL for all API endpoints
     * - client: Custom OkHttpClient with logging and timeouts
     * - converterFactory: Gson for JSON serialization/deserialization
     *
     * Gson:
     * - Converts Kotlin objects to JSON (request body)
     * - Converts JSON to Kotlin objects (response)
     * - Automatic, no manual parsing needed
     */
    private val retrofit by lazy {
        Retrofit.Builder()
            // Set base URL (all endpoints relative to this)
            .baseUrl(BASE_URL)
            // Set custom HTTP client (with logging and timeouts)
            .client(okHttpClient)
            // Add Gson converter for JSON ↔ Kotlin object conversion
            .addConverterFactory(GsonConverterFactory.create())
            // Build Retrofit instance
            .build()
    }

    /**
     * authApi - Lazy-initialized AuthApiService instance
     *
     * Usage:
     * AuthRetrofitInstance.authApi.login(request)
     * AuthRetrofitInstance.authApi.signup(request)
     *
     * How it works:
     * 1. Retrofit reads AuthApiService interface
     * 2. Generates implementation at runtime
     * 3. Maps annotations (@POST, @GET) to HTTP requests
     * 4. Handles JSON conversion automatically
     *
     * Example call:
     * val response = AuthRetrofitInstance.authApi.login(
     *     LoginRequest("user@example.com", "password123")
     * )
     * if (response.isSuccessful) {
     *     val token = response.body()?.token
     *     val user = response.body()?.user
     * }
     */
    val authApi: AuthApiService by lazy {
        // Create implementation of AuthApiService interface
        retrofit.create(AuthApiService::class.java)
    }
}

