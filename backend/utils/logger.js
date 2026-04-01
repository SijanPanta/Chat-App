import pino from 'pino';

const isProduction = process.env.NODE_ENV === 'production';

export const logger = pino({
  level: process.env.LOG_LEVEL || 'info',
  transport: !isProduction
    ? {
        targets: [
          {
            target: 'pino-pretty',
            options: {
              colorize: true,
              translateTime: 'HH:MM:ss',
              ignore: 'pid,hostname,req,res,responseTime',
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
    : {
        target: 'pino/file',
        options: {
           destination: './logs/production.log',
           mkdir: true
        }
      }
});
