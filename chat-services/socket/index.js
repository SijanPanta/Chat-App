import "dotenv/config";
import { Server } from "socket.io";
import jwt from "jsonwebtoken";
import redisClient from "../config/redis.js";
import registerMessageHandlers from "./handlers/messageHandler.js";
import { logger } from "../utils/logger.js";

let io;

const verifyTokenViaRedis = async (token) => {
  const isBlacklisted = await redisClient.get(`blacklist:${token}`);
  if (isBlacklisted) return null;

  const decoded = jwt.verify(token, process.env.JWT_SECRET);
  const cached = await redisClient.get(`user:${decoded.userId}`);
  if (!cached) {
    // Cache expires after 1h; the verified JWT is still enough to identify the user.
    return { userId: decoded.userId, username: decoded.username || "unknown" };
  }

  return JSON.parse(cached);
};

export const initializeSocket = (server) => {
  io = new Server(server, {
    cors: {
      origin: "*",
      methods: ["GET", "POST"],
    },
  });

  io.use(async (socket, next) => {
    const token = socket.handshake.auth.token;

    if (!token) {
      return next(new Error("Authentication error: Token missing"));
    }

    try {
      const user = await verifyTokenViaRedis(token);

      if (!user) {
        return next(
          new Error("Authentication error: Invalid or expired token"),
        );
      }

      socket.user = user;
      return next();
    } catch (error) {
      if (error.name === "JsonWebTokenError") {
        return next(new Error("Authentication error: Invalid token"));
      }
      if (error.name === "TokenExpiredError") {
        return next(new Error("Authentication error: Token expired"));
      }
      logger.error("Redis auth error:", error);
      return next(new Error("Authentication error: Could not verify token"));
    }
  });

  io.on("connection", (socket) => {
    logger.info({ user: socket.user.username }, "User connected");
    registerMessageHandlers(io, socket);

    socket.on("disconnect", () => {
      logger.info({ user: socket.user.username }, "User disconnected");
    });
  });

  return io;
};

export const getIO = () => {
  if (!io) {
    throw new Error("Socket.io is not initialized!");
  }
  return io;
};
