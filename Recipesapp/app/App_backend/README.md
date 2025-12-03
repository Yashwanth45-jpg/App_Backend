# Authentication Backend with JWT and Microsoft OAuth

A Node.js Express.js authentication backend with JWT tokens, user management, and Microsoft OAuth login integration.

## Features

- ✅ **JWT Authentication**: Secure token-based authentication
- ✅ **User Signup/Login**: Traditional email/password authentication
- ✅ **Microsoft OAuth**: Login with Microsoft account
- ✅ **User Management**: View all registered users
- ✅ **Login as User**: Click on any user in the table to login as them
- ✅ **Protected Routes**: Middleware for securing endpoints

## Project Structure

```
App_backend/
├── config/
│   └── passport.js          # Passport Microsoft OAuth configuration
├── middleware/
│   └── auth.js              # JWT authentication middleware
├── models/
│   └── user.js              # User model (in-memory storage)
├── routes/
│   ├── auth.js              # Authentication routes
│   └── users.js             # User management routes
├── .env.example             # Environment variables template
├── .gitignore
├── package.json
├── server.js                # Main application entry point
└── README.md
```

## Prerequisites

- Node.js (v14 or higher)
- npm or yarn
- Microsoft Azure account (for OAuth)

## Installation

1. **Install dependencies**:
   ```bash
   npm install
   ```

2. **Set up environment variables**:
   - Copy `.env.example` to `.env`:
     ```bash
     cp .env.example .env
     ```
   - Update the `.env` file with your configuration:
     - Generate a secure `JWT_SECRET`
     - Generate a secure `SESSION_SECRET`
     - Add your Microsoft OAuth credentials

3. **Configure Microsoft OAuth** (Optional):
   - Go to [Azure Portal](https://portal.azure.com/)
   - Register a new application
   - Get your Client ID and Client Secret
   - Set the redirect URI to: `http://localhost:5000/auth/microsoft/callback`
   - Update `MICROSOFT_CLIENT_ID` and `MICROSOFT_CLIENT_SECRET` in `.env`

## Running the Application

**Development mode** (with auto-restart):
```bash
npm run dev
```

**Production mode**:
```bash
npm start
```

The server will start on `http://localhost:5000`

## API Endpoints

### Authentication Routes

#### Sign Up
```http
POST /auth/signup
Content-Type: application/json

{
  "email": "user@example.com",
  "password": "yourpassword",
  "name": "User Name"
}
```

#### Login
```http
POST /auth/login
Content-Type: application/json

{
  "email": "user@example.com",
  "password": "yourpassword"
}
```

#### Microsoft OAuth Login
```http
GET /auth/microsoft
```
Redirects to Microsoft login page.

### User Routes (Protected)

All user routes require JWT token in the Authorization header:
```
Authorization: Bearer <your-jwt-token>
```

#### Get All Users
```http
GET /api/users
```
Returns a list of all registered users (for the user table in login page).

#### Get Current User
```http
GET /api/users/me
```
Returns the currently authenticated user's information.

#### Login as Another User
```http
POST /api/users/login-as
Content-Type: application/json

{
  "userId": "user-id-here"
}
```
Allows logging in as another user by clicking their row in the user table.

## Response Format

### Success Response
```json
{
  "success": true,
  "message": "Operation successful",
  "token": "jwt-token-here",
  "user": {
    "id": "123",
    "email": "user@example.com",
    "name": "User Name",
    "provider": "local",
    "createdAt": "2025-12-02T..."
  }
}
```

### Error Response
```json
{
  "success": false,
  "message": "Error description",
  "error": "Detailed error message"
}
```

## Frontend Integration Example

### Login Flow
```javascript
// 1. Login with email/password
const response = await fetch('http://localhost:5000/auth/login', {
  method: 'POST',
  headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify({ email, password })
});
const data = await response.json();
localStorage.setItem('token', data.token);

// 2. Get all users for the user table
const usersResponse = await fetch('http://localhost:5000/api/users', {
  headers: { 'Authorization': `Bearer ${token}` }
});
const users = await usersResponse.json();

// 3. Login as another user when clicking their row
const loginAsResponse = await fetch('http://localhost:5000/api/users/login-as', {
  method: 'POST',
  headers: {
    'Content-Type': 'application/json',
    'Authorization': `Bearer ${token}`
  },
  body: JSON.stringify({ userId: selectedUserId })
});
const newSession = await loginAsResponse.json();
localStorage.setItem('token', newSession.token);
```

### Microsoft OAuth Flow
```javascript
// 1. Redirect to Microsoft login
window.location.href = 'http://localhost:5000/auth/microsoft';

// 2. Handle callback in your frontend (e.g., /auth/callback route)
const urlParams = new URLSearchParams(window.location.search);
const token = urlParams.get('token');
const user = JSON.parse(decodeURIComponent(urlParams.get('user')));
localStorage.setItem('token', token);
```

## Security Notes

⚠️ **Important for Production**:
- Replace `JWT_SECRET` and `SESSION_SECRET` with strong random values
- Use a real database instead of in-memory storage
- Enable HTTPS
- Set `NODE_ENV=production`
- Configure proper CORS settings
- Implement rate limiting
- Add password strength requirements
- Add email verification
- Implement refresh tokens
- Add proper logging and monitoring

## Development Notes

- **In-Memory Storage**: Currently uses in-memory array for user storage. Replace with MongoDB, PostgreSQL, or your preferred database in production.
- **Password Security**: Uses bcryptjs for password hashing with salt rounds of 10.
- **Token Expiry**: JWT tokens expire after 7 days by default (configurable via `JWT_EXPIRE`).

## Next Steps

To enhance this backend:
1. Integrate a database (MongoDB, PostgreSQL, etc.)
2. Add refresh token functionality
3. Implement email verification
4. Add password reset functionality
5. Add role-based access control (RBAC)
6. Implement rate limiting
7. Add comprehensive logging
8. Write unit and integration tests
9. Add API documentation (Swagger/OpenAPI)
10. Implement account deletion and profile updates

## License

ISC
