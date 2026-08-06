# Chat-App

A full-stack social chat application: a REST API with a Next.js web frontend, a Socket.IO chat service, a dedicated auth service, a RabbitMQ notification worker, and a Kotlin/Compose Android client.

## Features

- **Auth** – register, login, logout, current user, password reset (JWT, Redis-backed session cache and token blacklist)
- **Posts** – create posts with an image, paginated feed, likes, delete (owner or admin)
- **Comments** – threaded comments and replies
- **Users** – profile page, profile picture upload, user search
- **Chat** – real-time global and direct-message rooms over Socket.IO
- **Notifications** – RabbitMQ consumer for user events (currently logs the welcome email instead of sending it)
- **Android app** – Compose client for the same API and chat socket

## Architecture

```
frontend (Next.js :3000)
      |  REST (JWT)                 Socket.IO
      v                              v
backend (Express :3030)  <----  chat-services (:4001)
      |  gRPC (:50051)                |  JWT + Redis user cache
      v                              v
auth-services (Express :4040) ---> Redis (:6379)
      |                              
      +--> MySQL (Sequelize)  +--> RabbitMQ (:5672) --> notification-services
      |
      +--> S3-compatible storage (rustfs :9000)
```

- The **backend** owns posts, comments, likes, users and images. It calls **auth-services** over gRPC to verify JWTs and clear the user cache.
- **auth-services** owns registration/login and publishes `user.registered` / `user.login` events to RabbitMQ.
- **chat-services** authenticates sockets with the same JWT and the Redis user cache.
- **notification-services** consumes the `notifications` queue.

## Repository layout

| Path | What it is |
| --- | --- |
| `backend/` | Main Express 5 API (controllers, routes, services, models) |
| `auth-services/` | Auth microservice (Express, gRPC server, Redis, RabbitMQ) |
| `chat-services/` | Socket.IO chat microservice |
| `notification-services/` | RabbitMQ notification consumer |
| `frontend/` | Next.js 16 App Router web client (React 19, react-query, socket.io-client) |
| `android/` | Kotlin/Compose Android app (Gradle, Retrofit, Socket.IO) |
| `migrations/` | Sequelize migrations |
| `config/` | Shared Sequelize config |
| `tests/` | Backend tests (`node:test`) |

## Tech stack

- **Backend:** Node.js (ESM), Express 5, Sequelize + MySQL, JWT, Redis, gRPC, S3 (rustfs), pino, zod, Swagger
- **Auth service:** Express 5, Sequelize + MySQL, bcrypt, JWT, Redis, `@grpc/grpc-js`, amqplib
- **Chat service:** Socket.IO, Redis, JWT, Express
- **Notifications:** amqplib, pino
- **Frontend:** Next.js 16, React 19, TanStack Query, axios, Tailwind CSS, Socket.IO client
- **Android:** Kotlin 2.0, Jetpack Compose, Retrofit + kotlinx-serialization, OkHttp, DataStore, Coil, Socket.IO client

## Prerequisites

- Node.js 22+ (backend tests use `--experimental-test-module-mocks`)
- MySQL 8+
- Docker (for Redis, RabbitMQ, rustfs, Mailpit)
- Android builds only: JDK 17 and the Android SDK (platform 35, build-tools 35.0.0)

## Getting started

### 1. Environment

```bash
cp .example.env .env
```

Edit `.env`: set `DB_*` for your MySQL instance, `JWT_SECRET`, and the `RUSTFS_*` keys. The backend and Sequelize CLI read the root `.env`; `chat-services` reads `chat-services/.env` and the frontend reads `frontend/.env.local`. `auth-services` and `notification-services` load a `.env` from their own working directory, so also copy the root file to `auth-services/.env` and `notification-services/.env` (the `npm run dev:*` scripts start each service inside its own directory).

### 2. Infrastructure

```bash
docker compose up -d
```

This starts Redis (`6379`), RabbitMQ (`5672`, management UI `15672`), rustfs (`9000`, console `9001`) and Mailpit (`1025` SMTP, `8025` UI). **MySQL is not part of the compose file** – run it yourself and create the database:

```sql
CREATE DATABASE chat_app;
```

### 3. Install dependencies

```bash
npm install
npm install --prefix frontend
```

### 4. Migrate

```bash
npx sequelize-cli db:migrate
```

Sequelize reads `.sequelizerc` → `config/config.js`.

### 5. Run everything

```bash
npm run dev:all
```

Or start services individually:

| Command | Service |
| --- | --- |
| `npm run dev` | Backend API (`:3030`) |
| `npm run dev:frontend` | Next.js web app (`:3000`) |
| `npm run dev:auth` | Auth service (`:4040`, gRPC `:50051`) |
| `npm run dev:chat` | Chat service (`:4001`) |
| `npm run dev:notifications` | Notification worker |

Android: open `android/` in Android Studio, or build from the CLI:

```bash
cd android && ./gradlew :app:assembleDebug
```

The app points at `http://10.0.2.2:3030` (API) and `http://10.0.2.2:4001` (socket) for an emulator talking to your host machine.

## Ports

| Port | Service |
| --- | --- |
| 3030 | Backend REST API |
| 3000 | Frontend |
| 4040 | Auth service HTTP |
| 50051 | Auth service gRPC |
| 4001 | Chat service (Socket.IO) |
| 3306 / 3307 | MySQL (`3307` in `.example.env`, `3306` is the MySQL default) |
| 6379 | Redis |
| 5672 / 15672 | RabbitMQ / management UI |
| 9000 / 9001 | rustfs S3 / console |
| 1025 / 8025 | Mailpit SMTP / UI |

## API documentation

Swagger UI is served by the backend at `http://localhost:3030/api-docs`.

Base routes:

- `/api/auth` – register, login, logout, me, password reset
- `/api/posts` – feed, create, delete, like, comments
- `/api/users` – list, search, update, profile picture, password reset

## Testing

| Suite | Command | Notes |
| --- | --- | --- |
| Backend | `npm test` | `node:test`, module mocks; 39 tests |
| Frontend | `npm test --prefix frontend` | Vitest + jsdom + Testing Library; 32 tests |
| Android | `cd android && JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew :app:testDebugUnitTest` | JUnit4 + MockK; 54 tests |

Use JDK 17 for Gradle. A Java 21 **JRE** lacks the `jlink` executable that the Android Gradle plugin needs and the build fails with `JdkImageTransform ... jlink executable ... does not exist`.

## Environment variables

See `.example.env` for the full list. The important ones:

| Variable | Used by |
| --- | --- |
| `DB_HOST`, `DB_PORT`, `DB_USER`, `DB_PASS`, `DB_NAME` | Backend, auth service |
| `JWT_SECRET`, `JWT_EXPIRES_IN` | Backend, auth, chat |
| `REDIS_URL` | Backend, auth, chat |
| `RABBITMQ_URL` | Auth, notifications |
| `PORT`, `AUTH_SERVICE_PORT`, `CHAT_SERVICE_PORT`, `GRPC_PORT` | Services |
| `GRPC_HOST`, `AUTH_SERVICE_URL` | Backend → auth |
| `RUSTFS_ACCESS_KEY`, `RUSTFS_SECRET_KEY` | Backend image upload |
| `SMTP_*` | Notification service (not wired yet) |

## Notes

- Images are stored in rustfs (S3-compatible); the backend serves their URLs.
- Redis holds the user cache (1 hour TTL) and the JWT blacklist used by logout and password reset.
- The notification service currently simulates sending the welcome email; no mail is actually delivered.
