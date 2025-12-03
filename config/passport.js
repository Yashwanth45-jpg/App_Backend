const MicrosoftStrategy = require('passport-microsoft').Strategy;
const { users } = require('../models/user');

module.exports = function(passport) {
  // Serialize user for the session
  passport.serializeUser((user, done) => {
    done(null, user.id);
  });

  // Deserialize user from the session
  passport.deserializeUser((id, done) => {
    const user = users.find(u => u.id === id);
    done(null, user);
  });

  // Microsoft Strategy
  if (process.env.MICROSOFT_CLIENT_ID && process.env.MICROSOFT_CLIENT_SECRET) {
    passport.use(new MicrosoftStrategy({
      clientID: process.env.MICROSOFT_CLIENT_ID,
      clientSecret: process.env.MICROSOFT_CLIENT_SECRET,
      callbackURL: process.env.MICROSOFT_CALLBACK_URL || 'http://localhost:5000/auth/microsoft/callback',
      scope: ['user.read']
    },
    function(accessToken, refreshToken, profile, done) {
      // Check if user exists
      let user = users.find(u => u.microsoftId === profile.id);
      
      if (!user) {
        // Create new user
        user = {
          id: Date.now().toString(),
          microsoftId: profile.id,
          email: profile.emails && profile.emails[0] ? profile.emails[0].value : null,
          name: profile.displayName,
          provider: 'microsoft',
          createdAt: new Date().toISOString()
        };
        users.push(user);
      }
      
      return done(null, user);
    }));
  }
};
