import db from "../models/index.js";
import { deleteImage } from "../config/multer.js";

const { User, Post, Category, Like, Comments } = db;

export const createPost = async (userId, userName, content, url, options = {}) => {
  return await Post.create(
    {
      userId,
      userName,
      content,
      images: url,
    },
    options,
  );
};

const attachLikeData = async (posts, currentUserId) => {
  const postIds = posts.map((post) => post.postId);
  if (postIds.length === 0) return posts;

  const counts = await Like.count({
    where: { postId: postIds },
    group: ["postId"],
    raw: true,
  });
  const countByPost = new Map(
    counts.map((row) => [Number(row.postId), Number(row.count)]),
  );

  const myLikes = await Like.findAll({
    where: { postId: postIds, userId: currentUserId },
    attributes: ["postId"],
    raw: true,
  });
  const likedByMe = new Set(myLikes.map((like) => Number(like.postId)));

  return posts.map((post) => {
    const postJson = post.toJSON();
    return {
      ...postJson,
      likesCount: countByPost.get(Number(postJson.postId)) || 0,
      isLiked: likedByMe.has(Number(postJson.postId)),
    };
  });
};

export const getAllPosts = async (offset, limit, currentUserId) => {
  const result = await Post.findAndCountAll({
    offset: Number(offset),
    limit: Number(limit),
    distinct: true,
    order: [["createdAt", "DESC"]],
    include: [
      {
        model: Category,
        through: { attributes: [] },
        attributes: ["id", "name"],
      },
      {
        model: User,
        as: "author",
        attributes: ["profilePicture"],
      },
    ],
  });

  return {
    count: result.count,
    rows: await attachLikeData(result.rows, currentUserId),
  };
};

export const getUserPosts = async (userId, offset, limit, currentUserId) => {
  const result = await Post.findAndCountAll({
    offset: Number(offset),
    limit: Number(limit),
    distinct: true,
    order: [["createdAt", "ASC"]],
    where: { userId },
    include: [
      {
        model: Category,
        through: { attributes: [] },
        attributes: ["id", "name"],
      },
    ],
  });

  return {
    count: result.count,
    rows: await attachLikeData(result.rows, currentUserId),
  };
};

export const getPostById = async (postId) => {
  const post = await Post.findOne({ where: { postId } });
  return post;
};

export const deletePostById = async (postId) => {
  const post = await Post.findOne({ where: { postId } });
  if (!post) {
    throw new Error("Post not found");
  }
  if (post.images) {
    await deleteImage(post.images);
  }
  return await post.destroy();
};

export const createComment = async (postId, userId, content, parentId) => {
  const comment = await Comments.create({
    postId,
    userId,
    content,
    parentId: parentId ?? null,
  });

  return comment;
};

export const getComments = async (postId, page = 1, limit = 5) => {
  const post = await Post.findOne({ where: { postId } });
  if (!post) {
    throw new Error("Post not found");
  }
  
  const offset = (page - 1) * limit;
  const result = await Comments.findAndCountAll({
    where: { postId, parentId: null },
    include: [
      {
        model: User,
        attributes: ["userId", "username", "profilePicture"],
        as: "user",
      },
      {
        model: Comments,
        as: "reply",
        separate: true,
        limit: 5,
        order: [["createdAt", "ASC"]],
        include: [
          {
            model: User,
            attributes: ["userId", "username", "profilePicture"],
            as: "user",
          },
        ],
      },
    ],
    order: [["createdAt", "DESC"]],
    limit: Number(limit),
    offset: Number(offset),
  });
  return {
    comments: result.rows,
    totalPages: Math.ceil(result.count / limit),
    currentPage: Number(page),
  };
};

export const getCommentbyId = async (id) => {
  return await Comments.findOne({
    where: { id },
  });
};

export const deleteComment = async (id, userId, postId) => {
  const comment = await Comments.findOne({
    where: { id },
    include: [
      {
        model: Post,
        attributes: ["postId", "userId"],
      },
    ],
  });
  if (!comment) {
    throw new Error("Comment not found");
  }
  const isCommentAuthor = comment.userId === userId;
  const isPostOwner = comment.Post && comment.Post.userId === userId;
  if (!isCommentAuthor && !isPostOwner) {
    throw new Error(
      "Unauthorized: You can only delete your own comments or comments on your posts",
    );
  }
  return await comment.destroy();
};

// export const getReply = async (commentId, page = 1, limit = 5) => {
//   const offset = (page - 1) * limit;
//   const result = await Comments.findAndCountAll({
//     where: { parentId: commentId },
//     limit: Number(limit),
//     offset: Number(offset),
//     include: [{ model: User, attributes: ["userId", "username"], as: "user" }],
//     order: [["createdAt", "ASC"]],
//   });
// };
