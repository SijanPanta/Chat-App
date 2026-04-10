import express from "express";
import cors from "cors";
import routes from "./routes/index.js";
import path from "path";
import { fileURLToPath } from "url";
import swaggerUi from "swagger-ui-express";
import { swaggerSpec } from "./config/swagger.js";
import pinoHttp from "pino-http";
import { logger } from "./utils/logger.js";

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

const app = express();

// CORS configuration - Allow requests from Next.js frontend
const corsOptions = {
  origin: process.env.FRONTEND_URL || "http://localhost:3000",
  credentials: true,
  methods: ["GET", "POST", "PUT", "DELETE", "OPTIONS"],
  allowedHeaders: ["Content-Type", "Authorization"],
};

app.use(cors(corsOptions));
app.use(
  pinoHttp({
    logger,
    autoLogging: {
      ignore: (req) =>
        req.originalUrl.startsWith("/uploads") || req.originalUrl === "/health",
    },
    customSuccessMessage: function (req, res, responseTime) {
      return `${req.method} ${req.originalUrl} ${res.statusCode} ${responseTime}ms`;
    },
    customErrorMessage: function (req, res, err) {
      return `${req.method} ${req.originalUrl} ${res.statusCode}`;
    },
    serializers: {
      req: () => undefined,
      res: () => undefined,
    },
  }),
);
app.use(express.json());

// Serve uploaded files

app.get("/health", (req, res) => {
  res.json({ status: "OK" });
});

// Swagger UI — available at http://localhost:3030/api-docs
app.use("/api-docs", swaggerUi.serve, swaggerUi.setup(swaggerSpec));

app.use("/api", routes);

app.use((req, res, next) => {
  // Different message for API vs non-API routes
  if (req.originalUrl.startsWith("/api")) {
    res.status(404).json({
      error: "API route not found",
      path: req.originalUrl,
      method: req.method,
      timestamp: new Date().toISOString(),
    });
  } else {
    res.status(404).send("Page not found");
  }
});

// Centralized error handler
app.use((err, req, res, next) => {
  req.log?.error(
    {
      err,
      method: req.method,
      url: req.originalUrl,
      statusCode: err.statusCode || err.status || 500,
    },
    err.message || "Unhandled error",
  );

  const statusCode = err.statusCode || err.status || 500;
  const isApiRoute = req.originalUrl.startsWith("/api");

  if (!isApiRoute) {
    return res.status(statusCode).send("Internal Server Error");
  }

  res.status(statusCode).json({
    error: err.message || "Internal Server Error",
    path: req.originalUrl,
    method: req.method,
    timestamp: new Date().toISOString(),
  });
});

export default app;
