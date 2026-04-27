import grpc from "@grpc/grpc-js";
import protoLoader from "@grpc/proto-loader";
import path from "path";
import { fileURLToPath } from "url";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const GRPC_HOST = process.env.GRPC_HOST || "localhost:50051";

const packageDefinition = protoLoader.loadSync(path.join(__dirname, "../proto/user.proto"), {
  keepCase: false,
  longs: String,
  enums: String,
  defaults: true,
  oneofs: true
});

const proto = grpc.loadPackageDefinition(packageDefinition);
const userService = proto.user.UserService;

const client = new userService(GRPC_HOST, grpc.credentials.createInsecure());

export async function clearUserCache(userId) {
  return new Promise((resolve, reject) => {
    client.clearUserCache({ userId }, (err, response) => {
      if (err) reject(err);
      else resolve(response);
    });
  });
}

export async function verifyToken(token) {
  return new Promise((resolve, reject) => {
    client.verifyToken({ token }, (err, response) => {
      if (err) reject(err);
      else resolve(response);
    });
  });
}

export async function invalidateToken(token) {
  return new Promise((resolve, reject) => {
    client.invalidateToken({ token }, (err, response) => {
      if (err) reject(err);
      else resolve(response);
    });
  });
}
