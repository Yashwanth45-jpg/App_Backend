const express = require('express');
const router = express.Router();
const { authenticate } = require('../middleware/auth');
const { getAllUsers, findUserById } = require('../models/user');

// @route   GET /api/users
// @desc    Get all users (for login page user table)
// @access  Protected
router.get('/', authenticate, (req, res) => {
  try {
    const users = getAllUsers();
    
    res.json({
      success: true,
      count: users.length,
      users
    });
  } catch (error) {
    console.error('Get users error:', error);
    res.status(500).json({
      success: false,
      message: 'Error fetching users',
      error: error.message
    });
  }
});

// @route   GET /api/users/me
// @desc    Get current logged in user
// @access  Protected
router.get('/me', authenticate, (req, res) => {
  try {
    res.json({
      success: true,
      user: req.user
    });
  } catch (error) {
    console.error('Get current user error:', error);
    res.status(500).json({
      success: false,
      message: 'Error fetching current user',
      error: error.message
    });
  }
});

// @route   POST /api/users/login-as
// @desc    Login as a specific user from the user table
// @access  Protected (requires existing authentication)
router.post('/login-as', authenticate, (req, res) => {
  try {
    const { userId } = req.body;

    if (!userId) {
      return res.status(400).json({
        success: false,
        message: 'User ID is required'
      });
    }

    // Find the target user
    const targetUser = findUserById(userId);
    
    if (!targetUser) {
      return res.status(404).json({
        success: false,
        message: 'User not found'
      });
    }

    // Generate new token for the target user
    const jwt = require('jsonwebtoken');
    const token = jwt.sign(
      { id: targetUser.id },
      process.env.JWT_SECRET,
      { expiresIn: process.env.JWT_EXPIRE || '7d' }
    );

    // Remove password from response
    const { password, ...userWithoutPassword } = targetUser;

    res.json({
      success: true,
      message: `Logged in as ${targetUser.name}`,
      token,
      user: userWithoutPassword
    });
  } catch (error) {
    console.error('Login as user error:', error);
    res.status(500).json({
      success: false,
      message: 'Error logging in as user',
      error: error.message
    });
  }
});

module.exports = router;
