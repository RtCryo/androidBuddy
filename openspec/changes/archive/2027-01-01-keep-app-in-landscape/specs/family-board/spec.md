# Spec Delta

## MODIFIED Requirements

### Requirement: The app fills the screen
The app SHALL hide the system bars, show them for a moment after a swipe, and keep the focused input field visible above the on-screen keyboard. The app SHALL stay in landscape, either way up, whatever the rotation setting of the device. Turning the device SHALL NOT recreate the page.

#### Scenario: Last field of the editor
- **WHEN** a user focuses the notes field while the bars are hidden
- **THEN** the field is visible above the keyboard

#### Scenario: Tablet held upright
- **WHEN** a user turns the tablet upright
- **THEN** the app stays in landscape and keeps its page
