import { afterEach, describe, expect, it, vi } from "vitest";
import api from "./client";
import * as auth from "./auth";
import * as posts from "./posts";
import * as comments from "./comments";
import * as users from "./users";

afterEach(() => {
  vi.restoreAllMocks();
});

describe("auth api", () => {
  it("fetchUser reads the current user", async () => {
    vi.spyOn(api, "get").mockResolvedValue({ data: { userId: "u1" } });
    await expect(auth.fetchUser()).resolves.toEqual({ userId: "u1" });
    expect(api.get).toHaveBeenCalledWith("/api/auth/me");
  });

  it("login posts the credentials", async () => {
    const credentials = { email: "a@b.c", password: "Passw0rd!" };
    vi.spyOn(api, "post").mockResolvedValue({ data: { token: "t" } });
    await expect(auth.login(credentials)).resolves.toEqual({ token: "t" });
    expect(api.post).toHaveBeenCalledWith("/api/auth/login", credentials);
  });

  it("register posts the user data", async () => {
    const data = { username: "alice" };
    vi.spyOn(api, "post").mockResolvedValue({ data: { userId: "u1" } });
    await auth.register(data);
    expect(api.post).toHaveBeenCalledWith("/api/auth/register", data);
  });

  it("logout posts to the logout endpoint", async () => {
    vi.spyOn(api, "post").mockResolvedValue({});
    await auth.logout();
    expect(api.post).toHaveBeenCalledWith("/api/auth/logout");
  });
});

describe("posts api", () => {
  it("getAllPosts includes pagination", async () => {
    vi.spyOn(api, "get").mockResolvedValue({ data: { rows: [] } });
    await posts.getAllPosts(2, 10);
    expect(api.get).toHaveBeenCalledWith("/api/posts/?page=2&limit=10");
  });

  it("getUserPosts targets the user endpoint", async () => {
    vi.spyOn(api, "get").mockResolvedValue({ data: { rows: [] } });
    await posts.getUserPosts("u1", 1, 5);
    expect(api.get).toHaveBeenCalledWith("/api/posts/users/u1?page=1&limit=5");
  });

  it("createPost posts form data", async () => {
    const form = new FormData();
    vi.spyOn(api, "post").mockResolvedValue({ data: { postId: 1 } });
    await posts.createPost(form);
    expect(api.post).toHaveBeenCalledWith("/api/posts/", form, {});
  });

  it("deletePost deletes by id", async () => {
    vi.spyOn(api, "delete").mockResolvedValue({ data: {} });
    await posts.deletePost(7);
    expect(api.delete).toHaveBeenCalledWith("/api/posts/7");
  });

  it("toggleLike returns the full response", async () => {
    const response = { data: { liked: true } };
    vi.spyOn(api, "post").mockResolvedValue(response);
    await expect(posts.toggleLike(3)).resolves.toBe(response);
    expect(api.post).toHaveBeenCalledWith("/api/posts/3/like");
  });
});

describe("comments api", () => {
  it("getCommentsbyPost includes page and limit", async () => {
    vi.spyOn(api, "get").mockResolvedValue({ data: {} });
    await comments.getCommentsbyPost(5, 2);
    expect(api.get).toHaveBeenCalledWith(
      "/api/posts/comments/5?page=2&limit=5",
    );
  });

  it("postComment creates a top-level comment", async () => {
    vi.spyOn(api, "post").mockResolvedValue({ data: {} });
    await comments.postComment(5, null, "hello");
    expect(api.post).toHaveBeenCalledWith("/api/posts/comments/5", {
      content: "hello",
    });
  });

  it("postComment creates a reply under a comment", async () => {
    vi.spyOn(api, "post").mockResolvedValue({ data: {} });
    await comments.postComment(5, 9, "reply");
    expect(api.post).toHaveBeenCalledWith("/api/posts/comments/5/9", {
      content: "reply",
    });
  });

  it("deleteCommentById deletes without a query string", async () => {
    vi.spyOn(api, "delete").mockResolvedValue({ data: {} });
    await comments.deleteCommentById(9);
    expect(api.delete).toHaveBeenCalledWith("/api/posts/comments/9");
  });
});

describe("users api", () => {
  it("uploadProfilePicture posts multipart data", async () => {
    const form = new FormData();
    vi.spyOn(api, "post").mockResolvedValue({ data: { user: {} } });
    await users.uploadProfilePicture("u1", form);
    expect(api.post).toHaveBeenCalledWith("/api/users/u1/profile-picture", form);
  });

  it("deleteProfile reports success", async () => {
    vi.spyOn(api, "delete").mockResolvedValue({});
    await expect(users.deleteProfile("u1")).resolves.toEqual({
      success: true,
    });
    expect(api.delete).toHaveBeenCalledWith("/api/users/u1/profile-picture");
  });

  it("changePassword puts the new password", async () => {
    const data = { oldPassword: "a", newPassword: "b" };
    vi.spyOn(api, "put").mockResolvedValue({ data: { message: "ok" } });
    await users.changePassword(data);
    expect(api.put).toHaveBeenCalledWith("/api/users/password/reset", data);
  });

  it("searchUser sends the query", async () => {
    vi.spyOn(api, "get").mockResolvedValue({ data: [] });
    await users.searchUser("ali");
    expect(api.get).toHaveBeenCalledWith("/api/users/search-user?q=ali");
  });

  it("deleteAccount deletes the user", async () => {
    vi.spyOn(api, "delete").mockResolvedValue({});
    await expect(users.deleteAccount("u1")).resolves.toEqual({
      success: true,
    });
    expect(api.delete).toHaveBeenCalledWith("/api/users/u1");
  });
});
