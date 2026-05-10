import bcrypt from "bcrypt";
import * as userService from "../services/userService.js";
import { clearUserCache as clearCacheGrpc, invalidateToken } from "../lib/grpcClient.js";
import { logger } from "../utils/logger.js";

const clearUserCache = async (userId) => {
  try {
    await clearCacheGrpc(userId);
  } catch (err) {
    logger.error("Failed to clear user cache:", err.message);
  }
};

export const getAllUsers = async (req, res) => {
  try {
    const users = await userService.getAllUsers();
    res.status(200).json(users);
  } catch (error) {
    res.status(500).json({ error: error.message });
  }
};

export const uploadProfilePicture = async (req, res) => {
  try {
    const { id } = req.params;
    if (!req.file) {
      return res.status(400).json({ error: "No file uploaded" });
    }

    // Grab the S3 URL directly from multer-s3!
    const profilePictureUrl = req.file.location;

    const updatedUser = await userService.updateUserById(id, {
      profilePicture: profilePictureUrl,
    });

    await clearUserCache(id);

    return res.status(200).json({
      message: "Profile picture uploaded successfully",
      user: updatedUser,
      url: profilePictureUrl,
      profilePicture: profilePictureUrl,
    });
  } catch (error) {
    return res.status(500).json({ error: error.message });
  }
};


export const deleteProfilePicture = async (req, res) => {
  try {
    const { id } = req.params;

    await userService.updateUserById(id, { profilePicture: null });
    await clearUserCache(id);

    res.status(200).json({ message: "Profile picture deleted" });
  } catch (error) {
    res.status(500).json({ error: error.message });
  }
};

export const passwordReset = async (req, res) => {
  try {
    const { oldPassword, newPassword } = req.body;

    const user = await userService.getUserById(req.user.userId, true);
    if (!user) {
      return res.status(404).json({ error: "User not found" });
    }

    const isValidPassword = await bcrypt.compare(
      oldPassword,
      user.password_hash,
    );
    if (!isValidPassword) {
      return res.status(400).json({ error: "Current password is incorrect" });
    }

    const hashedPassword = await bcrypt.hash(newPassword, 10);

    await userService.updateUserById(user.userId, {
      password_hash: hashedPassword,
    });

    await clearUserCache(user.userId);

    try {
      await invalidateToken(req.token);
    } catch (err) {
      logger.error("Failed to invalidate token:", err.message);
    }

    const { password_hash, ...userWithoutPassword } = user.toJSON();

    return res.status(200).json({
      message: "Password changed successfully",
      user: userWithoutPassword,
    });
  } catch (error) {
    logger.error("Password reset error:", error);
    return res.status(500).json({
      error: "Failed to change password. Please try again.",
    });
  }
};

export const getUserById = async (req, res) => {
  try {
    const { id } = req.params;
    const user = await userService.getUserById(id);
    if (!user) {
      return res.status(404).json({ error: "User not found" });
    }
    return res.status(200).json(user);
  } catch (error) {
    return res.status(500).json({ error: error.message });
  }
};

export const updateUser = async (req, res) => {
  try {
    const { id } = req.params;
    const { username, email, profilePicture } = req.body;
    const updateData = { username, email, profilePicture };
    Object.keys(updateData).forEach(
      (key) => updateData[key] === undefined && delete updateData[key],
    );

    const updatedUser = await userService.updateUserById(id, updateData);
    await clearUserCache(id);

    const { password_hash, ...safeUser } = updatedUser.toJSON();

    res.status(200).json({
      message: "User updated successfully",
      user: safeUser,
    });
  } catch (error) {
    if (error.message === "User not found") {
      return res.status(404).json({ error: error.message });
    }
    res.status(500).json({ error: error.message });
  }
};

export const deleteUser = async (req, res) => {
  try {
    const { id } = req.params;
    const user = await userService.getUserById(id);
    if (!user) {
      return res.status(404).json({ error: "User not found" });
    }

    await userService.deleteUserById(id);
    await clearUserCache(id);

    res.status(200).json({ message: "User deleted successfully", user });
  } catch (error) {
    if (error.message === "User not found") {
      return res.status(404).json({ error: error.message });
    }
    res.status(500).json({ error: error.message });
  }
};

export const searchUsers = async (req, res) => {
  try {
    const qry = req.query.q;
    const users = await userService.searchUser(qry)
    res.status(200).json(users)
  } catch (error) {
    return res.status(400).json({ error: error.message });
  }
};
