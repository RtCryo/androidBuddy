# Proposal

## Why

The family's tablet shows homeBuddy in a browser that needs a hidden flag and a file written over adb, shows its own controls, lets the screen turn off, and does not come back after a restart. The root change [`add-homebuddy-android`](../../../../../openspec/changes/add-homebuddy-android/proposal.md) replaces this with an app of our own and defines the contract [`homebuddy-android`](../../../../../openspec/changes/add-homebuddy-android/specs/homebuddy-android/spec.md). This change builds that app.

## What Changes

- A new Android app "homeBuddy" that shows calendarBuddy's pages in the device's web engine.
- It reaches homeBuddy without DNS and trusts the installation's CA for homeBuddy's names only.
- It behaves as a family board: full screen, on while charging, back after a restart, and recovering by itself.
- A script builds it on the homeBuddy computer and installs it over adb. CI checks it; releases carry notes only.

## Capabilities

### New Capabilities

- `homebuddy-connection`: how the app finds and trusts the homeBuddy computer and reports that it cannot.
- `app-pages`: which addresses the app opens, sign-in storage, and the microphone.
- `family-board`: behavior of the screen and of the app on the tablet.
- `app-delivery`: building, installing, checking, and releasing the app.

### Modified Capabilities

None.

## Impact

- This repository: everything.
- Other services: none. calendarBuddy's [`refresh-open-calendar`](../../../../../calendarBuddy/openspec/changes/archive/2026-12-31-refresh-open-calendar/proposal.md) is independent of this change.
- The homeBuddy computer needs the Android SDK; the tablet needs about 10 MB.
