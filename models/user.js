// In-memory user storage (replace with database in production)
const users = [];

// User model helper functions
const createUser = (userData) => {
  const user = {
    id: Date.now().toString(),
    ...userData,
    createdAt: new Date().toISOString()
  };
  users.push(user);
  return user;
};

const findUserByEmail = (email) => {
  return users.find(user => user.email === email);
};

const findUserByMicrosoftId = (microsoftId) => {
  return users.find(user => user.microsoftId === microsoftId);
};

const findUserById = (id) => {
  return users.find(user => user.id === id);
};

const getAllUsers = () => {
  return users.map(user => {
    const { password, ...userWithoutPassword } = user;
    return userWithoutPassword;
  });
};

module.exports = {
  users,
  createUser,
  findUserByEmail,
  findUserById,
  findUserByMicrosoftId,
  getAllUsers
};
