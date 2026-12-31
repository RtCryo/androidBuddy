# app-delivery Specification

## Purpose
How the app is built, installed, checked, and released. Implements `homebuddy-delivery` as changed by the root change [`add-homebuddy-android`](https://github.com/RtCryo/homeBuddy/blob/main/openspec/specs/homebuddy-delivery/spec.md).

## Requirements

### Requirement: One script builds and installs
`scripts/install.ps1` SHALL run under Windows PowerShell 5.1 and PowerShell 7. It SHALL read the domain from the root `.env` and the CA from `secrets/tls/homebuddy-ca.crt`, take the computer's home network address as a parameter or propose it, build the release variant, and install it with `adb install -r`. It SHALL stop with an explanation without the CA, without a device, and with several devices and none chosen.

#### Scenario: CA missing
- **WHEN** the script runs before `homebuddy init`
- **THEN** it says that `homebuddy init` has to run first and installs nothing

### Requirement: The signing key stays on the computer
The script SHALL create the signing key once in `secrets/`, which Git ignores, and SHALL reuse it, so that an update keeps the app's data.

#### Scenario: Update
- **WHEN** a newer version is installed over the app
- **THEN** the user is still signed in and the entered address is unchanged

### Requirement: CI and releases follow homeBuddy delivery
CI SHALL lint, test, and build the app with a CA made in the run, validate OpenSpec, and report `ci`. Releases SHALL be made with release-please and SHALL publish no image and no installable file. Android's app settings SHALL show the version.

#### Scenario: Release
- **WHEN** the release pull request is merged
- **THEN** a tag and a GitHub Release with notes exist, without attached files
