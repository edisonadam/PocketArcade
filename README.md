# Pocket Arcade

An early native Android foundation for Pocket Arcade.

## Current prototype
- Strict black-and-white Jetpack Compose interface
- Home, Games, IRL, Create, and Profile navigation
- Offline-first app shell
- Playable reaction-time test with randomized start delay
- Initial catalogue tiles; Snake, Pong, and other games are not implemented yet

## Build locally
Open the repository in Android Studio with JDK 17 and Android SDK 35 installed, then run the `app` configuration.

## Build APK with GitHub Actions
Every push to `main` runs the Android debug build. When the workflow succeeds, download the `PocketArcade-debug-apk` artifact from the workflow run's Artifacts section.

## Roadmap
1. Add a reusable Canvas renderer and fixed-timestep game loop.
2. Implement Snake as the first complete engine-driven game.
3. Add shared input, collision, scoring, and save systems.
4. Implement IRL pass-the-phone sessions.
5. Build the template-based game creator.

This is a starter prototype, not the finished Pocket Arcade catalogue.

## Build configuration
The Android module compiles both Java and Kotlin bytecode for JVM 17 to keep toolchain targets consistent.
