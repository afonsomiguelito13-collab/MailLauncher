# MailLauncher

An open-source Android Minecraft launcher project inspired by the architecture and history of [PojavLauncher](https://github.com/PojavLauncherTeam/PojavLauncher).

MailLauncher aims to bring back the nostalgic feel of early Minecraft launchers while making it possible to explore Minecraft's older versions, starting with **Minecraft Alpha**.

> MailLauncher is an independent community project. It is not affiliated with, endorsed by, or an official build of PojavLauncher, Amethyst, or Mojang/Microsoft.

## Project goals

- Build an Android launcher with Kotlin.
- Recreate a classic, lightweight launcher interface inspired by older PojavLauncher designs.
- Start with Minecraft Alpha versions, then progressively explore Indev, Infdev, Beta, and Release versions.
- Install compatible Java runtimes inside the app.
- Integrate the required game libraries, native runtime bridge, graphics, and audio components.
- Keep the project source available for community inspection and contributions.

## Current status

**Early development.**

Implemented:
- Native Android app shell and nostalgic home screen.
- Initial Minecraft Alpha profile selector.
- Java 8 ARM64 runtime download from the Amethyst OpenJDK runtime release.
- SHA-256 and file-size verification before extraction.
- Safe extraction into MailLauncher's private app storage.
- Runtime status and download progress in the app.
- OpenGL ES 2.0 voxel-style rotating cube preview and GPU renderer detection.
- Landscape game screen with touch-control overlay.
- Official Minecraft Java version manifest lookup and SHA-1-verified download of the latest listed Alpha client JAR.
- Reproducible Holy GL4ES Android ARM64 build script, pinned to upstream revision `43cebcb94efede09c1bd0dadb0c49a7b3cec3de5`.
- GitHub Actions workflow that compiles the native library with Android NDK r27d and uploads it as a build artifact.

Not implemented yet:
- Packaging the compiled GL4ES artifact into normal APK builds.
- EGL/context bridge and native renderer selection for Minecraft/LWJGL.
- Complete Minecraft version installation, including all required libraries and runtime integration.
- Pack200 processing and the native JVM launch bridge.
- LWJGL 2 and audio integration.
- Actual Minecraft launching.

The OpenGL ES screen currently renders a rotating voxel-style cube as a GPU test, not the Minecraft world renderer. The GL4ES workflow currently builds a separate ARM64 native-library artifact; it does **not** connect GL4ES to the game yet. The downloader retrieves only the official Alpha client JAR and its version metadata; required libraries, full runtime integration, and account authentication are not implemented. A valid Minecraft Java Edition licence is required to play. **The current build cannot launch Minecraft yet.**

## Build from Termux

The project uses Android SDK 36, Kotlin 2.4.21, Android Gradle Plugin 9.3.1, and a Gradle 9.7.0 wrapper.

```bash
git clone https://github.com/afonsomiguelito13-collab/MailLauncher.git
cd MailLauncher

export ANDROID_HOME="$HOME/android-sdk"
export ANDROID_SDK_ROOT="$ANDROID_HOME"

gradle wrapper --gradle-version 9.7.0
./gradlew assembleDebug
```

The debug APK is generated at:

```
app/build/outputs/apk/debug/app-debug.apk
```

### Build Holy GL4ES for Android ARM64

The native build uses the official Android NDK, which requires a supported Linux x86_64 build host. The standard Google NDK host tools do not run natively in Termux on ARM64, so use the included GitHub Actions workflow:

1. Open the repository's **Actions** tab.
2. Select **Build Holy GL4ES (Android ARM64)**.
3. Choose **Run workflow**.
4. Download the `holy-gl4es-android-arm64` artifact after the workflow succeeds.

To build on a supported Linux host with NDK r27d installed:

```bash
export ANDROID_NDK_HOME="$ANDROID_HOME/ndk/27.2.12479018"
scripts/build-holy-gl4es-android.sh
```

The script places the resulting library at `app/src/main/jniLibs/arm64-v8a/libgl4es_114.so`. This is a build step only: the app still needs an EGL/OpenGL bridge and LWJGL renderer integration before Minecraft can use it.

## Runtime download

The current Java 8 ARM64 package is downloaded on demand from the [Amethyst OpenJDK build release](https://github.com/AngelAuraMC/angelauramc-openjdk-build/releases/tag/download_jre8). MailLauncher verifies the published SHA-256 digest before extracting it. The runtime is not bundled inside the APK.

The first runtime manager build supports **ARM64 only**. Other Android CPU architectures are not enabled yet.

See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) and [THIRD_PARTY_NOTICES_HOLY_GL4ES.txt](THIRD_PARTY_NOTICES_HOLY_GL4ES.txt) for runtime and dependency notices.

## Inspiration and acknowledgements

MailLauncher takes inspiration from PojavLauncher's approach to running Minecraft Java Edition on Android. PojavLauncher and its successor projects are separate projects with their own contributors, source code, and licenses.

If MailLauncher incorporates or modifies PojavLauncher code or other third-party components, their original copyright notices and license terms will be preserved. PojavLauncher is distributed under the **GNU LGPL v3.0**; consult its [license](https://github.com/PojavLauncherTeam/PojavLauncher/blob/v3_openjdk/LICENSE) and the licenses of every dependency before copying, modifying, or redistributing code.

## Contributing

Contributions, issue reports, and technical discussion are welcome. Please open an issue before making large changes so the scope can be discussed.

## Disclaimer

Minecraft is a trademark of Mojang Studios. This project is unofficial and is not associated with Mojang Studios or Microsoft.
