# Architecture

One Android activity with one web view that shows the pages the products serve. The app has no calendar functions and calls no product API. The contract with the services is the root capability [`homebuddy-android`](https://github.com/RtCryo/homeBuddy/tree/main/openspec/specs/homebuddy-android).

## Parts

All code is in `app/src/main/kotlin/dev/homebuddy/app/`.

| File | Task |
|---|---|
| `MainActivity` | Web view, microphone, full screen, keyboard, screen on while charging, recovery of the web engine |
| `Dimmer` | Darkens an unused charging board and wakes it by touch |
| `AddressRules` | Which addresses open in the app, in the browser, or not at all, and which pages may use the microphone |
| `ConnectProxy` | Proxy on the loopback address that connects homeBuddy's names to the homeBuddy computer |
| `HomeAddress`, `AddressStore` | The computer's address: what is accepted, and what was entered |
| `FailureScreen` | The app's own screen when homeBuddy cannot be opened, and the check for it |
| `Language`, `LanguageStore`, `PageLanguage` | The language of that screen: what the calendar's pages report, and the last value |
| `BootReceiver` | Opens the app after a restart (Android 8) |

`AddressRules`, `HomeAddress`, `Language`, and `ConnectProxy` use no Android types and are tested on the JVM (`app/src/test/`).

## Language

The app's own screen is in English or German. A script that the web engine runs in pages of `https://calendar.<HOMEBUDDY_DOMAIN>` only sends their `<html lang>` to the app, at load and at every change. The app keeps the last value, English at first, and sets the screen's texts from it, not from the device's language.

## Name resolution and trust

The web engine sends requests for `*.<HOMEBUDDY_DOMAIN>`, and no others, to the proxy. The proxy accepts only `CONNECT` to such a name on port 443 and passes bytes on to the configured address, so TLS stays between the web engine and Traefik.

The build writes the installation's CA certificate and a network security configuration into generated resources: that CA alone counts for the domain, the system's CAs for every other name, and unencrypted traffic is off. Certificate errors are cancelled.

Before the app loads a page itself (start, retry, after a crashed engine), it asks for the start page through the same proxy and trust. Without this the web engine would show a cached page while homeBuddy is off or cannot be verified.

## Build inputs

| Gradle property | Meaning |
|---|---|
| `homebuddy.domain` | `HOMEBUDDY_DOMAIN` of the installation |
| `homebuddy.address` | Initial address of the homeBuddy computer |
| `homebuddy.ca` | Path of the CA certificate |
| `homebuddy.keystore`, `homebuddy.keystorePassword` | Signing key; without them the release build is unsigned |

`scripts/install.ps1` sets them from the workspace. CI uses a CA made in the run. The version is in `version.txt`, which release-please updates.

## Data on the device

Cookies and page storage are in the web view's own profile; the entered address and the language are in the app's preferences. Backups are off. Release builds keep the pages' console lines out of the device log and do not allow debugging the web view.
