import test from "node:test";
import assert from "node:assert/strict";
import { canUseRoom } from "../chat-services/socket/handlers/messageHandler.js";
import { requireSelfOrAdmin } from "../backend/routes/userRoutes.js";

const user = { userId: "user-1", role: "USER" };

test("canUseRoom allows the general room", () => {
  assert.equal(canUseRoom(user, "general"), true);
});

test("canUseRoom allows a DM that contains the user", () => {
  assert.equal(canUseRoom(user, "dm_user-1_user-2"), true);
});

test("canUseRoom denies another user's DM", () => {
  assert.equal(canUseRoom(user, "dm_user-2_user-3"), false);
});

test("canUseRoom denies non-string room ids", () => {
  assert.equal(canUseRoom(user, { evil: true }), false);
});

const runGuard = (id, reqUser) => {
  const req = { params: { id }, user: reqUser };
  const res = {
    code: null,
    body: null,
    status(code) {
      this.code = code;
      return this;
    },
    json(body) {
      this.body = body;
      return this;
    },
  };
  let nextCalled = false;
  requireSelfOrAdmin(req, res, () => {
    nextCalled = true;
  });
  return { res, nextCalled };
};

test("requireSelfOrAdmin allows your own account", () => {
  const { nextCalled } = runGuard("user-1", user);
  assert.equal(nextCalled, true);
});

test("requireSelfOrAdmin denies another account", () => {
  const { res, nextCalled } = runGuard("user-2", user);
  assert.equal(nextCalled, false);
  assert.equal(res.code, 403);
});

test("requireSelfOrAdmin allows an admin", () => {
  const { nextCalled } = runGuard("user-2", {
    userId: "admin-1",
    role: "Admin",
  });
  assert.equal(nextCalled, true);
});
