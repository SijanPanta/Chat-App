import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import api from "./client";

const originalAdapter = api.defaults.adapter;
const okAdapter = async (config) => ({
  data: {},
  status: 200,
  statusText: "OK",
  headers: {},
  config,
});

describe("api client", () => {
  beforeEach(() => {
    api.defaults.adapter = okAdapter;
  });

  afterEach(() => {
    api.defaults.adapter = originalAdapter;
    vi.restoreAllMocks();
  });

  it("adds the bearer token from localStorage", async () => {
    localStorage.setItem("token", "abc123");
    const response = await api.get("/ping");
    expect(response.config.headers.Authorization).toBe("Bearer abc123");
  });

  it("sends no Authorization header without a token", async () => {
    const response = await api.get("/ping");
    expect(response.config.headers.Authorization).toBeUndefined();
  });

  it("uses the API error message from the response", async () => {
    api.defaults.adapter = async () => {
      throw { response: { status: 500, data: { error: "Boom" } } };
    };
    await expect(api.get("/ping")).rejects.toThrow("Boom");
  });

  it("falls back to the axios error message", async () => {
    api.defaults.adapter = async () => {
      throw { response: { status: 500, data: {} }, message: "Network Error" };
    };
    await expect(api.get("/ping")).rejects.toThrow("Network Error");
  });

  it("rejects 401 responses with a login message", async () => {
    api.defaults.adapter = async () => {
      throw { response: { status: 401, data: {} } };
    };
    await expect(api.get("/ping")).rejects.toThrow(
      "Unauthorized: Please log in again.",
    );
  });

  it("warns on 403 responses", async () => {
    const warn = vi.spyOn(console, "warn").mockImplementation(() => {});
    api.defaults.adapter = async () => {
      throw { response: { status: 403, data: { error: "Nope" } } };
    };
    await expect(api.get("/ping")).rejects.toThrow("Nope");
    expect(warn).toHaveBeenCalled();
  });
});
