# Tasks

## 1. Spike

- [x] 1.1 Set up the Gradle project with its wrapper and pinned versions, and a throwaway app with the proxy, the built-in CA, and the microphone. Verify that it builds and installs on the tablet.
- [x] 1.2 With the owner on the tablet: open the calendar, sign in, and hold one conversation in each voice mode with an interruption and a review; compare opening, month change, week scrolling, and typing with the browser. Verify that the findings are recorded in this design and that the owner has agreed to continue.

## 2. Rules and connection

- [x] 2.1 Implement `AddressRules`, `HomeAddress`, and `ConnectProxy` with JVM tests for every row of the root address table, similar-looking names, accepted addresses, and refused proxy requests. Verify that `./gradlew test` passes.
- [x] 2.2 Implement the web view with the rules, microphone, trust configuration from the build inputs, sign-in storage, and the version. Verify on the tablet the scenarios of `app-pages` and of trust.

## 3. Board and failures

- [x] 3.1 Implement full screen, keyboard height, screen on while charging, rotation, start after boot, and recovery from a lost engine. Verify on the tablet the scenarios of `family-board`.
- [x] 3.2 Implement the error screen and the address screen with their brand and labels. Verify on the tablet: homeBuddy stopped, Wi-Fi off, a changed address.

## 4. Delivery

- [x] 4.1 Write `scripts/install.ps1`. Verify under both PowerShell versions: first install, update, missing CA, no device, two devices, and that `git status` shows no key or certificate.
- [x] 4.2 Add CI, pull-request title check, release-please, and Renovate. Verify that `ci` passes without any file of the installation.
- [x] 4.3 Write `README.md`, `docs/ARCHITECTURE.md`, and `docs/README.md`: structure, building, installing, updating, a new CA, a lost key, adding a product. Verify that all links resolve.

## 5. Completion

- [x] 5.1 Run `./gradlew lint test assembleRelease` and `openspec validate add-android-app --strict`. Verify that all pass.
- [x] 5.2 Archive the change, then open the pull request.
