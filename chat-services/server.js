import "dotenv/config";
import dotenv from "dotenv";
import path from "node:path";
import http from "http";
import app from "./app.js";
import { initializeSocket } from "./socket/index.js";
import { connectRedis } from "./config/redis.js";
import { logger } from "./utils/logger.js";

dotenv.config({ path: path.resolve(import.meta.dirname, "../.env") });

const PORT = process.env.CHAT_SERVICE_PORT || 4001;

const server = http.createServer(app);

await connectRedis();
initializeSocket(server);

server.listen(PORT, () => {
  logger.info(`Chat microservice running on port ${PORT}`);
});

const shutdown = (signal) => {
  logger.info(`${signal} received. Shutting down gracefully...`);
  server.close(() => {
    logger.info("HTTP server closed. Port released.");
    process.exit(0);
  });

  setTimeout(() => {
    logger.error("Forced shutdown after timeout.");
    process.exit(1);
  }, 5000);
};

process.on("SIGTERM", () => shutdown("SIGTERM"));
process.on("SIGINT", () => shutdown("SIGINT"));
