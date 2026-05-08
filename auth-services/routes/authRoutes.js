import express from "express";
import * as authController from "../controllers/authController.js";
import validate from "../middlewares/validate.js";
import rateLimit from "../middlewares/rateLimit.js";
import { registerSchema, loginSchema } from "../schemas/schema.js";

const router = express.Router();
const authLimiter = rateLimit({ max: 10, windowSeconds: 60 });
router.get("/health", (req, res) => {
  res.json({ status: "OK" });
});
router.post(
  "/register",
  authLimiter,
  validate(registerSchema),
  authController.register,
);
router.post(
  "/login",
  authLimiter,
  validate(loginSchema),
  authController.login,
);
router.post("/logout", authController.logout);

// /me — verify token first, then return current user
router.get(
  "/me",
  authController.verifyMiddleware,
  authController.getCurrentUser,
);

export default router;
