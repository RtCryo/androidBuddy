# Proposal

## Why

The family board hangs in landscape. Turning the tablet by accident changed the layout.

## What Changes

- The app always shows its pages in landscape, either way up.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `family-board`: the app stays in landscape.

## Impact

`AndroidManifest.xml` only. Android 16 and later ignore a fixed orientation on large screens; the family's tablet runs Android 8. Part of the root change [`improve-calendar-on-tablet`](https://github.com/RtCryo/homeBuddy/blob/main/openspec/changes/improve-calendar-on-tablet/proposal.md), which changes the shared contract `homebuddy-android`.
