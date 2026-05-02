import redisClient from "../config/redis.js";

// Fixed-window limiter backed by Redis; fails open if Redis is unavailable.
const rateLimit = ({ windowSeconds = 60, max = 10, prefix = "rl" } = {}) =>
  async (req, res, next) => {
    try {
      const key = `${prefix}:${req.ip}:${req.path}`;
      const count = await redisClient.incr(key);
      if (count === 1) {
        await redisClient.expire(key, windowSeconds);
      }
      if (count > max) {
        return res
          .status(429)
          .json({ error: "Too many requests, try again later" });
      }
      next();
    } catch {
      next();
    }
  };

export default rateLimit;
