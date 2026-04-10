import multer from "multer";
import path from "path";
import s3Client from "./rustfs.js";
import { PutObjectCommand, DeleteObjectCommand } from "@aws-sdk/client-s3";
import { fileTypeFromBuffer } from "file-type";

// First-pass filter: rejects obviously wrong extensions and MIME types from headers
const fileFilter = (req, file, cb) => {
  const allowedTypes = /jpeg|jpg|png|gif|webp/;
  const extname = allowedTypes.test(
    path.extname(file.originalname).toLowerCase(),
  );
  const mimetype = allowedTypes.test(file.mimetype);

  if (extname && mimetype) {
    cb(null, true);
  } else {
    cb(new Error("Only image files are allowed (jpeg, jpg, png, gif, webp)"));
  }
};

// Use memoryStorage so we can inspect the file buffer for magic numbers
const multerUpload = multer({
  storage: multer.memoryStorage(),
  fileFilter,
  limits: { fileSize: 5 * 1024 * 1024 }, // 5 MB
});

export const upload = {
  // Wrap the single upload method in an array of middlewares
  single: (fieldname) => {
    return [
      (req, res, next) => {
        multerUpload.single(fieldname)(req, res, (err) => {
          if (err instanceof multer.MulterError) {
            if (err.code === "LIMIT_FILE_SIZE") {
              return res
                .status(400)
                .json({ error: "File size cannot exceed 5MB" });
            }
            return res.status(400).json({ error: err.message });
          } else if (err) {
            return res.status(400).json({ error: err.message });
          }
          next();
        });
      },
      async (req, res, next) => {
        // If no file was uploaded, just continue to the controller
        if (!req.file) {
          return next();
        }

        try {
          // 1. Verify the file actually is an image using its magic numbers (real bytes)
          const type = await fileTypeFromBuffer(req.file.buffer);

          if (
            !type ||
            !/^(image\/jpeg|image\/png|image\/gif|image\/webp)$/.test(type.mime)
          ) {
            return res.status(400).json({
              error: "Invalid file content. Real file type must be an image.",
            });
          }

          // 2. Prepare upload details for S3
          const ext = path.extname(req.file.originalname).toLowerCase();
          let bucket, key;

          if (req.file.fieldname === "postImage") {
            bucket = "posts";
            const uniqueSuffix =
              Date.now() + "-" + Math.round(Math.random() * 1e9);
            key = `post-${uniqueSuffix}${ext}`;
          } else {
            bucket = "profile-pic";
            key = `profile-${req.params.id}`;
          }

          // 3. Upload buffer directly to S3 via the AWS SDK
          await s3Client.send(
            new PutObjectCommand({
              Bucket: bucket,
              Key: key,
              Body: req.file.buffer,
              ContentType: type.mime, // use the verified real mime type
              ACL: "public-read",
              Metadata: { fieldName: req.file.fieldname },
            }),
          );

          // 4. Attach the expected location URL for the controller
          req.file.location = `http://localhost:9000/${bucket}/${key}`;

          next();
        } catch (error) {
          console.error("Upload error:", error);
          res.status(500).json({ error: "Failed to process and upload image" });
        }
      },
    ];
  },
};

export async function deleteImage(imageUrl) {
  if (!imageUrl) return;
  try {
    const url = new URL(imageUrl);
    // Remove the leading slash and bucket name if the bucket is 'posts'
    const key = url.pathname.replace(/^\/posts\//, "").replace(/^\//, "");

    await s3Client.send(
      new DeleteObjectCommand({
        Bucket: "posts",
        Key: key,
      }),
    );
  } catch (error) {
    console.error("Failed to delete image from S3:", error);
  }
}
