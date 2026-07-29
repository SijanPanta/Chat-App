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

let verifyToken = async () => ({ valid: true, user: { userId: "u1" } });

test("authenticate middleware", async (t) => {
  t.mock.module("../backend/lib/grpcClient.js", {
    namedExports: {
      verifyToken: (...args) => verifyToken(...args),
      clearUserCache: async () => ({}),
      invalidateToken: async () => ({}),
    },
  });
  t.mock.module("../backend/utils/logger.js", {
    namedExports: {
      logger: { warn() {}, error() {}, info() {} },
    },
  });

  const { authenticate } = await import(
    "../backend/middlewares/authenticate.js"
  );

  await t.test("rejects a request without a token", async () => {
    const res = makeRes();
    let nextCalled = false;
    await authenticate({ headers: {} }, res, () => {
      nextCalled = true;
    });
    assert.equal(nextCalled, false);
    assert.equal(res.statusCode, 401);
    assert.equal(res.body.error, "Authentication required");
  });

  await t.test("attaches the user and token for a valid token", async () => {
    verifyToken = async (token) => ({
      valid: true,
      user: { userId: "u1", role: "user" },
    });
    const req = { headers: { authorization: "Bearer good-token" } };
    const res = makeRes();
    let nextCalled = false;
    await authenticate(req, res, () => {
      nextCalled = true;
    });
    assert.equal(nextCalled, true);
    assert.deepEqual(req.user, { userId: "u1", role: "user" });
    assert.equal(req.token, "good-token");
  });

  await t.test("rejects an invalid token", async () => {
    verifyToken = async () => ({ valid: false });
    const req = { headers: { authorization: "Bearer bad-token" } };
    const res = makeRes();
    let nextCalled = false;
    await authenticate(req, res, () => {
      nextCalled = true;
    });
    assert.equal(nextCalled, false);
    assert.equal(res.statusCode, 401);
  });

  await t.test("returns 503 when the auth service is unreachable", async () => {
    verifyToken = async () => {
      throw new Error("grpc unavailable");
    };
    const req = { headers: { authorization: "Bearer token" } };
    const res = makeRes();
    let nextCalled = false;
    await authenticate(req, res, () => {
      nextCalled = true;
    });
    assert.equal(nextCalled, false);
    assert.equal(res.statusCode, 503);
  });
});
