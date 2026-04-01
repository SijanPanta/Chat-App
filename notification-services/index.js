import amqp from "amqplib";
import nodemailer from "nodemailer";
import dotenv from "dotenv";
import pino from "pino";

dotenv.config();

const logger = pino({
  level: process.env.LOG_LEVEL || 'info',
  transport: {
    target: 'pino-pretty',
    options: {
      colorize: true,
      translateTime: 'HH:MM:ss',
      ignore: 'pid,hostname',
      singleLine: true,
    }
  }
});

const QUEUE_NAME = "notifications";
const RABBITMQ_URL = process.env.RABBITMQ_URL || "amqp://localhost";

const transporter = nodemailer.createTransport({
  host: process.env.SMTP_HOST || "smtp.gmail.com",
  port: process.env.SMTP_PORT || 587,
  secure: false,
  connectionTimeout: 5000,
  auth: {
    user: process.env.SMTP_USER || "mock_user",
    pass: process.env.SMTP_PASS || "mock_pass",
  },
});

const sendWelcomeEmail = async (userData) => {
  try {
    logger.info({ email: userData.email }, "Processing welcome email");

    // const info = await transporter.sendMail({
    //   from: `"ChatPat Team" <${process.env.SMTP_USER}>`,
    //   to: userData.email,
    //   subject: "Welcome to ChatPat!",
    //   text: `Hi ${userData.username}, welcome to ChatPat! We're thrilled to have you.`,
    //   html: `<h3>Hi ${userData.username}!</h3><p>Welcome to ChatPat! We're thrilled to have you.</p>`,
    // });

    // Simulating delay for async processing
    await new Promise((resolve) => setTimeout(resolve, 1000));
    logger.info({ username: userData.username }, "Welcome email handled successfully");
  } catch (error) {
    logger.error("Failed to send email:", error);
    throw error;
  }
};

const connectAndConsume = async () => {
  try {
    const connection = await amqp.connect(RABBITMQ_URL);
    const channel = await connection.createChannel();

    await channel.assertQueue(QUEUE_NAME, { durable: true });
    channel.prefetch(1);

    logger.info("Connected and listening on queue");

    channel.consume(QUEUE_NAME, async (msg) => {
      if (msg !== null) {
        try {
          const payload = JSON.parse(msg.content.toString());
          logger.info({ event: payload.event }, "Received event");

          switch (payload.event) {
            case "user.registered":
              await sendWelcomeEmail(payload.data);
              break;
            case "user.login":
              logger.info({ email: payload.data.email }, "User logged in");
              break;
            default:
              logger.warn({ event: payload.event }, "Unhandled event type");
          }

          channel.ack(msg);
          logger.debug("Message ACKed");
        } catch (error) {
          logger.error("Error processing message:", error);
          setTimeout(() => channel.nack(msg, false, false), 5000);
        }
      }
    });
  } catch (error) {
    logger.error("Failed to connect to RabbitMQ:", error.message);
    logger.info("Retrying in 5 seconds...");
    setTimeout(connectAndConsume, 5000);
  }
};

connectAndConsume();
