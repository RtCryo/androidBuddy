# family-board Specification

## Purpose
How the app behaves on the tablet. Implements the root capability [`homebuddy-android`](https://github.com/RtCryo/homeBuddy/blob/main/openspec/specs/homebuddy-android/spec.md).

## Requirements

### Requirement: The app fills the screen
The app SHALL hide the system bars, show them for a moment after a swipe, and keep the focused input field visible above the on-screen keyboard. The app SHALL stay in landscape, either way up, whatever the rotation setting of the device. Turning the device SHALL NOT recreate the page.

#### Scenario: Last field of the editor
- **WHEN** a user focuses the notes field while the bars are hidden
- **THEN** the field is visible above the keyboard

#### Scenario: Tablet held upright
- **WHEN** a user turns the tablet upright
- **THEN** the app stays in landscape and keeps its page

### Requirement: The screen stays on while charging
While visible, the app SHALL keep the screen on exactly while Android reports a power source.

#### Scenario: Unplugged
- **WHEN** the cable is pulled
- **THEN** the screen turns off after Android's own timeout

### Requirement: An unused charging board is dark
While it is visible and charging, the app SHALL darken its screen after Android's screen timeout, but at least one minute, without a touch or key. The gesture that wakes it SHALL NOT reach the page. While the microphone records, the app SHALL NOT darken.

#### Scenario: Waking
- **WHEN** a user taps the darkened screen on a button
- **THEN** the screen is bright again and nothing was pressed

### Requirement: The app returns after a restart and a lost engine
On Android 8 the app SHALL open after the device has started. It SHALL NOT bring itself to the front at any other time. When the web engine's process ends, it SHALL open the calendar in a new view.

#### Scenario: Restart of the tablet
- **WHEN** the tablet restarts and nobody touches it
- **THEN** the calendar is shown

### Requirement: The app's own screens belong to homeBuddy
The app SHALL be named homeBuddy. Its own screens SHALL be in English or German as the root capability [`homebuddy-android`](https://github.com/RtCryo/homeBuddy/blob/main/openspec/specs/homebuddy-android/spec.md) says, use the homeBuddy brand and the slate palette of `homebuddy-ui-family`, and have touch targets of at least 48 dp with names for assistive technology. Only calendarBuddy's pages SHALL set this language.

#### Scenario: Error screen
- **WHEN** homeBuddy cannot be reached
- **THEN** the screen shows the brand, the reason, and both actions

#### Scenario: German device, new installation
- **WHEN** the device is set to German and the calendar has not been shown yet
- **THEN** the screen is English

#### Scenario: Sign-in page
- **WHEN** the calendar was shown in German and the user is led to the sign-in page, which is English
- **THEN** the app's screens stay German
