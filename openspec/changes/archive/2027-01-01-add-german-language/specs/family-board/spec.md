# Spec Delta

## MODIFIED Requirements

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
