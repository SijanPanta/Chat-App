import "dotenv/config";
import http from "http";
import app from "./app.js";
import { connectRabbitMQ } from "./utils/rabbitmq.js";
import db from "./models/index.js";
import { connectRedis } from "./config/redis.js";
import { startGrpcServer } from "./grpcServer.js";
import { logger } from "./utils/logger.js";

const PORT = process.env.AUTH_SERVICE_PORT || 4000;
const server = http.createServer(app);

const shutdown = () => {
  logger.info("Stopping auth-service...");
  server.close(() => {
    logger.info("Auth-service stopped.");
    process.exit(0);
  });

  setTimeout(() => {
    logger.error("Could not close connections in time, forcefully shutting down");
    process.exit(1);
  }, 5000);
};

process.on("SIGINT", shutdown);
process.on("SIGTERM", shutdown);

server.listen(PORT, async () => {
  logger.info(`Auth Service running on port ${PORT}`);
  try {
    await db.sequelize.authenticate();
    logger.info("Database connected successfully");

    await connectRedis();
    await connectRabbitMQ();
    await startGrpcServer();
  } catch (error) {
    logger.error("Error starting services:", error);
  }
});
