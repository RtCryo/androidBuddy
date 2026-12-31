# androidBuddy contributor instructions

This repository is the homeBuddy Android app. Write code, comments, documentation, specifications, and commit messages in English.

Read `docs/ARCHITECTURE.md`, the relevant OpenSpec capability, and the root homeBuddy contract `homebuddy-android` before changing how the app finds or trusts homeBuddy, which pages it shows, sign-in, or the microphone. Cross-service contracts and umbrella rollout plans belong in the root `openspec/`; app behavior belongs here.

Keep `docs/ARCHITECTURE.md` aligned with the code. Keep `docs/README.md` linked to current capabilities, implementation entry points, and archived changes. Validate changes with `openspec validate <name> --strict`.

The app's own screens follow the root [homeBuddy UI family contract](../openspec/specs/homebuddy-ui-family/spec.md). Never commit a certificate, signing key, or other file of an installation.

Run `./gradlew lint testDebugUnitTest assembleRelease` with the build inputs in `docs/ARCHITECTURE.md`; lint warnings fail the build. `scripts/install.ps1` must work under Windows PowerShell 5.1 and PowerShell 7.
