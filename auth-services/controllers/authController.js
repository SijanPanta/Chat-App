import * as authService from "../services/authService.js";
import { publishEvent } from "../utils/rabbitmq.js";

export const register = async (req, res) => {
  try {
    const { username, email, password } = req.body;

    const existing = await authService.findUserByEmail(email);
    if (existing) {
      return res.status(409).json({ error: "User is already registered" });
    }

    const newUser = await authService.createUser(username, email, password);
    const token = authService.generateToken(newUser.userId, newUser.username);

    const userData = {
      userId: newUser.userId,
      username: newUser.username,
      email: newUser.email,
      role: newUser.role,
      profilePicture: null,
    };

    await authService.cacheUser(userData);

    // 📩 Publish the event to RabbitMQ
    await publishEvent("user.registered", userData);

    res.status(201).json({
      message: "User registered successfully",
      token,
      user: userData,
    });
  } catch (error) {
    if (error.name === "SequelizeUniqueConstraintError") {
      return res.status(409).json({ error: "User is already registered" });
    }
    res.status(500).json({ error: error.message });
  }
};

export const login = async (req, res) => {
  try {
    const { email, password } = req.body;
    
    const user = await authService.findUserByEmail(email);
    if (!user) {
      return res.status(401).json({ error: "Invalid email credentials" });
    }

    const isValid = await authService.comparePassword(
      password,
      user.password_hash,
    );
    if (!isValid) {
      return res.status(401).json({ error: "Invalid credentials" });
    }
    await publishEvent("user.login", { userId: user.userId, email: user.email });

    const token = authService.generateToken(user.userId, user.username);

    const userData = {
      userId: user.userId,
      username: user.username,
      email: user.email,
      role: user.role,
      profilePicture: user.profilePicture || null,
    };

    await authService.cacheUser(userData);

    res.status(200).json({
      message: "Login successful",
      token,
      user: {
        userId: user.userId,
        username: user.username,
        email: user.email,
        role: user.role,
      },
    });
  } catch (error) {
    res.status(500).json({ error: error.message });
  }
};

export const logout = async (req, res) => {
  try {
    const token = req.headers.authorization?.split(" ")[1];
    if (token) {
      await authService.invalidateSession(token);
    }
    res.status(200).json({ message: "Logout successful" });
  } catch (error) {
    res.status(500).json({ error: error.message });
  }
};

// Middleware — verifies token and attaches user to req, then calls next()
// Used by routes that need auth before doing something else (e.g. /me)
export const verifyMiddleware = async (req, res, next) => {
  try {
    const token = req.headers.authorization?.split(" ")[1];
    if (!token) {
      return res.status(401).json({ error: "Token required" });
    }

    const user = await authService.verifyAndGetUser(token);
    if (!user) {
      return res.status(401).json({ error: "Invalid or expired token" });
    }

    req.user = user; // attach user for next handler
    next();
  } catch (error) {
    if (error.name === "JsonWebTokenError") {
      return res.status(401).json({ error: "Invalid token" });
    }
    if (error.name === "TokenExpiredError") {
      return res.status(401).json({ error: "Token expired" });
    }
    res.status(500).json({ error: error.message });
  }
};

// Route handler — returns the currently authenticated user
// Must be used after verifyMiddleware so req.user is already set
export const getCurrentUser = async (req, res) => {
  try {
    res.status(200).json({
      userId: req.user.userId,
      username: req.user.username,
      email: req.user.email,
      profilePicture: req.user.profilePicture ,
      role: req.user.role,
    });
  } catch (error) {
    res.status(500).json({ error: error.message });
  }
};
