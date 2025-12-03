# Android Studio Integration Guide

## Backend Setup

### 1. Find Your Computer's IP Address

**On Windows:**
```bash
ipconfig
```
Look for "IPv4 Address" (e.g., `192.168.1.100`)

**Your Backend URL will be:** `http://YOUR_IP:5000`

### 2. Start the Backend Server

```bash
npm start
```

Make sure your computer and Android device/emulator are on the **same WiFi network**.

---

## Android Studio Integration

### Step 1: Add Dependencies to `build.gradle` (Module: app)

```gradle
dependencies {
    // Retrofit for API calls
    implementation 'com.squareup.retrofit2:retrofit:2.9.0'
    implementation 'com.squareup.retrofit2:converter-gson:2.9.0'
    
    // OkHttp for logging
    implementation 'com.squareup.okhttp3:logging-interceptor:4.11.0'
    
    // Coroutines for async operations
    implementation 'org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3'
    
    // ViewModel and LiveData
    implementation 'androidx.lifecycle:lifecycle-viewmodel-ktx:2.6.2'
    implementation 'androidx.lifecycle:lifecycle-livedata-ktx:2.6.2'
}
```

### Step 2: Add Internet Permission to `AndroidManifest.xml`

```xml
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    
    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
    
    <application
        android:usesCleartextTraffic="true"
        ...>
        <!-- Your activities -->
    </application>
</manifest>
```

### Step 3: Create API Service

Create a new package `network` and add these files:

#### `ApiService.kt`
```kotlin
package com.yourapp.network

import retrofit2.Response
import retrofit2.http.*

interface ApiService {
    
    @POST("auth/signup")
    suspend fun signup(@Body request: SignupRequest): Response<AuthResponse>
    
    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): Response<AuthResponse>
    
    @GET("api/users")
    suspend fun getUsers(@Header("Authorization") token: String): Response<UsersResponse>
    
    @GET("api/users/me")
    suspend fun getCurrentUser(@Header("Authorization") token: String): Response<UserResponse>
    
    @POST("api/users/login-as")
    suspend fun loginAsUser(
        @Header("Authorization") token: String,
        @Body request: LoginAsRequest
    ): Response<AuthResponse>
}

// Request Models
data class SignupRequest(
    val email: String,
    val password: String,
    val name: String
)

data class LoginRequest(
    val email: String,
    val password: String
)

data class LoginAsRequest(
    val userId: String
)

// Response Models
data class AuthResponse(
    val success: Boolean,
    val message: String,
    val token: String?,
    val user: User?
)

data class User(
    val id: String,
    val email: String?,
    val name: String,
    val provider: String,
    val createdAt: String
)

data class UsersResponse(
    val success: Boolean,
    val count: Int,
    val users: List<User>
)

data class UserResponse(
    val success: Boolean,
    val user: User
)
```

#### `RetrofitClient.kt`
```kotlin
package com.yourapp.network

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {
    
    // Replace with your computer's IP address
    private const val BASE_URL = "http://192.168.1.100:5000/"
    
    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }
    
    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(loggingInterceptor)
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()
    
    private val retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
    
    val apiService: ApiService = retrofit.create(ApiService::class.java)
}
```

### Step 4: Create Repository

#### `AuthRepository.kt`
```kotlin
package com.yourapp.repository

import com.yourapp.network.*

class AuthRepository {
    private val apiService = RetrofitClient.apiService
    
    suspend fun signup(email: String, password: String, name: String): AuthResponse? {
        return try {
            val response = apiService.signup(SignupRequest(email, password, name))
            if (response.isSuccessful) {
                response.body()
            } else {
                null
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
    
    suspend fun login(email: String, password: String): AuthResponse? {
        return try {
            val response = apiService.login(LoginRequest(email, password))
            if (response.isSuccessful) {
                response.body()
            } else {
                null
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
    
    suspend fun getUsers(token: String): List<User>? {
        return try {
            val response = apiService.getUsers("Bearer $token")
            if (response.isSuccessful) {
                response.body()?.users
            } else {
                null
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
    
    suspend fun loginAsUser(token: String, userId: String): AuthResponse? {
        return try {
            val response = apiService.loginAsUser("Bearer $token", LoginAsRequest(userId))
            if (response.isSuccessful) {
                response.body()
            } else {
                null
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
```

### Step 5: Create ViewModel

#### `AuthViewModel.kt`
```kotlin
package com.yourapp.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yourapp.network.AuthResponse
import com.yourapp.network.User
import com.yourapp.repository.AuthRepository
import kotlinx.coroutines.launch

class AuthViewModel : ViewModel() {
    private val repository = AuthRepository()
    
    private val _loginResult = MutableLiveData<AuthResponse?>()
    val loginResult: LiveData<AuthResponse?> = _loginResult
    
    private val _signupResult = MutableLiveData<AuthResponse?>()
    val signupResult: LiveData<AuthResponse?> = _signupResult
    
    private val _users = MutableLiveData<List<User>?>()
    val users: LiveData<List<User>?> = _users
    
    fun signup(email: String, password: String, name: String) {
        viewModelScope.launch {
            val result = repository.signup(email, password, name)
            _signupResult.postValue(result)
        }
    }
    
    fun login(email: String, password: String) {
        viewModelScope.launch {
            val result = repository.login(email, password)
            _loginResult.postValue(result)
        }
    }
    
    fun getUsers(token: String) {
        viewModelScope.launch {
            val result = repository.getUsers(token)
            _users.postValue(result)
        }
    }
    
    fun loginAsUser(token: String, userId: String) {
        viewModelScope.launch {
            val result = repository.loginAsUser(token, userId)
            _loginResult.postValue(result)
        }
    }
}
```

