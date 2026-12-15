# MailLauncher

An open-source Android Minecraft launcher project inspired by the architecture and history of [PojavLauncher](https://github.com/PojavLauncherTeam/PojavLauncher).

MailLauncher aims to bring back the nostalgic feel of early Minecraft launchers while making it possible to explore Minecraft's older versions, starting with **Minecraft Alpha**.

> MailLauncher is an independent community project. It is not affiliated with, endorsed by, or an official build of PojavLauncher or Mojang/Microsoft.

## Project goals

- Build an Android launcher with Kotlin.
- Recreate a classic, lightweight launcher interface inspired by older PojavLauncher designs.
- Start with Minecraft Alpha versions, then progressively explore Infdev, Indev, Beta, and Release versions.
- Investigate and integrate the required game runtime and native components.
- Keep the project source available for community inspection and contributions.

## Status

**Early development.** The first Android app shell and nostalgic home screen are in place. The version picker currently contains the Alpha profile. Minecraft's game runtime, downloads, and actual launching are not implemented yet.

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

## Inspiration and acknowledgements

MailLauncher takes inspiration from PojavLauncher's approach to running Minecraft Java Edition on Android. PojavLauncher is a separate project with its own contributors, source code, and license.

If MailLauncher incorporates or modifies PojavLauncher code or other third-party components, their original copyright notices and license terms will be preserved. PojavLauncher is distributed under the **GNU LGPL v3.0**; consult its [license](https://github.com/PojavLauncherTeam/PojavLauncher/blob/v3_openjdk/LICENSE) and the licenses of every dependency before copying, modifying, or redistributing code.

## Contributing

Contributions, issue reports, and technical discussion are welcome. Please open an issue before making large changes so the scope can be discussed.

## Disclaimer

Minecraft is a trademark of Mojang Studios. This project is unofficial and is not associated with Mojang Studios or Microsoft.
