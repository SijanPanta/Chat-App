# Chat App - Android (Kotlin)

Native Android client for the Chat-App backend. It talks to the same services as the
web frontend:

- REST API: `http://10.0.2.2:3030` (Express backend)
- Realtime chat: `http://10.0.2.2:4001` (Socket.IO chat service)

`10.0.2.2` is how the Android emulator reaches `localhost` on the host machine.
Both URLs are set as `BuildConfig` fields in `app/build.gradle.kts`.

## Requirements

- JDK 17 (AGP needs a JDK that ships `jlink`; on this machine use
  `JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64`)
- Android SDK with `platforms;android-35` and `build-tools;35.0.0`
  (`local.properties` must point to it via `sdk.dir`, it is gitignored)
- A running backend stack: `docker compose up` then `npm run dev:all` from the repo root

## Build and install

```bash
cd android
./gradlew :app:assembleDebug
adb install app/build/outputs/apk/debug/app-debug.apk
```

## Tests

```bash
./gradlew test
```

## Using a physical device

The backend runs on your computer, not on the phone: phone and computer must be on the
same network and the backend stack must be running. Build with your computer's LAN IP:

```bash
./gradlew :app:assembleDebug -Pchatapp.host=192.168.1.50
```

Debug builds allow cleartext HTTP to any host (`src/debug/res/xml/network_security_config.xml`);
release builds keep the strict allowlist in `src/main/res/xml/network_security_config.xml`.

## Known limits

- Chat messages are not persisted by the backend: there is no history endpoint, so the
  app shows only live messages, exactly like the web client. Both users must be online.
- Direct messages use the room id `dm_<idA>_<idB>` with the ids sorted as strings, the
  same way the web client builds it, so both clients land in the same room.
- No push notifications (the notification service has no mobile transport yet).
- Cleartext HTTP is for local development only; production needs TLS.
