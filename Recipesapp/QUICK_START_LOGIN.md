# 🚀 Quick Start Guide - Login & Signup

## 📱 What's New in Your Recipe App

Your Recipe App now has **complete user authentication**! Users must login to access recipes.

---

## 🎯 Quick Test Steps

### **Method 1: Create New Account**
1. Open app
2. You'll see the **Login Screen**
3. Click "**Don't have an account? Register**"
4. Fill in the signup form:
   - Full Name: `Test User`
   - Email: `test@example.com`
   - Username: `testuser`
   - Password: `test123`
   - Confirm Password: `test123`
5. Click "**Sign Up**"
6. ✅ You'll be logged in automatically and see recipes!

### **Method 2: Use Existing Account (Demo)**
If you don't want to create an account, the demo credentials displayed on the login screen still work, but only if no users have been registered yet.

---

## 🔐 Features You Can Test

### **1. Sign Up (Registration)**
- Click "Don't have an account? Register"
- Test validations:
  - Try empty fields → Error messages appear
  - Try short username (less than 4 chars) → Error
  - Try invalid email → Error
  - Try mismatched passwords → Error
  - Try duplicate username → Error

### **2. Login**
- Enter username and password
- Click "Login"
- Wrong credentials → Error message
- Correct credentials → Navigate to recipes

### **3. Session Persistence**
- Login to the app
- Close the app completely
- Reopen the app
- ✅ You stay logged in! No need to login again

### **4. View Profile**
- After login, click **menu (⋮)** in top-right
- Click "**Profile**"
- See your username and email

### **5. Logout**
- Click **menu (⋮)** in top-right
- Click "**Logout**"
- Confirm in dialog
- ✅ You're logged out and back to login screen

---

## 📊 What Happens Behind the Scenes

```
User Journey:

┌─────────────┐
│  App Opens  │
└──────┬──────┘
       │
       ▼
┌──────────────────┐
│ Check Session?   │
└──────┬───────────┘
       │
       ├─── Yes (Logged In) ────▶ Home Screen (Recipes)
       │
       └─── No (Not Logged In) ─▶ Login Screen
                                      │
                                      ├─── Login ────▶ Home Screen
                                      │
                                      └─── Signup ───▶ Home Screen
```

---

## 💾 Where Data is Stored

All user data is stored **locally on your device** using SharedPreferences:

- **User Accounts**: Stored in `UserStorage`
- **Login Session**: Stored in `RecipeAppSession`
- **Recipes**: Stored in Room Database (as before)

**Important:** Data persists even after app restart!

---

## 🧪 Testing Checklist

- [ ] App opens to login screen (first time)
- [ ] Can create new account
- [ ] Input validations work
- [ ] Can login with created account
- [ ] Session persists after app restart
- [ ] Can view profile from menu
- [ ] Can logout successfully
- [ ] After logout, can't access recipes
- [ ] Duplicate username/email is prevented
- [ ] Welcome message appears after login

---

## 🎨 UI Screens Overview

### **1. Login Screen**
- Username input
- Password input (with show/hide toggle)
- Login button
- Link to signup

### **2. Signup Screen**
- Full name input
- Email input
- Username input
- Password input
- Confirm password input
- Sign up button
- Link to login

### **3. Home Screen (Recipes)**
- Recipe grid (2 columns)
- Pull to refresh
- Menu with Profile & Logout

### **4. Recipe Detail Screen**
- Recipe image
- Ingredients
- Instructions
- Edit, Save, Delete buttons
- **Back button** to return to home

---

## 🐛 Troubleshooting

### **Can't login?**
- Make sure you created an account first
- Check username/password spelling
- Username is case-sensitive

### **Already have an account error?**
- Username or email already registered
- Try a different username/email

### **App crashes?**
- Check if you filled all required fields
- Make sure password is at least 6 characters

### **Want to start fresh?**
- Clear app data:
  - Settings → Apps → Recipe App → Storage → Clear Data
- Or uninstall and reinstall the app

---

## 🎯 Default Test Credentials

You can use these for quick testing (if you want to skip signup):

**Just create these accounts through signup:**
- Username: `admin` | Password: `admin123`
- Username: `test` | Password: `test123`
- Username: `demo` | Password: `demo123`

---

## 📝 Summary

✅ **Login & Signup fully working**  
✅ **Session management implemented**  
✅ **Input validation active**  
✅ **Logout functionality ready**  
✅ **Profile view available**  
✅ **Build successful - no errors**  
✅ **App installed on device**  

**You can now run and test the app!** 🎉

---

**Need Help?**  
Check `LOGIN_SIGNUP_IMPLEMENTATION.md` for detailed documentation.

