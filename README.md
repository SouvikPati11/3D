# Ludo Master 3D

A production-quality, 100% offline native Android **3D-style Ludo** game built with **Kotlin**, **Jetpack Compose**, **Custom Canvas**, and **DataStore**.

## Features

- **100% Offline Single-Player**: No login, no accounts, no ads, and no internet permission required.
- **Flexible Player Modes**:
  - **2 Players**: 1 Human vs 1 AI in opposite corners.
  - **3 Players**: 1 Human vs 2 AI opponents distributed across the board.
  - **4 Players**: Full 4-corner classic match (1 Human vs 3 AI).
- **Complete Traditional Ludo Rules**:
  - Roll a **6** to deploy tokens from the Home Base.
  - Extra turns on rolling a **6** or capturing an opponent token.
  - **Three consecutive 6s** rule forfeits the turn to keep gameplay fair.
  - **8 Safe Zones** (4 colored start squares + 4 star tiles) protect tokens from capture.
  - Exact dice roll required to finish into the central Home triangle.
- **Three AI Difficulty Levels**:
  - **Easy**: Casual opponent with mostly random legal moves.
  - **Medium**: Tactical AI prioritizing safe zones, exits, and captures.
  - **Hard**: Strategic evaluator weighing threat differentials, opponent progress, chasing, and home-stretch protection.
- **3D-Style Graphics, Animations & Sound**:
  - Custom Canvas 3D wooden-framed Ludo board, recessed home yards, glossy shaded pawns, and multi-token stacking offsets.
  - 3D tumbling dice animation, cell-by-cell hop animations, capture bursts, and celebratory confetti.
  - Synthesized offline sound effects (`AudioTrack`) + optional haptic feedback.
- **Local Save & Resume**:
  - Automatically saves match progress and settings in Jetpack **DataStore**.

## Project Package & Build Info

- **Application ID**: `com.souvikpatil.ludomaster3d`
- **Minimum SDK**: 24 (supports Android 8.0+ seamlessly)
- **Target / Compile SDK**: 36

## GitHub Actions Automated Builds

Every push to `main`, pull request, or manual `workflow_dispatch` runs `.github/workflows/android-build.yml` to execute:

```bash
./gradlew --init-script .github/ci-signing.init.gradle clean testDebugUnitTest assembleDebug assembleRelease bundleRelease
```

### Release Signing Secrets (Optional)

Configure these repository secrets in GitHub Settings → Secrets and variables → Actions to produce signed release builds:

- `ANDROID_KEYSTORE_BASE64`: Base64-encoded `.jks` / `.keystore` file
- `ANDROID_KEYSTORE_PASSWORD`: Keystore password
- `ANDROID_KEY_ALIAS`: Key alias
- `ANDROID_KEY_PASSWORD`: Key password

If signing secrets are not set, the workflow still builds `app-debug.apk`, unsigned `app-release.apk`, and `app-release.aab`, and uploads all three as workflow artifacts retained for 30 days.