### Step 6: Store Token Using SharedPreferences

#### `TokenManager.kt`
```kotlin
package com.yourapp.utils

import android.content.Context
import android.content.SharedPreferences

class TokenManager(context: Context) {
    private val prefs: SharedPreferences = 
        context.getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)
    
    fun saveToken(token: String) {
        prefs.edit().putString("jwt_token", token).apply()
    }
    
    fun getToken(): String? {
        return prefs.getString("jwt_token", null)
    }
    
    fun clearToken() {
        prefs.edit().remove("jwt_token").apply()
    }
    
    fun isLoggedIn(): Boolean {
        return getToken() != null
    }
}
```

### Step 7: Example Login Activity

#### `LoginActivity.kt`
```kotlin
package com.yourapp

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.yourapp.databinding.ActivityLoginBinding
import com.yourapp.utils.TokenManager
import com.yourapp.viewmodel.AuthViewModel

class LoginActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityLoginBinding
    private val viewModel: AuthViewModel by viewModels()
    private lateinit var tokenManager: TokenManager
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        tokenManager = TokenManager(this)
        
        // Check if already logged in
        if (tokenManager.isLoggedIn()) {
            navigateToHome()
            return
        }
        
        setupObservers()
        setupClickListeners()
    }
    
    private fun setupObservers() {
        viewModel.loginResult.observe(this) { response ->
            if (response?.success == true && response.token != null) {
                tokenManager.saveToken(response.token)
                Toast.makeText(this, "Login successful!", Toast.LENGTH_SHORT).show()
                navigateToHome()
            } else {
                Toast.makeText(this, "Login failed: ${response?.message}", Toast.LENGTH_SHORT).show()
            }
        }
        
        viewModel.signupResult.observe(this) { response ->
            if (response?.success == true && response.token != null) {
                tokenManager.saveToken(response.token)
                Toast.makeText(this, "Signup successful!", Toast.LENGTH_SHORT).show()
                navigateToHome()
            } else {
                Toast.makeText(this, "Signup failed: ${response?.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun setupClickListeners() {
        binding.btnLogin.setOnClickListener {
            val email = binding.etEmail.text.toString()
            val password = binding.etPassword.text.toString()
            
            if (email.isNotEmpty() && password.isNotEmpty()) {
                viewModel.login(email, password)
            } else {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
            }
        }
        
        binding.btnSignup.setOnClickListener {
            val email = binding.etEmail.text.toString()
            val password = binding.etPassword.text.toString()
            val name = binding.etName.text.toString()
            
            if (email.isNotEmpty() && password.isNotEmpty() && name.isNotEmpty()) {
                viewModel.signup(email, password, name)
            } else {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun navigateToHome() {
        startActivity(Intent(this, HomeActivity::class.java))
        finish()
    }
}
```

### Step 8: Example User List Activity (Shows all users)

#### `UserListActivity.kt`
```kotlin
package com.yourapp

import android.os.Bundle
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.yourapp.adapters.UserAdapter
import com.yourapp.databinding.ActivityUserListBinding
import com.yourapp.utils.TokenManager
import com.yourapp.viewmodel.AuthViewModel

class UserListActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityUserListBinding
    private val viewModel: AuthViewModel by viewModels()
    private lateinit var tokenManager: TokenManager
    private lateinit var userAdapter: UserAdapter
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityUserListBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        tokenManager = TokenManager(this)
        setupRecyclerView()
        setupObservers()
        loadUsers()
    }
    
    private fun setupRecyclerView() {
        userAdapter = UserAdapter { user ->
            // When user clicks on a row, login as that user
            tokenManager.getToken()?.let { token ->
                viewModel.loginAsUser(token, user.id)
            }
        }
        binding.rvUsers.apply {
            layoutManager = LinearLayoutManager(this@UserListActivity)
            adapter = userAdapter
        }
    }
    
    private fun setupObservers() {
        viewModel.users.observe(this) { users ->
            users?.let {
                userAdapter.submitList(it)
            }
        }
        
        viewModel.loginResult.observe(this) { response ->
            if (response?.success == true && response.token != null) {
                tokenManager.saveToken(response.token)
                Toast.makeText(this, "Logged in as ${response.user?.name}", Toast.LENGTH_SHORT).show()
                // Refresh the UI or navigate
            }
        }
    }
    
    private fun loadUsers() {
        tokenManager.getToken()?.let { token ->
            viewModel.getUsers(token)
        }
    }
}
```

---

## Testing Steps

1. **Start the backend server:**
   ```bash
   npm start
   ```

2. **Update `RetrofitClient.kt`** with your computer's IP address

3. **Ensure both devices are on the same WiFi network**

4. **Run your Android app**

5. **Test the flow:**
   - Signup a new user
   - Login with credentials
   - View user list
   - Click on a user row to login as them

---

## Troubleshooting

### Connection Issues:
- Make sure both devices are on the same WiFi
- Check Windows Firewall - allow port 5000
- Use `http://` not `https://` for local development
- Verify `usesCleartextTraffic="true"` in manifest

### Windows Firewall:
If Android can't connect, allow Node.js through Windows Firewall:
1. Windows Settings → Windows Security → Firewall & network protection
2. Advanced settings → Inbound Rules → New Rule
3. Port → TCP → Specific port: 5000
4. Allow the connection

### Get Your IP Address:
```bash
ipconfig
```
Look for "IPv4 Address" under your WiFi adapter.

---

## Microsoft OAuth for Android

For Microsoft login in Android, you'll need to use the **Microsoft Authentication Library (MSAL)**. This is more complex and requires additional setup. Let me know if you need help with this!
