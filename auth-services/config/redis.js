import { createClient } from "redis";
import { logger } from "../utils/logger.js";

const redisClient = createClient({
  url: process.env.REDIS_URL || "redis://localhost:6379",
});

redisClient.on("error", (err) => logger.error("Redis Error:", err));

export const connectRedis = async () => {
  await redisClient.connect();
  logger.info("Redis connected successfully");
};

export default redisClient;
