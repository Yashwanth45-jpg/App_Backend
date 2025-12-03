# Backend Connection Setup Guide

## Overview
This guide explains how to connect your Android Recipes app frontend with the Node.js backend in `App_backend/`.

---

## 📁 Architecture

### Backend (Node.js + Express)
- **Location**: `app/App_backend/`
- **Purpose**: Authentication API with JWT tokens
- **Endpoints**:
  - `POST /auth/signup` - Register new user
  - `POST /auth/login` - Login existing user
  - `GET /api/users/me` - Get current user (requires token)

### Frontend (Android + Kotlin)
- **Location**: `app/src/main/java/com/example/recipesapp/`
- **Purpose**: Recipe app with authentication
- **API Integration**: Retrofit + OkHttp + Coroutines

---

## 🚀 Step-by-Step Setup

### Step 1: Install Backend Dependencies

1. **Navigate to backend folder**:
   ```bash
   cd app/App_backend
   ```

2. **Install Node.js packages**:
   ```bash
   npm install
   ```

3. **Verify `.env` file exists** (created automatically):
   ```bash
   # Check if .env file exists
   ls -la .env
   ```

---

### Step 2: Start the Backend Server

#### Option A: Development Mode (with auto-restart)
```bash
npm run dev
```

#### Option B: Production Mode
```bash
npm start
```

**Expected output**:
```
Server is running on port 5000
Environment: development
```

---

### Step 3: Configure Android App to Connect

#### For Android Emulator

The app is already configured to connect to `http://10.0.2.2:5000/`

**Why 10.0.2.2?**
- Android Emulator uses special IP addresses
- `10.0.2.2` = alias to host machine's `localhost`
- Backend running on your computer port 5000

**No changes needed** if using emulator!

#### For Physical Android Device (Same WiFi)

1. **Find your computer's IP address**:

   **Windows**:
   ```powershell
   ipconfig
   ```
   Look for "IPv4 Address" (e.g., `192.168.1.100`)

   **macOS/Linux**:
   ```bash
   ifconfig
   ```
   Look for "inet" under WiFi adapter

2. **Update AuthRetrofitInstance.kt**:
   ```kotlin
   // File: app/src/main/java/.../data/remote/AuthRetrofitInstance.kt
   
   // Change this line:
   private const val BASE_URL = "http://10.0.2.2:5000/"
   
   // To your computer's IP:
   private const val BASE_URL = "http://192.168.1.100:5000/"
   ```

3. **Allow backend to accept connections**:
   
   Backend is already configured to accept all origins:
   ```javascript
   // server.js
   app.use(cors({
     origin: true, // Allows all origins
     credentials: true
   }));
   ```

4. **Ensure both devices on same WiFi network**

---

### Step 4: Test the Connection

#### Test Backend is Running

**Using browser**:
```
http://localhost:5000/
```

**Expected response**:
```json
{
  "message": "Authentication API Server",
  "version": "1.0.0",
  "endpoints": {
    "signup": "POST /auth/signup",
    "login": "POST /auth/login",
    ...
  }
}
```

#### Test from Android App

1. **Sync Gradle** in Android Studio
2. **Run the app** on emulator or device
3. **Navigate to Signup**:
   - Enter name: John Doe
   - Enter email: john@example.com
   - Enter password: password123

4. **Check Android Logcat**:
   - Filter: `okhttp`
   - You should see HTTP requests and responses

5. **Check Backend console**:
   - You should see incoming requests:
     ```
     POST /auth/signup 201 123ms
     ```

---

## 🔍 How It Works

### 1. User Clicks "Sign Up"

**SignupFragment.kt** → `validateAndSignup()`
```kotlin
lifecycleScope.launch {
    val response = AuthRetrofitInstance.authApi.signup(
        SignupRequest(name, email, password)
    )
}
```

### 2. Retrofit Makes HTTP Request

**AuthRetrofitInstance** → **OkHttp** → **Internet**
```http
POST http://10.0.2.2:5000/auth/signup
Content-Type: application/json

{
  "name": "John Doe",
  "email": "john@example.com",
  "password": "password123"
}
```

### 3. Backend Processes Request

**server.js** → **routes/auth.js**
```javascript
router.post('/signup', async (req, res) => {
  // Validate input
  // Hash password
  // Create user
  // Generate JWT token
  // Send response
});
```

### 4. Backend Sends Response

```json
{
  "success": true,
  "message": "User registered successfully",
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "user": {
    "id": "123",
    "name": "John Doe",
    "email": "john@example.com",
    "provider": "local"
  }
}
```

### 5. Android App Receives Response

**SignupFragment.kt**
```kotlin
if (response.isSuccessful) {
    val token = response.body()?.token
    val user = response.body()?.user
    
    // Save token for future API calls
    sessionManager.saveToken(token)
    
    // Save session
    sessionManager.saveLoginSession(user.name, user.email)
    
    // Navigate to home
    navigateToHome()
}
```

---

## 📂 File Structure

### Backend Files
```
App_backend/
├── server.js              # Main Express server
├── package.json           # Dependencies
├── .env                   # Environment variables (JWT secret, etc)
├── config/
│   └── passport.js        # Passport OAuth config
├── middleware/
│   └── auth.js            # JWT verification middleware
├── models/
│   └── user.js            # User data model (in-memory for now)
└── routes/
    ├── auth.js            # Signup/Login endpoints
    └── users.js           # User profile endpoints
```

