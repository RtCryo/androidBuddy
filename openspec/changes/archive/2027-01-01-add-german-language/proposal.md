# Proposal

## Why

The family uses homeBuddy in German, but the app's own screens, shown when homeBuddy cannot be opened, are English only. Root contract: [`add-german-language`](../../../../../openspec/changes/add-german-language/proposal.md).

## What Changes

- The app's own screens exist in English and German.
- The app takes the language from calendarBuddy's pages and keeps it, so the calendar's setting switches both. It has no switch of its own.

## Capabilities

### Modified Capabilities

- `family-board`: the language of the app's own screens.

## Impact

Strings, the failure screen, the web view setup, and one stored value. No new dependency or permission.
