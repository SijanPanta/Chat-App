import test from "node:test";
import assert from "node:assert/strict";

const makeRes = () => ({
  statusCode: null,
  body: null,
  status(code) {
    this.statusCode = code;
    return this;
  },
  json(payload) {
    this.body = payload;
    return this;
  },
});

let getUserById = async () => null;

test("authorize middleware", async (t) => {
  t.mock.module("../backend/services/userService.js", {
    namedExports: {
      getUserById: (...args) => getUserById(...args),
    },
  });
  t.mock.module("../backend/utils/logger.js", {
    namedExports: {
      logger: { warn() {}, error() {}, info() {} },
    },
  });

  const { authorize } = await import("../backend/middlewares/authorize.js");

  await t.test("rejects unauthenticated requests", async () => {
    const res = makeRes();
    let nextCalled = false;
    await authorize("admin")({ user: null }, res, () => {
      nextCalled = true;
    });
    assert.equal(nextCalled, false);
    assert.equal(res.statusCode, 401);
  });

  await t.test("returns 404 when the user no longer exists", async () => {
    getUserById = async () => null;
    const res = makeRes();
    let nextCalled = false;
    await authorize("admin")({ user: { userId: "u1" } }, res, () => {
      nextCalled = true;
    });
    assert.equal(nextCalled, false);
    assert.equal(res.statusCode, 404);
  });

  await t.test("denies a user without the required role", async () => {
    getUserById = async () => ({ userId: "u1", role: "user" });
    const res = makeRes();
    let nextCalled = false;
    await authorize("admin")({ user: { userId: "u1" } }, res, () => {
      nextCalled = true;
    });
    assert.equal(nextCalled, false);
    assert.equal(res.statusCode, 403);
  });

  await t.test("allows a matching role case-insensitively", async () => {
    getUserById = async () => ({ userId: "u1", role: "ADMIN" });
    const res = makeRes();
    let nextCalled = false;
    await authorize("admin")({ user: { userId: "u1" } }, res, () => {
      nextCalled = true;
    });
    assert.equal(nextCalled, true);
    assert.equal(res.statusCode, null);
  });

  await t.test("allows any role from an array", async () => {
    getUserById = async () => ({ userId: "u1", role: "moderator" });
    const res = makeRes();
    let nextCalled = false;
    await authorize(["admin", "moderator"])({ user: { userId: "u1" } }, res, () => {
      nextCalled = true;
    });
    assert.equal(nextCalled, true);
  });

  await t.test("returns 500 when the lookup throws", async () => {
    getUserById = async () => {
      throw new Error("db down");
    };
    const res = makeRes();
    let nextCalled = false;
    await authorize("admin")({ user: { userId: "u1" } }, res, () => {
      nextCalled = true;
    });
    assert.equal(nextCalled, false);
    assert.equal(res.statusCode, 500);
  });
});
