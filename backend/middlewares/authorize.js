import * as userService from "../services/userService.js";
import { logger } from "../utils/logger.js";

/**
 * Middleware to check if user has required role(s)
 * @param {string|array} roles - Single role or array of roles (e.g., 'ADMIN' or ['ADMIN', 'USER'])
 */
export const authorize = (roles) => {
  return async (req, res, next) => {
    try {
      if (!req.user || !req.user.userId) {
        return res.status(401).json({ error: "Authentication required" });
      }

      const allowedRoles = Array.isArray(roles) ? roles : [roles];

      const user = await userService.getUserById(req.user.userId);

      if (!user) {
        return res.status(404).json({ error: "User not found" });
      }

      const normalizedRoles = allowedRoles.map((role) => role.toLowerCase());
      if (!normalizedRoles.includes(user.role.toLowerCase())) {
        logger.warn("Access denied. Insufficient permissions.");
        return res.status(403).json({
          error: "Access denied. Insufficient permissions.",
        });
      }

      next();
    } catch (error) {
      logger.error("Authorization error:", error);
      return res.status(500).json({ error: "Authorization failed" });
    }
  };
};
