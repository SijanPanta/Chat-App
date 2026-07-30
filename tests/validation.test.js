import test from "node:test";
import assert from "node:assert/strict";
import validate from "../backend/middlewares/validate.js";
import {
  registerSchema,
  loginSchema,
  passwordResetSchema,
} from "../backend/schemas/schema.js";

const run = (schema, body) => {
  const req = { body };
  const res = {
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
  };
  let nextCalled = false;
  validate(schema)(req, res, () => {
    nextCalled = true;
  });
  return { res, nextCalled };
};

test("register accepts a valid payload", () => {
  const { res, nextCalled } = run(registerSchema, {
    username: "alice",
    email: "alice@example.com",
    password: "Passw0rd!",
  });
  assert.equal(nextCalled, true);
  assert.equal(res.statusCode, null);
});

test("register rejects a short username", () => {
  const { res, nextCalled } = run(registerSchema, {
    username: "al",
    email: "alice@example.com",
    password: "Passw0rd!",
  });
  assert.equal(nextCalled, false);
  assert.equal(res.statusCode, 400);
  assert.equal(res.body.error, "Username must be at least 3 characters");
  assert.equal(res.body.errors[0].field, "username");
});

test("register rejects an invalid email", () => {
  const { res } = run(registerSchema, {
    username: "alice",
    email: "not-an-email",
    password: "Passw0rd!",
  });
  assert.equal(res.statusCode, 400);
  assert.equal(res.body.error, "Invalid email address");
});

test("register requires an uppercase letter in the password", () => {
  const { res } = run(registerSchema, {
    username: "alice",
    email: "alice@example.com",
    password: "passw0rd!",
  });
  assert.equal(res.statusCode, 400);
  assert.equal(
    res.body.error,
    "Password must contain at least one uppercase letter",
  );
});

test("register requires a special character in the password", () => {
  const { res } = run(registerSchema, {
    username: "alice",
    email: "alice@example.com",
    password: "Passw0rd",
  });
  assert.equal(res.statusCode, 400);
  assert.equal(
    res.body.error,
    "Password must contain at least one special character",
  );
});

test("register schema lowercases the email", () => {
  const parsed = registerSchema.parse({
    username: "alice",
    email: "Alice@Example.COM",
    password: "Passw0rd!",
  });
  assert.equal(parsed.email, "alice@example.com");
});

test("login rejects a short password", () => {
  const { res } = run(loginSchema, {
    email: "alice@example.com",
    password: "short",
  });
  assert.equal(res.statusCode, 400);
  assert.equal(res.body.error, "Password must be at least 8 characters");
});

test("login accepts valid credentials shape", () => {
  const { nextCalled } = run(loginSchema, {
    email: "alice@example.com",
    password: "Passw0rd!",
  });
  assert.equal(nextCalled, true);
});

test("password reset rejects reusing the old password", () => {
  const { res } = run(passwordResetSchema, {
    oldPassword: "Passw0rd!",
    newPassword: "Passw0rd!",
  });
  assert.equal(res.statusCode, 400);
  assert.equal(
    res.body.error,
    "New password must be different from old password",
  );
});

test("password reset accepts a different strong password", () => {
  const { nextCalled } = run(passwordResetSchema, {
    oldPassword: "Passw0rd!",
    newPassword: "N3wPassw0rd!",
  });
  assert.equal(nextCalled, true);
});

test("validate returns the message of a non-Zod error", () => {
  const brokenSchema = {
    parse() {
      throw new Error("boom");
    },
  };
  const { res } = run(brokenSchema, {});
  assert.equal(res.statusCode, 400);
  assert.equal(res.body.error, "boom");
});
