import "dotenv/config";
import http from "http";
import app from "./app.js";
import sequelize from "./config/db.js";
import { logger } from "./utils/logger.js";

const PORT = process.env.PORT || 3030;
const server = http.createServer(app);

server.listen(PORT, async () => {
  logger.info(`Server running on port ${PORT}`);

  try {
    await sequelize.authenticate();
    logger.info("Database connected successfully");
  } catch (err) {
    logger.error("Startup connection failed:", err);
    process.exit(1);
  }
});
