import * as postService from "../services/postService.js";
import db from "../models/index.js";
import { deleteImage } from "../config/multer.js";
import { logger } from '../utils/logger.js';
const { Category, Like } = db;
export const createPost = async (req, res) => {
  let imgUrl = null;
  let transaction;
  try {
    if (req.file) {
      imgUrl = req.file.location;
    }

    // Extract content and categories from req.body
    const { content } = req.body;
    let categories = req.body.categories;

    // Parse categories if it's a JSON string
    if (typeof categories === "string") {
      try {
        categories = JSON.parse(categories);
      } catch (e) {
        categories = [];
      }
    }

    if (!content || content.trim() === "") {
      await deleteImage(imgUrl);
      return res.status(400).json({ message: "Content cannot be empty" });
    }

    transaction = await db.sequelize.transaction();

    // Create the post first
    const newPost = await postService.createPost(
      req.user.userId,
      req.user.username,
      content,
      imgUrl,
      { transaction },
    );

    // Handle categories if provided
    let categoryInstances = [];
    if (categories && Array.isArray(categories) && categories.length > 0) {
      // Validate and fetch/create categories
      categoryInstances = await Promise.all(
        categories.map(async (catName) => {
          const [catInstance] = await Category.findOrCreate({
            where: { name: catName },
            transaction,
          });
          return catInstance;
        }),
      );

      // Associate the post with the categories
      await newPost.addCategories(categoryInstances, { transaction });
    }

    await transaction.commit();
    transaction = null;

    res.status(201).json({
      message: "Post created successfully",
      post: newPost,
      ...(categoryInstances.length ? { categories: categoryInstances } : {}),
    });
  } catch (err) {
    if (transaction) await transaction.rollback();
    await deleteImage(imgUrl);
    logger.error("Error creating post:", err.message);
    res.status(500).json({
      message: "Failed to create post",
      error: err.message,
    });
  }
};
export const getAllPosts = async (req, res) => {
  try {
    // logger.info('Fetching all posts');
    const page = parseInt(req.query.page) || 1;
    const limit = parseInt(req.query.limit) || 10;
    const offset = (page - 1) * limit;
    const allPosts = await postService.getAllPosts(
      offset,
      limit,
      req.user.userId,
    );
    res.status(200).json({
      posts: allPosts,
    });
  } catch (error) {
    res.status(500).json({
      message: "couldnot fetch the posts",
      error: error.message,
    });
  }
};

export const getUserPosts = async (req, res) => {
  try {
    const page = parseInt(req.query.page) || 1;
    const limit = parseInt(req.query.limit) || 10;
    const offset = (page - 1) * limit;
    const { id } = req.params;
    const currentUserId = req.user?.userId; // Get current logged-in user
    const posts = await postService.getUserPosts(
      id,
      offset,
      limit,
      currentUserId,
    );
    res.status(200).json({
      posts,
    });
  } catch (error) {
    res.status(400).json({
      error: error.message,
    });
  }
};

export const deletePost = async (req, res) => {
  try {
    const { id } = req.params;
    const existing = await postService.getPostById(id);
    if (!existing) {
      return res.status(404).json({ error: "Post not found" });
    }
    const isOwner = String(existing.userId) === String(req.user.userId);
    const isAdmin = req.user.role?.toLowerCase() === "admin";
    if (!isOwner && !isAdmin) {
      return res.status(403).json({ error: "You can only delete your own posts" });
    }
    const post = await postService.deletePostById(id);
    res.status(200).json({
      message: "Post deleted successfully",
      post,
    });
  } catch (error) {
    return res.status(404).json({ error: error.message });
  }
};

export const toggleLike = async (req, res) => {
  try {
    const { postId } = req.params;
    const userId = req.user.userId;
    const post = await postService.getPostById(postId);
    if (!post) {
      return res.status(404).json({ error: "Post not found" });
    }
    const existingLike = await Like.findOne({
      where: { userId, postId },
    });
    if (existingLike) {
      await existingLike.destroy();
      res.status(200).json({ liked: false, message: "Unliked" });
    } else {
      await Like.create({ userId, postId });
      return res.status(201).json({ liked: true, message: "Liked" });
    }
  } catch (error) {
    return res.status(500).json({ error: error.message });
  }
};

export const createComment = async (req, res) => {
  try {
    const { postId, commentId } = req.params;
    const { content } = req.body;
    const userId = req.user.userId;
    if (!content || content.trim() === "") {
      return res.status(400).json({ error: "Content cannot be empty" });
    }

    const post = await postService.getPostById(postId);
    if (!post) {
      return res.status(404).json({ error: "post not found" });
    }

    // If a commentId is provided, validate it exists and belongs to this post
    if (commentId) {
      const parentComment = await postService.getCommentbyId(commentId);
      if (!parentComment) {
        return res.status(404).json({ error: "Parent comment not found" });
      }
      if (String(parentComment.postId) !== String(postId)) {
        return res
          .status(400)
          .json({ error: "Parent comment does not belong to this post" });
      }
    }

    const comment = await postService.createComment(
      postId,
      userId,
      content,
      commentId,
    );
    return res.status(201).json({ postId, userId, comment });
  } catch (error) {
    return res.status(500).json({ error: error.message });
  }
};

export const getComments = async (req, res) => {
  try {
    req.log.info(`Fetching comments for postId: ${req.params.postId}`);
    const { postId } = req.params;
    const { page = 1, limit = 5 } = req.query;
    const result = await postService.getComments(postId, page, limit);
    return res.status(200).json(result);
  } catch (error) {
    return res.status(500).json({ error: error.message });
  }
};

export const deleteComment = async (req, res) => {
  try {
    const { commentId } = req.params;

    const userId = req.user.userId;
    const deletedComment = await postService.deleteComment(commentId, userId);

    return res.status(200).json({
      message: "Comment deleted successfully",
      comment: deletedComment,
    });
  } catch (error) {
    const status =
      error.message === "Comment not found"
        ? 404
        : error.message.startsWith("Unauthorized")
          ? 403
          : 500;
    return res.status(status).json({ error: error.message });
  }
};

// export const getReply = async (req, res) => {
//   try {
//     const {commentId } = req.params;
//     const userId = req.user.userId;
//     const reply = await postService.getReplies(commentId);
//     return res.status(201).json({userId, reply });
//   } catch (error) {
//     return res.status(500).json({ error: error.message });
//   }
// }