### Frontend Files
```
app/src/main/java/com/example/recipesapp/
├── data/
│   └── remote/
│       ├── AuthApiService.kt          # API endpoint definitions
│       ├── AuthRetrofitInstance.kt    # Retrofit configuration
│       ├── RecipeApiService.kt        # Recipe API (TheMealDB)
│       └── RetrofitInstance.kt        # Recipe Retrofit instance
├── ui/
│   └── auth/
│       ├── LoginFragment.kt           # Login screen (uses backend)
│       └── SignupFragment.kt          # Signup screen (uses backend)
└── util/
    └── SessionManager.kt              # Stores token & session
```

---

## 🔐 Authentication Flow

### Signup Flow
1. User enters: name, email, password
2. App validates input (format, length, etc)
3. App sends `POST /auth/signup` with data
4. Backend validates, hashes password, creates user
5. Backend generates JWT token
6. Backend sends: token + user data
7. App saves token to SessionManager
8. App auto-logs in user (saves session)
9. App navigates to home screen

### Login Flow
1. User enters: email, password
2. App validates input
3. App sends `POST /auth/login` with credentials
4. Backend verifies email and password
5. Backend generates JWT token
6. Backend sends: token + user data
7. App saves token to SessionManager
8. App saves session
9. App navigates to home screen

### Using Token for Protected Endpoints
```kotlin
// Example: Get current user profile
val token = sessionManager.getToken()
val response = AuthRetrofitInstance.authApi.getCurrentUser("Bearer $token")
```

---

## 🐛 Troubleshooting

### Error: "Failed to connect to /10.0.2.2:5000"

**Problem**: Backend not running or wrong IP

**Solutions**:
1. Check backend is running: `npm run dev`
2. Verify port 5000 is free: `netstat -an | findstr :5000`
3. Try different IP if using physical device

### Error: "Network error: timeout"

**Problem**: Network timeout

**Solutions**:
1. Increase timeout in `AuthRetrofitInstance.kt`:
   ```kotlin
   .connectTimeout(60, TimeUnit.SECONDS)
   .readTimeout(60, TimeUnit.SECONDS)
   ```
2. Check firewall settings
3. Ensure backend accepts connections from network

### Error: "Login failed. Please check your credentials"

**Problem**: Invalid email/password or user doesn't exist

**Solutions**:
1. Check backend logs for actual error
2. Verify user was created (check backend console)
3. Try creating new account first

### Not seeing HTTP logs in Logcat

**Problem**: Logging not configured

**Solution**: Check `AuthRetrofitInstance.kt`:
```kotlin
private val loggingInterceptor = HttpLoggingInterceptor().apply {
    level = HttpLoggingInterceptor.Level.BODY // Should be BODY
}
```

---

## 📝 Environment Variables (.env)

The backend uses environment variables for configuration:

```env
# Server port (default: 5000)
PORT=5000

# JWT secret key (CHANGE IN PRODUCTION!)
JWT_SECRET=your-super-secret-jwt-key

# JWT expiration (7 days)
JWT_EXPIRE=7d

# Session secret (CHANGE IN PRODUCTION!)
SESSION_SECRET=your-session-secret

# Environment (development/production)
NODE_ENV=development
```

**⚠️ IMPORTANT**: Change `JWT_SECRET` and `SESSION_SECRET` in production!

---

## 🔄 Data Flow Diagram

```
┌─────────────────┐
│  Android App    │
│  (LoginFragment)│
└────────┬────────┘
         │ 1. User enters email + password
         │
         ▼
┌─────────────────┐
│ AuthRetrofitInstance │ 2. Creates HTTP request
└────────┬────────┘
         │
         ▼
┌─────────────────┐
│    Internet     │ 3. Sends to backend
└────────┬────────┘
         │
         ▼
┌─────────────────┐
│  Backend Server │ 4. Processes login
│  (server.js)    │    - Validates credentials
└────────┬────────┘    - Generates JWT token
         │
         ▼
┌─────────────────┐
│  routes/auth.js │ 5. Returns response
└────────┬────────┘
         │
         ▼
┌─────────────────┐
│    Internet     │ 6. Sends response
└────────┬────────┘
         │
         ▼
┌─────────────────┐
│  LoginFragment  │ 7. Receives token + user
└────────┬────────┘
         │
         ▼
┌─────────────────┐
│ SessionManager  │ 8. Saves token locally
└────────┬────────┘
         │
         ▼
┌─────────────────┐
│  HomeFragment   │ 9. Navigates to home
└─────────────────┘
```

---

## ✅ Verification Checklist

- [ ] Backend dependencies installed (`npm install`)
- [ ] Backend server running (`npm run dev`)
- [ ] Backend accessible at http://localhost:5000/
- [ ] .env file exists with JWT_SECRET
- [ ] Android app Gradle synced
- [ ] Correct BASE_URL in AuthRetrofitInstance.kt
- [ ] OkHttp logging interceptor added
- [ ] Test signup creates user
- [ ] Test login returns token
- [ ] Token saved in SessionManager
- [ ] Can navigate to home after login

---

## 📚 Additional Resources

- **Retrofit**: https://square.github.io/retrofit/
- **OkHttp**: https://square.github.io/okhttp/
- **Express.js**: https://expressjs.com/
- **JWT**: https://jwt.io/
- **Android Network Security**: https://developer.android.com/training/articles/security-config

---

## 🎯 Next Steps

1. **Test the connection** with emulator
2. **Create a test account** via signup
3. **Login with test account**
4. **Check Logcat** for HTTP requests
5. **Verify token** is saved in SessionManager
6. **Test logout** functionality
7. **Deploy backend** to cloud (Heroku, AWS, etc) for production use

