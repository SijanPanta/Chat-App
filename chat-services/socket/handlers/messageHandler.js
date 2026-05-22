import { logger } from "../../utils/logger.js";

export const canUseRoom = (user, roomId) =>
  roomId === "general" ||
  (typeof roomId === "string" &&
    roomId.startsWith("dm_") &&
    roomId.split("_").includes(user.userId));

export default function registerMessageHandlers(io, socket) {
  socket.on('send_message', async (data, callback) => {
    try {
      const { roomId, message } = data;

      if (!socket.rooms.has(roomId)) {
        if (typeof callback === 'function') {
          callback({ status: 'error', error: 'You are not in this room' });
        }
        return;
      }

      logger.debug({ roomId, user: socket.user.username }, "Message received");

      socket.to(roomId).emit('receive_message', {
        senderId: socket.user.username,
        message
      });

      if (typeof callback === 'function') {
        callback({ status: 'success' });
      }
    } catch (error) {
      logger.error("Error handling send_message:", error);
      if (typeof callback === 'function') {
        callback({ status: 'error', error: error.message });
      }
    }
  });

  socket.on('join_room', (roomId) => {
    if (!canUseRoom(socket.user, roomId)) {
      logger.warn({ user: socket.user.username, roomId }, "Room join denied");
      return;
    }
    socket.join(roomId);
    logger.info({ user: socket.user.username, roomId }, "User joined room");
  });

  socket.on('typing', ({ roomId, isTyping }) => {
    if (!socket.rooms.has(roomId)) return;

    socket.to(roomId).emit('user_typing', {
      userId: socket.id,
      isTyping
    });
  });
}
