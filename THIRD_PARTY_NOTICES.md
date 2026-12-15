# Third-party notices

MailLauncher is an independent project. The components below are downloaded or used separately; they are not all bundled into the APK.

## Java 8 Android ARM64 runtime

- Project: [AngelAuraMC/android-openjdk-build](https://github.com/AngelAuraMC/angelauramc-openjdk-build)
- Release: [download_jre8](https://github.com/AngelAuraMC/angelauramc-openjdk-build/releases/tag/download_jre8)
- Asset: `jre8-android-arm64.tar.xz`
- Published size: `28,026,736` bytes
- SHA-256: `9a59124d9791957d55c68be664ab76831f336cf2e1e1cd4414220c6fdbf0e06d`

The runtime is downloaded directly from the upstream release when the user requests installation. MailLauncher does not redistribute the runtime archive in its APK or source repository. Review the upstream repository and runtime license before redistributing any runtime files.

## Archive libraries

- [Apache Commons Compress](https://commons.apache.org/proper/commons-compress/): Apache License 2.0.
- [XZ for Java](https://tukaani.org/xz/java.html): see the license included with the upstream XZ for Java project.

These libraries are dependencies used by MailLauncher to unpack the downloaded `.tar.xz` runtime archive.

## Project inspiration

- [PojavLauncher](https://github.com/PojavLauncherTeam/PojavLauncher): GNU LGPL v3.0.
- [Amethyst-Android](https://github.com/AngelAuraMC/Amethyst-Android): GNU LGPL v3.0.

MailLauncher is not an official build of, and is not affiliated with, either project. Inspiration does not mean that their source code is copied into MailLauncher.
