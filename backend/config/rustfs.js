import { S3Client } from "@aws-sdk/client-s3";
import dotenv from "dotenv";
import { fileURLToPath } from "url";
import path from "path";

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);
dotenv.config({ path: path.resolve(__dirname, "../../.env") });

const s3Client = new S3Client({
  endpoint: "http://localhost:9000", // RustFS running on your PC
  region: "us-east-1", // doesn't matter, just needs a value
  credentials: {
    accessKeyId: process.env.RUSTFS_ACCESS_KEY, // your RUSTFS_ACCESS_KEY
    secretAccessKey: process.env.RUSTFS_SECRET_KEY, // your RUSTFS_SECRET_KEY
  },
  forcePathStyle: true, // required for non-AWS S3
});

export default s3Client;
