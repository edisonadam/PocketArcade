# Pocket Arcade

A tiny, offline-first Android arcade built with Kotlin and the native Canvas renderer.

## Current build
- Strict black-and-white interface with redesigned home and paginated game library
- Six compact game engines: Snake, Pong, Reaction Test, Memory Match, 2048 and Tic-Tac-Toe
- 2,400 generated challenge variations (400 parameterized levels per engine)
- Gesture-first controls: swipe to steer Snake, swipe to move 2048, drag to control Pong
- Visible on-screen buttons remain available where they help
- No network permission, remote assets, game downloads, account or ads
- Shared rendering and input code keeps the APK small

The 2,400 entries are generated challenge variations built on six reusable engines, not 2,400 separately authored games. The level number changes difficulty parameters where supported, while game boards and layouts are generated locally.

## APK size target
The release build uses R8 code shrinking and resource shrinking. GitHub Actions checks that the optimized APK is below 10 MB and fails the build if it exceeds that limit. The actual APK size is reported in the workflow log and artifact.

## Build
Open in Android Studio with JDK 17 and Android SDK 35, or push to the main branch to run the GitHub Actions release build.

## Download
Open the latest successful workflow run in Actions and download the PocketArcade-optimized-apk artifact.
