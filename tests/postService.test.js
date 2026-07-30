import test from "node:test";
import assert from "node:assert/strict";

const db = {
  User: {},
  Post: { findOne: async () => null },
  Category: {},
  Like: {},
  Comments: { findOne: async () => null, findAndCountAll: async () => ({ rows: [], count: 0 }) },
};

test("postService comments", async (t) => {
  t.mock.module("../backend/models/index.js", {
    defaultExport: db,
  });
  t.mock.module("../backend/config/multer.js", {
    namedExports: { deleteImage: async () => {} },
  });

  const postService = await import("../backend/services/postService.js");

  await t.test("getComments rejects a missing post", async () => {
    db.Post.findOne = async () => null;
    await assert.rejects(() => postService.getComments(99), {
      message: "Post not found",
    });
  });

  await t.test("getComments paginates and hydrates replies", async () => {
    db.Post.findOne = async () => ({ postId: 1 });
    let received;
    db.Comments.findAndCountAll = async (options) => {
      received = options;
      return { rows: [{ id: 1 }], count: 12 };
    };

    const result = await postService.getComments(1, 3, 5);

    assert.equal(received.offset, 10);
    assert.equal(received.limit, 5);
    assert.deepEqual(received.where, { postId: 1, parentId: null });
    const replyInclude = received.include.find((i) => i.as === "reply");
    assert.equal(replyInclude.separate, true);
    assert.equal(replyInclude.limit, 5);
    assert.equal(result.totalPages, 3);
    assert.equal(result.currentPage, 3);
    assert.deepEqual(result.comments, [{ id: 1 }]);
  });

  await t.test("getComments defaults to page 1 with a limit of 5", async () => {
    db.Post.findOne = async () => ({ postId: 1 });
    let received;
    db.Comments.findAndCountAll = async (options) => {
      received = options;
      return { rows: [], count: 0 };
    };

    const result = await postService.getComments(1);

    assert.equal(received.offset, 0);
    assert.equal(received.limit, 5);
    assert.equal(result.totalPages, 0);
    assert.equal(result.currentPage, 1);
  });

  await t.test("deleteComment rejects a missing comment", async () => {
    db.Comments.findOne = async () => null;
    await assert.rejects(() => postService.deleteComment(1, "u1", 1), {
      message: "Comment not found",
    });
  });

  await t.test("deleteComment lets the comment author delete", async () => {
    let destroyed = false;
    db.Comments.findOne = async () => ({
      userId: "u1",
      Post: { userId: "u2" },
      destroy: async () => {
        destroyed = true;
      },
    });
    await postService.deleteComment(1, "u1", 1);
    assert.equal(destroyed, true);
  });

  await t.test("deleteComment lets the post owner delete", async () => {
    let destroyed = false;
    db.Comments.findOne = async () => ({
      userId: "u1",
      Post: { userId: "u2" },
      destroy: async () => {
        destroyed = true;
      },
    });
    await postService.deleteComment(1, "u2", 1);
    assert.equal(destroyed, true);
  });

  await t.test("deleteComment rejects an unrelated user", async () => {
    db.Comments.findOne = async () => ({
      userId: "u1",
      Post: { userId: "u2" },
      destroy: async () => {},
    });
    await assert.rejects(() => postService.deleteComment(1, "u3", 1), {
      message: /Unauthorized/,
    });
  });

  await t.test("deleteComment rejects a reply by another user", async () => {
    db.Comments.findOne = async () => ({
      userId: "u1",
      Post: { userId: "u2" },
      destroy: async () => {},
    });
    await assert.rejects(() => postService.deleteComment(1, "u4", 1), {
      message: /Unauthorized/,
    });
  });
});
