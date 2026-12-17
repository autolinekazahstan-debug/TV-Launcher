# CAR TUNING KZ TV

An independent Android TV launcher inspired by the usability patterns of open-source TV launchers. This project is not a fork of Lounge.

## Product plan
- Product direction: [`docs/PRODUCT_VISION.md`](docs/PRODUCT_VISION.md)
- Delivery sequence and acceptance criteria: [`docs/ROADMAP.md`](docs/ROADMAP.md)

## First milestone
- Native Android launcher entry point
- Lean Kotlin + Jetpack Compose foundation
- TV/remote-friendly home screen scaffold
- Russian and Kazakh strings
- GitHub Actions debug APK build

## Build
The workflow uses Gradle 8.11.1, JDK 17 and Android SDK to build `:app:assembleDebug`.

## Inspiration and attribution
The project studies the MIT-licensed [Lounge](https://github.com/Gingerbreadfork/lounge) project for general UX and architectural ideas. No Lounge source code is copied into this repository. If code is ever reused, its license and copyright notice will be preserved.
