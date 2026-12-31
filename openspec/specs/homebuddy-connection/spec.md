# homebuddy-connection Specification

## Purpose
How the app finds and trusts the homeBuddy computer. Implements the root capability [`homebuddy-android`](https://github.com/RtCryo/homeBuddy/blob/main/openspec/specs/homebuddy-android/spec.md).

## Requirements

### Requirement: A local proxy resolves homeBuddy's names
The app SHALL send requests for names under `HOMEBUDDY_DOMAIN`, and no others, through a proxy of its own on the loopback address. The proxy SHALL accept only `CONNECT` to a name under the domain and port 443, and SHALL connect it to the configured address. When the web engine lacks a feature that this needs, the app SHALL say so.

#### Scenario: Another target
- **WHEN** the proxy receives `GET`, a name outside the domain, a name that only ends in the same letters, or another port
- **THEN** it refuses and opens no connection

### Requirement: The address can be changed
The app SHALL start with the address given at build time and SHALL store an address entered later separately, so that an update does not replace it. It SHALL accept only a private IPv4 address written as four numbers.

#### Scenario: Incomplete or public address
- **WHEN** a user enters `192.168.1`, `192.168.1.300`, or `8.8.8.8`
- **THEN** the app explains what is expected and keeps the previous address

### Requirement: Only the installation's CA counts for homeBuddy
For the domain and its subdomains the app SHALL trust only the CA given at build time, for all other names only the system's CAs. It SHALL NOT use unencrypted connections and SHALL cancel every certificate error.

#### Scenario: Another CA
- **WHEN** the server presents a certificate of another CA
- **THEN** the app shows that it cannot verify homeBuddy, with no way to continue

### Requirement: The app says when it cannot open a page
Before the app itself loads a page, it SHALL check that homeBuddy answers with a certificate it trusts, so that no cached page hides a failure. When the main page cannot be opened, the app SHALL show its own screen with the reason, the address in use, "Try again", and "Change address", and SHALL try again every 10 seconds while the screen is visible. Failed requests of an open page SHALL be left to the page.

#### Scenario: Computer off
- **WHEN** the app starts while the homeBuddy computer is off and the computer starts later
- **THEN** the wanted page opens at most 30 seconds after homeBuddy answers
