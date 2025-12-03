const express = require('express');
const router = express.Router();
const bcrypt = require('bcryptjs');
const jwt = require('jsonwebtoken');
const passport = require('passport');
const { createUser, findUserByEmail } = require('../models/user');

// Generate JWT token
const generateToken = (userId) => {
  return jwt.sign(
    { id: userId },
    process.env.JWT_SECRET,
    { expiresIn: process.env.JWT_EXPIRE || '7d' }
  );
};

// @route   POST /auth/signup
// @desc    Register a new user
// @access  Public
router.post('/signup', async (req, res) => {
  try {
    const { email, password, name } = req.body;

    // Validate input
    if (!email || !password || !name) {
      return res.status(400).json({
        success: false,
        message: 'Please provide email, password, and name'
      });
    }

    // Check if user already exists
    const existingUser = findUserByEmail(email);
    if (existingUser) {
      return res.status(400).json({
        success: false,
        message: 'User already exists with this email'
      });
    }

    // Hash password
    const salt = await bcrypt.genSalt(10);
    const hashedPassword = await bcrypt.hash(password, salt);

    // Create user
    const user = createUser({
      email,
      password: hashedPassword,
      name,
      provider: 'local'
    });

    // Generate token
    const token = generateToken(user.id);

    // Remove password from response
    const { password: _, ...userWithoutPassword } = user;

    res.status(201).json({
      success: true,
      message: 'User registered successfully',
      token,
      user: userWithoutPassword
    });
  } catch (error) {
    console.error('Signup error:', error);
    res.status(500).json({
      success: false,
      message: 'Error during signup',
      error: error.message
    });
  }
});

// @route   POST /auth/login
// @desc    Login user
// @access  Public
router.post('/login', async (req, res) => {
  try {
    const { email, password } = req.body;

    // Validate input
    if (!email || !password) {
      return res.status(400).json({
        success: false,
        message: 'Please provide email and password'
      });
    }

    // Find user
    const user = findUserByEmail(email);
    if (!user) {
      return res.status(401).json({
        success: false,
        message: 'Invalid credentials'
      });
    }

    // Check if user signed up with Microsoft
    if (user.provider === 'microsoft') {
      return res.status(400).json({
        success: false,
        message: 'This account was created with Microsoft. Please use Microsoft login.'
      });
    }

    // Verify password
    const isValidPassword = await bcrypt.compare(password, user.password);
    if (!isValidPassword) {
      return res.status(401).json({
        success: false,
        message: 'Invalid credentials'
      });
    }

    // Generate token
    const token = generateToken(user.id);

    // Remove password from response
    const { password: _, ...userWithoutPassword } = user;

    res.json({
      success: true,
      message: 'Login successful',
      token,
      user: userWithoutPassword
    });
  } catch (error) {
    console.error('Login error:', error);
    res.status(500).json({
      success: false,
      message: 'Error during login',
      error: error.message
    });
  }
});

// @route   GET /auth/microsoft
// @desc    Authenticate with Microsoft
// @access  Public
router.get('/microsoft',
  passport.authenticate('microsoft', {
    prompt: 'select_account'
  })
);

// @route   GET /auth/microsoft/callback
// @desc    Microsoft OAuth callback
// @access  Public
router.get('/microsoft/callback',
  passport.authenticate('microsoft', { 
    failureRedirect: '/auth/microsoft/error',
    session: false 
  }),
  (req, res) => {
    // Generate JWT token
    const token = generateToken(req.user.id);
    
    // For Android/Mobile app - return JSON
    res.json({
      success: true,
      message: 'Microsoft authentication successful',
      token,
      user: req.user
    });
  }
);

// @route   POST /auth/microsoft/mobile
// @desc    Microsoft authentication for mobile (verify Microsoft token)
// @access  Public
router.post('/microsoft/mobile', async (req, res) => {
  try {
    const { microsoftToken, email, name, microsoftId } = req.body;

    if (!email || !microsoftId) {
      return res.status(400).json({
        success: false,
        message: 'Microsoft email and ID are required'
      });
    }

    // Check if user exists
    let user = findUserByEmail(email);
    
    if (!user) {
      // Create new user
      user = createUser({
        email,
        name: name || email.split('@')[0],
        microsoftId,
        provider: 'microsoft'
      });
    } else if (user.provider !== 'microsoft') {
      return res.status(400).json({
        success: false,
        message: 'This email is already registered with a different provider'
      });
    }

    // Generate JWT token
    const token = generateToken(user.id);

    // Remove password from response
    const { password: _, ...userWithoutPassword } = user;

    res.json({
      success: true,
      message: 'Microsoft authentication successful',
      token,
      user: userWithoutPassword
    });
  } catch (error) {
    console.error('Microsoft mobile auth error:', error);
    res.status(500).json({
      success: false,
      message: 'Error during Microsoft authentication',
      error: error.message
    });
  }
});

// @route   GET /auth/microsoft/error
// @desc    Microsoft OAuth error handler
// @access  Public
router.get('/microsoft/error', (req, res) => {
  res.status(401).json({
    success: false,
    message: 'Microsoft authentication failed'
  });
});

module.exports = router;
