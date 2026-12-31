# app-pages Specification

## Purpose
Which pages the app shows and what they may use. Implements the root capability [`homebuddy-android`](https://github.com/RtCryo/homeBuddy/blob/main/openspec/specs/homebuddy-android/spec.md).

## Requirements

### Requirement: One rule decides about every address
The app SHALL start at `https://calendar.<HOMEBUDDY_DOMAIN>/`. For every navigation and new window it SHALL open `https` addresses on `calendar.`, `auth.`, and `voice.` under the domain in its one view, SHALL pass other `https` addresses to the device's browser only after a tap of the user, and SHALL ignore everything else. Back SHALL return to the page before. File and content access, and debugging in release builds, SHALL be off.

#### Scenario: Similar name
- **WHEN** a page leads to `calendar.<HOMEBUDDY_DOMAIN>.example.com` or `evil-calendar.<HOMEBUDDY_DOMAIN>`
- **THEN** the app does not show it

### Requirement: Only calendarBuddy may use the microphone
The app SHALL grant a page's request only for audio and only when its origin is `https://calendar.<HOMEBUDDY_DOMAIN>`, after Android's permission was given. Leaving the app or turning the screen off SHALL pause the page.

#### Scenario: Voice settings ask
- **WHEN** a page of `voice.` asks for the microphone
- **THEN** the app refuses

### Requirement: The sign-in belongs to the app
The app SHALL keep cookies and storage in its own web profile, SHALL write cookies to disk after each finished page and when it goes to the background, SHALL NOT be backed up, and SHALL NOT log addresses with their query, tokens, or cookies.

#### Scenario: Restart
- **WHEN** a signed-in tablet restarts
- **THEN** the calendar opens without a sign-in form
