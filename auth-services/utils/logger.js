import pino from 'pino';
import dotenv from 'dotenv';

dotenv.config();

export const logger = pino({
  level: process.env.LOG_LEVEL || 'info',
  transport: {
    targets: [
      {
        target: 'pino-pretty',
        options: {
          colorize: true,
          translateTime: 'HH:MM:ss',
          ignore: 'pid,hostname',
          singleLine: true,
        },
        level: 'info'
      },
      {
        target: 'pino/file',
        options: {
          destination: './logs/error.log',
          mkdir: true,
        },
        level: 'error'
      },
    ]
  }
});
