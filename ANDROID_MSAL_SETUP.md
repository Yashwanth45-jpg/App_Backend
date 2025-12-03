# Microsoft Authentication (MSAL) for Android

This guide shows how to implement Microsoft login in your Android app using MSAL (Microsoft Authentication Library).

## Backend Configuration

Your backend is already configured to accept Microsoft authentication at:
- **Endpoint**: `POST /auth/microsoft/mobile`
- **Your IP**: `http://10.20.1.229:5000`

---

## Android Studio Setup

### Step 1: Add MSAL Dependency

Add to your `build.gradle` (Module: app):

```gradle
dependencies {
    // Microsoft Authentication Library
    implementation 'com.microsoft.identity.client:msal:4.9.0'
    
    // Retrofit for API calls
    implementation 'com.squareup.retrofit2:retrofit:2.9.0'
    implementation 'com.squareup.retrofit2:converter-gson:2.9.0'
    
    // OkHttp
    implementation 'com.squareup.okhttp3:logging-interceptor:4.11.0'
    
    // Coroutines
    implementation 'org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3'
    
    // ViewModel and LiveData
    implementation 'androidx.lifecycle:lifecycle-viewmodel-ktx:2.6.2'
    implementation 'androidx.lifecycle:lifecycle-livedata-ktx:2.6.2'
}
```

### Step 2: Update AndroidManifest.xml

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">

    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />

    <application
        android:allowBackup="true"
        android:usesCleartextTraffic="true"
        android:icon="@mipmap/ic_launcher"
        android:label="@string/app_name"
        android:theme="@style/Theme.YourApp">
        
        <!-- MSAL Redirect Activity -->
        <activity
            android:name="com.microsoft.identity.client.BrowserTabActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.VIEW" />
                <category android:name="android.intent.category.DEFAULT" />
                <category android:name="android.intent.category.BROWSABLE" />
                <data
                    android:scheme="msauth"
                    android:host="com.yourpackagename"
                    android:path="/YOUR_SIGNATURE_HASH" />
            </intent-filter>
        </activity>

        <!-- Your activities -->
        <activity android:name=".LoginActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
        
    </application>

</manifest>
```

### Step 3: Create MSAL Configuration File

Create `res/raw/msal_config.json`:

```json
{
  "client_id": "6c138f00-e0a6-4648-99de-660c87a99918",
  "authorization_user_agent": "DEFAULT",
  "redirect_uri": "msauth://com.yourpackagename/YOUR_SIGNATURE_HASH",
  "account_mode": "SINGLE",
  "broker_redirect_uri_registered": true,
  "authorities": [
    {
      "type": "AAD",
      "audience": {
        "type": "AzureADandPersonalMicrosoftAccount",
        "tenant_id": "common"
      }
    }
  ]
}
```

### Step 4: Generate Signature Hash

Run this command in Android Studio Terminal to get your signature hash:

```bash
keytool -exportcert -alias androiddebugkey -keystore ~/.android/debug.keystore | openssl sha1 -binary | openssl base64
```

Password: `android`

Replace `YOUR_SIGNATURE_HASH` in both manifest and msal_config.json with the base64 encoded hash.

### Step 5: Update Azure App Registration

1. Go to Azure Portal → Your App (Recipe_App) → Authentication
2. Click "Add a platform" → Android
3. Enter your package name (e.g., `com.yourpackagename`)
4. Enter the signature hash from Step 4
5. Click "Configure"

---

## Android Code Implementation

### 1. API Service - Add Microsoft Endpoint

Create/Update `network/ApiService.kt`:

```kotlin
package com.yourapp.network

import retrofit2.Response
import retrofit2.http.*

interface ApiService {
    
