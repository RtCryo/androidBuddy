# androidBuddy

The homeBuddy Android app: a family board that shows homeBuddy's pages on a tablet. It is part of [homeBuddy](https://github.com/RtCryo/homeBuddy). It needs Android 8.0 or later. The tablet needs no DNS entry, no installed certificate, and no screen lock.

## Install on a tablet

Do this on the homeBuddy computer, after `homebuddy init` has run in the workspace.

1. Once, set up the build tools:
   - a JDK 25, with `JAVA_HOME` set;
   - the [Android command-line tools](https://developer.android.com/studio#command-line-tools-only), and with them the platform `android-37.2` and the build tools `37.0.0`;
   - `ANDROID_HOME` set to that SDK, or a file `local.properties` here with `sdk.dir=...`.

   Gradle and the libraries are downloaded by the first build, about 1 GB, to `GRADLE_USER_HOME` (by default in your user folder).
2. On the tablet, turn on the developer options and USB debugging, connect it by USB, and allow the computer.
3. Run, in Windows PowerShell 5.1 or PowerShell 7:

   ```powershell
   ./scripts/install.ps1
   ```

   The script asks for this computer's address in the home network and proposes one. Give the computer a fixed address in the router, so that it does not change. With several devices connected, choose one with `-Device`.
4. Open homeBuddy on the tablet and sign in.

Android refuses installations while free storage is low. On a full tablet, free some space first.

## The screen

While the tablet charges, its screen stays on. Left alone for as long as Android's screen timeout, it turns almost black; touch it to bring it back. Without power, Android turns the screen off as usual.

## Update

Check out the newest release and run `./scripts/install.ps1` again. Sign-in and an address entered on the tablet stay.

## Change the address

When the app cannot reach homeBuddy, its screen shows the address it uses and offers **Change address**.

## A new certificate authority

A renewed server certificate needs nothing on the tablet. After `homebuddy init` has made a new certificate authority, run `./scripts/install.ps1` again; until then the app says that it cannot verify homeBuddy.

## The signing key

The first installation creates `secrets/signing.p12` and its password in `secrets/signing.password`. Git ignores both. Copy them somewhere safe. Without them, a new build cannot replace the installed app: remove the app (`adb uninstall dev.homebuddy.app`), install again, and sign in once more.

## Add a product

A product must meet "Products shown in the app are ready for a board" in the root capability `homebuddy-android`. Add its subdomain to `products` in [`AddressRules.kt`](app/src/main/kotlin/dev/homebuddy/app/AddressRules.kt), and to `microphoneProducts` only if it embeds voice control. Extend the tests and release the app.

## Develop

The build needs the values of an installation:

```powershell
./gradlew lint testDebugUnitTest assembleDebug "-Phomebuddy.domain=homebuddy.home.arpa" "-Phomebuddy.address=192.168.1.20" "-Phomebuddy.ca=../secrets/tls/homebuddy-ca.crt"
```

See [the architecture](docs/ARCHITECTURE.md) and the [documentation index](docs/README.md).
