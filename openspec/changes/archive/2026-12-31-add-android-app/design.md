# Design

## Context

The decisions that shape the app, their reasons, and the rejected alternatives are design decisions 1 to 10 of the root change [`add-homebuddy-android`](../../../../../openspec/changes/add-homebuddy-android/design.md). This document records only how this repository implements them, and the findings of the spike.

## Goals / Non-Goals

**Goals:** little code; every rule that can be wrong without a device (addresses, proxy, address input) tested on the JVM.

**Non-Goals:** phones, other vendors' tablets, and a bridge between pages and native code.

## Decisions

### 1. One Gradle module, plain Android

Kotlin, platform views, `androidx.webkit`, and JUnit for tests. `minSdk` 26, `compileSdk` 37, release builds shrunk with R8. Versions are pinned in `gradle/libs.versions.toml` and updated by Renovate.

### 2. Pure logic apart from Android

`AddressRules` (which URL opens where, who may use the microphone), `HomeAddress` (accepted IPv4 addresses), and `ConnectProxy` (only `CONNECT`, only the domain, only port 443) use no Android types, so that JVM tests cover them.

### 3. Installation values come from the build

Domain, initial address, and CA certificate are build inputs (Gradle properties). The build writes the network security configuration and the CA resource from them; neither is committed. CI passes a CA made in the run.

### 4. Lint is the style check

`./gradlew lint testDebugUnitTest assembleRelease` is the whole CI build; Android Lint warnings fail it. PSScriptAnalyzer checks the install script.

### 5. A check before every load the app starts

At start, at a retry, and after a crashed engine the app first asks for the start page through its proxy. Tested on the tablet: without the check, the web engine showed calendarBuddy from its cache although the server's certificate did not match the built-in CA, and the app's own screen never appeared.

## Spike findings

- **Installing (2026-12-31):** the spike (debug build, 1.3 MB) builds but the tablet refuses it for lack of space. Android counts its storage as low below 361 MB of free space, and 360 MB were free; about 340 MB of the used space were app caches. The app can only be installed or updated while free space stays above this limit by more than the app needs. Clearing all app caches (`adb shell pm trim-caches`) left 606 MB free, and the installation succeeded.
- **Android 8 calls:** the first start crashed because `getMainExecutor` needs API 28. Android Lint reports such calls (`NewApi`), so the build has to run lint. Lint also rejects a bare `onBackPressed` at `targetSdk` 37; the app has to register the back callback of Android 13 and keep `onBackPressed` for Android 8.
- **Address and trust (2026-12-31):** through the proxy and with the built-in CA, the app loaded calendarBuddy and reached authBuddy's sign-in page, without a DNS entry or an installed CA. Sign-in, voice, and speed followed.
- **With the owner on the tablet (2026-12-31):** signing in and conversations in both voice modes worked, and the app felt no slower than the browser. The owner agreed to continue. The root design's decisions 3, 4, 7, and 9 stay as they are.

## Risks / Trade-offs

The risks of the root design apply. In addition:

- [The spike code grows into the app unreviewed] → It is thrown away or rewritten under tests in the later tasks.

## Voice in the finished app

The owner spoke with the assistant in the finished app on the tablet and reported that both modes work. The server log of that day holds conversations in the composed mode (turns, tool calls, confirmations); the all-in-one mode was last seen working in the spike build. Two composed-mode conversations after about an hour of rest ended with "too slow" on the first phrase and worked when repeated; this comes from the speech service on the computer, not from the app.