    @POST("auth/microsoft/mobile")
    suspend fun microsoftLogin(@Body request: MicrosoftLoginRequest): Response<AuthResponse>
    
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
data class MicrosoftLoginRequest(
    val microsoftToken: String,
    val email: String,
    val name: String,
    val microsoftId: String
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

### 2. Retrofit Client

Create `network/RetrofitClient.kt`:

```kotlin
package com.yourapp.network

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {
    
    private const val BASE_URL = "http://10.20.1.229:5000/"
    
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

### 3. MSAL Manager

Create `auth/MsalManager.kt`:

```kotlin
package com.yourapp.auth

import android.app.Activity
import android.content.Context
import com.microsoft.identity.client.*
import com.microsoft.identity.client.exception.MsalException
import com.yourapp.R

class MsalManager(private val context: Context) {
    
    private var msalApp: ISingleAccountPublicClientApplication? = null
    
    fun initialize(callback: (Boolean) -> Unit) {
        PublicClientApplication.createSingleAccountPublicClientApplication(
            context,
            R.raw.msal_config,
            object : IPublicClientApplication.ISingleAccountApplicationCreatedListener {
                override fun onCreated(application: ISingleAccountPublicClientApplication?) {
                    msalApp = application
                    callback(true)
                }

                override fun onError(exception: MsalException?) {
                    exception?.printStackTrace()
                    callback(false)
                }
            }
        )
    }
    
    fun signIn(
        activity: Activity,
        onSuccess: (String, String, String, String) -> Unit, // token, email, name, id
        onError: (String) -> Unit
    ) {
        msalApp?.let { app ->
            val scopes = arrayOf("User.Read")
            
            app.signIn(
                activity,
                null,
                scopes,
                object : AuthenticationCallback {
                    override fun onSuccess(authenticationResult: IAuthenticationResult?) {
                        authenticationResult?.let { result ->
                            val accessToken = result.accessToken
                            val account = result.account
                            val email = account.username
                            val name = account.claims?.get("name") as? String ?: email
                            val id = account.id
                            
                            onSuccess(accessToken, email, name, id)
                        } ?: onError("Authentication result is null")
                    }

                    override fun onError(exception: MsalException?) {
                        onError(exception?.message ?: "Microsoft sign in failed")
                    }

                    override fun onCancel() {
                        onError("Sign in cancelled by user")
                    }
                }
            )
        } ?: onError("MSAL not initialized")
    }
    
    fun signOut(callback: (Boolean) -> Unit) {
        msalApp?.signOut(object : ISingleAccountPublicClientApplication.SignOutCallback {
            override fun onSignOut() {
                callback(true)
            }

            override fun onError(exception: MsalException) {
                exception.printStackTrace()
                callback(false)
            }
        })
    }
    
    fun getCurrentAccount(callback: (IAccount?) -> Unit) {
        msalApp?.getCurrentAccountAsync(object : ISingleAccountPublicClientApplication.CurrentAccountCallback {
            override fun onAccountLoaded(account: IAccount?) {
                callback(account)
            }

            override fun onAccountChanged(priorAccount: IAccount?, currentAccount: IAccount?) {
                callback(currentAccount)
            }

            override fun onError(exception: MsalException) {
                exception.printStackTrace()
                callback(null)
            }
        })
    }
}
```

### 4. Auth Repository

Create `repository/AuthRepository.kt`:

```kotlin
package com.yourapp.repository

import com.yourapp.network.*

class AuthRepository {
    private val apiService = RetrofitClient.apiService
    
    suspend fun microsoftLogin(
        microsoftToken: String,
        email: String,
        name: String,
        microsoftId: String
    ): AuthResponse? {
        return try {
            val response = apiService.microsoftLogin(
                MicrosoftLoginRequest(microsoftToken, email, name, microsoftId)
            )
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

### 5. Auth ViewModel

Create `viewmodel/AuthViewModel.kt`:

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
    
    private val _users = MutableLiveData<List<User>?>()
    val users: LiveData<List<User>?> = _users
    
    fun microsoftLogin(microsoftToken: String, email: String, name: String, microsoftId: String) {
        viewModelScope.launch {
            val result = repository.microsoftLogin(microsoftToken, email, name, microsoftId)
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

### 6. Token Manager

Create `utils/TokenManager.kt`:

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

### 7. Login Activity

Create `LoginActivity.kt`:

```kotlin
package com.yourapp

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.yourapp.auth.MsalManager
import com.yourapp.utils.TokenManager
import com.yourapp.viewmodel.AuthViewModel

class LoginActivity : AppCompatActivity() {
    
    private val viewModel: AuthViewModel by viewModels()
    private lateinit var tokenManager: TokenManager
    private lateinit var msalManager: MsalManager
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)
        
        tokenManager = TokenManager(this)
        msalManager = MsalManager(this)
        
        // Check if already logged in
        if (tokenManager.isLoggedIn()) {
            navigateToHome()
            return
        }
        
        initializeMsal()
        setupObservers()
        setupClickListeners()
    }
    
    private fun initializeMsal() {
        msalManager.initialize { success ->
            if (!success) {
                Toast.makeText(this, "Failed to initialize Microsoft Sign In", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun setupObservers() {
        viewModel.loginResult.observe(this) { response ->
            if (response?.success == true && response.token != null) {
                tokenManager.saveToken(response.token)
                Toast.makeText(this, "Login successful!", Toast.LENGTH_SHORT).show()
                navigateToHome()
            } else {
                Toast.makeText(this, "Login failed: ${response?.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
    
    private fun setupClickListeners() {
        findViewById<Button>(R.id.btnMicrosoftLogin).setOnClickListener {
            signInWithMicrosoft()
        }
    }
    
    private fun signInWithMicrosoft() {
        msalManager.signIn(
            activity = this,
            onSuccess = { accessToken, email, name, id ->
                // Send to backend
                viewModel.microsoftLogin(accessToken, email, name, id)
            },
            onError = { error ->
                Toast.makeText(this, "Microsoft sign in failed: $error", Toast.LENGTH_LONG).show()
            }
        )
    }
    
    private fun navigateToHome() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
```

### 8. Login Layout

Create `res/layout/activity_login.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:orientation="vertical"
    android:gravity="center"
    android:padding="24dp">

    <ImageView
        android:layout_width="120dp"
        android:layout_height="120dp"
        android:src="@mipmap/ic_launcher"
        android:layout_marginBottom="32dp"/>

    <TextView
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:text="Welcome to Recipe App"
        android:textSize="24sp"
        android:textStyle="bold"
        android:layout_marginBottom="16dp"/>

    <TextView
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:text="Sign in with your Microsoft account"
        android:textSize="14sp"
        android:textColor="@android:color/darker_gray"
        android:layout_marginBottom="48dp"/>

    <Button
        android:id="@+id/btnMicrosoftLogin"
        android:layout_width="match_parent"
        android:layout_height="56dp"
        android:text="Sign in with Microsoft"
        android:textColor="@android:color/white"
        android:background="@android:color/holo_blue_dark"
        android:textAllCaps="false"
        android:textSize="16sp"/>

</LinearLayout>
```

---

## Testing Steps

### 1. Start Backend Server

```bash
cd /c/Users/myash/Desktop/App_backend
npm start
```

### 2. Update Azure Configuration

- Go to Azure Portal → Recipe_App → Authentication
- Add Android platform with your package name and signature hash

### 3. Run Android App

1. Build and run the app
2. Click "Sign in with Microsoft"
3. Enter your Microsoft credentials (Yashwanth@indpro.se)
4. Grant permissions
5. App will authenticate and save JWT token

### 4. Test User List

Once logged in, you can:
- View all users who signed in
- Click on any user row to "login as" that user

---

## Troubleshooting

### Common Issues:

1. **Signature Hash Mismatch**
   - Regenerate hash: `keytool -exportcert -alias androiddebugkey -keystore ~/.android/debug.keystore | openssl sha1 -binary | openssl base64`
   - Update in Azure Portal and msal_config.json

2. **Network Error**
   - Ensure backend is running
   - Check IP address is correct (`10.20.1.229`)
   - Verify both devices on same WiFi

3. **MSAL Browser Issue**
   - Make sure BrowserTabActivity is in manifest
   - Verify redirect URI format

4. **Token Not Saved**
   - Check SharedPreferences permissions
   - Verify token is being returned from backend

---

## Security Notes

⚠️ **Production Checklist:**
- Use HTTPS instead of HTTP
- Store secrets securely (KeyStore)
- Implement token refresh logic
- Add proper error handling
- Implement certificate pinning
- Use ProGuard/R8 for code obfuscation
