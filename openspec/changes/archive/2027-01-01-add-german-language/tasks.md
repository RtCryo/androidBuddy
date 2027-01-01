# Tasks

## 1. Language

- [x] 1.1 Add the German strings and mark the names that are not translated. Verify with lint, which fails on a missing translation.
- [x] 1.2 Keep the language: accept `de` and `en`, default English. Verify in a JVM test.
- [x] 1.3 Take the language from calendarBuddy's pages and set the texts of the app's screen from it. Verify that the build and lint pass.
- [x] 1.4 Describe it in `docs/ARCHITECTURE.md` and `docs/README.md`, and the copy rule in `openspec/config.yaml`. Verify that the links work.

## 2. Check

- [x] 2.1 Run `./gradlew lint testDebugUnitTest assembleRelease`. Verify that it passes.
- [x] 2.2 With the owner's consent, install the app on the tablet and check the screen in German and English.
