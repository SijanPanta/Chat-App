import multer from "multer";
import multerS3 from "multer-s3";
import path from "path";
import s3Client from "./rustfs.js";
import { DeleteObjectCommand } from "@aws-sdk/client-s3";
// First-pass filter: rejects obviously wrong extensions and MIME types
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

const storage = multerS3({
  s3: s3Client,
  // Change the bucket based on the type of upload
  bucket: (req, file, cb) => {
    if (file.fieldname === "postImage") {
      cb(null, "posts"); // Make sure this bucket exists in RustFS!
    } else {
      cb(null, "profile-pic"); // Bucket you saw in the test script
    }
  },
  // Ensure the file is readable by the public if you're serving it directly
  acl: "public-read", 
  metadata: function (req, file, cb) {
    cb(null, { fieldName: file.fieldname });
  },
  key: function (req, file, cb) {
    const ext = path.extname(file.originalname).toLowerCase();
    
    if (file.fieldname === "postImage") {
      const uniqueSuffix = Date.now() + "-" + Math.round(Math.random() * 1e9);
      cb(null, `post-${uniqueSuffix}${ext}`);
    } else {
      // Profile picture naming logic
      cb(null, `profile-${req.params.id}`);
    }
  },
});

export const upload = multer({
  storage,
  fileFilter,
  limits: { fileSize: 5 * 1024 * 1024 }, // 5 MB
});

export async function deleteImage(imageUrl) {
  const url = new URL(imageUrl);
  const key = url.pathname.replace("/posts/", "");  

  await s3Client.send(new DeleteObjectCommand({
    Bucket: "posts",         
    Key: key,
  }));
}