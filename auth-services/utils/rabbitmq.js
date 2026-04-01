import amqp from "amqplib";
import { logger } from "./logger.js";

let channel = null;
let connection = null;

const QUEUE_NAME = "notifications";

export const connectRabbitMQ = async () => {
  try {
    const rabbitMqUrl = process.env.RABBITMQ_URL || "amqp://localhost";
    connection = await amqp.connect(rabbitMqUrl);
    channel = await connection.createChannel();

    await channel.assertQueue(QUEUE_NAME, { durable: true });

    logger.info("Connected to RabbitMQ");
  } catch (error) {
    logger.error("Failed to connect to RabbitMQ:", error);
  }
};

export const publishEvent = async (eventType, payload) => {
  if (!channel) {
    logger.error("RabbitMQ channel not initialized");
    return;
  }

  const message = {
    event: eventType,
    data: payload,
    timestamp: new Date().toISOString(),
  };

  try {
    const buffer = Buffer.from(JSON.stringify(message));

    channel.sendToQueue(QUEUE_NAME, buffer, {
      persistent: true,
    });

    logger.info({ event: eventType }, "Published event to queue");
  } catch (error) {
    logger.error({ event: eventType, error: error.message }, "Failed to publish event");
  }
};
