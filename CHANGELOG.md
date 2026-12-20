# Changelog

## [19.16.0](https://github.com/luciqai/luciq-reactnative-sdk/compare/v19.15.0...v19.16.0)

### Added

- **Repro steps mode**: Add `Luciq.setReproStepsMode(mode)` to set one repro steps mode for all reports: bugs, crashes and Session Replay. `ReproStepsMode.enabled` captures screenshots for crash reports too. To set it at launch, pass `reproStepsMode` to `Luciq.init`, or call `RNLuciq.Builder.setReproStepsMode(mode)` when initializing natively on Android.

- **Initial locale**: Add the `locale` option to `Luciq.init`, and `RNLuciq.Builder.setLocale(locale)` for native initialization on Android, to start the SDK in a given locale instead of the device's locale.

- `BugReporting.show()` can now be called without a report type to open the bug reporting prompt. It replaces `Luciq.show()`.

- Add `Luciq.setLuciqLogsEnabled(isEnabled)` to turn Luciq logs on or off for Session Replay and every other report. iOS only, it has no effect on Android.

### Changed

- Bump Luciq iOS SDK to v19.16.0. [See release notes](https://github.com/luciqai/luciq-ios-sdk/releases/tag/19.16.0).

- Bump Luciq Android SDK to v19.18.0. [See release notes](https://github.com/luciqai/luciq-android-sdk/releases/tag/v19.18.0).

- The welcome message is now disabled by default. Apps that set a welcome message mode are not affected.

- On iOS, `Luciq.setReproStepsConfig` now sets one mode for all reports through the native `setReproStepsMode`, since the iOS SDK keeps one repro steps setting for every report. The mode is `all` if set, otherwise the first of `bug`, `sessionReplay` and `crash` that is set, otherwise `ReproStepsMode.enabled`. Defaults for types you don't set no longer turn screenshots off, and screenshots can be turned back on after being turned off.

- **Breaking (iOS)**: `ReproStepsMode.enabled`, whether passed to `Luciq.setReproStepsConfig` or `Luciq.setReproStepsMode`, now captures screenshots for crash reports too, so crash reports can include screenshots of sensitive screens. Use `ReproStepsMode.enabledWithNoScreenshots` to keep steps without screenshots. Android is unchanged.

### Deprecated

- Deprecate `Luciq.show`. Use `BugReporting.show()` instead.

- Deprecate `Luciq.setReproStepsConfig`, `Luciq.setTrackUserSteps` and `SessionReplay.setUserStepsEnabled`. Use `Luciq.setReproStepsMode` instead. On iOS, `setReproStepsConfig` applies one mode to all report types.

- Deprecate `SessionReplay.setNetworkLogsEnabled`. Use `NetworkLogger.setEnabled` to turn network logs off for all reports.

- Deprecate `SessionReplay.setLuciqLogsEnabled`. Use `Luciq.setLuciqLogsEnabled` on iOS; there is no replacement on Android.

- Deprecate `SessionReplay.setSyncCallback` with no replacement. On iOS, the callback may not be called.

- Deprecate `Luciq.showWelcomeMessage` and `Luciq.setWelcomeMessageMode` with no replacement.

- Deprecate `Luciq.getUserAttribute` and `Luciq.getAllUserAttributes` with no replacement. Keep your own copy of the values you pass to `Luciq.setUserAttribute`.

- Deprecate `BugReporting.addUserConsent` and `Luciq.setLCQLogPrintsToConsole` with no replacement.

## [19.15.0](https://github.com/luciqai/luciq-reactnative-sdk/compare/v19.13.0...v19.15.0)

### Added

- **Custom reports**: Add `BugReporting.submitReport(report)` to submit a bug, feedback or question collected by your own UI without showing the SDK's form. It resolves with a `CustomReportResult` (`queued`, `notSent` with a `NotSentReason`, or `invalid` with every `FieldError` at once) and rejects, with code `LCQ_INVALID_ARGUMENT`, only for malformed input. Custom reports are turned on for your app by the server: until then every report resolves `notSent` with `unavailable` and `getReportConfiguration` resolves `null`. A report's `screenshot` can be the current screen (`'currentScreen'`) or an image of your own (`ReportScreenshot.fromImage(uri)`, not masked). Files added with `Luciq.addFileAttachment` are sent with these reports. `Luciq.onReportSubmitHandler` still runs for these reports; the invoke and dismiss handlers do not. ([#78](https://github.com/luciqai/luciq-reactnative-sdk/pull/78))

- **Report configuration**: Add `BugReporting.getReportConfiguration(type)`, which resolves the categories of a report type (identifiers, titles, fields with their keys and options, and whether a category is a leaf) and the requirements `submitReport` enforces (email, comment length, consents, extended fields and screenshot), or `null` when custom reports aren't turned on for your app, or Bug Reporting or the report type isn't available. ([#78](https://github.com/luciqai/luciq-reactnative-sdk/pull/78))

- **Report categories scope**: Add `BugReporting.setReportCategoriesScope(identifiers)` to limit the report categories users see to the given dashboard identifiers; pass `null` or `[]` to show all categories again. Call it after `Luciq.init`: calls made before that, or while the SDK is disabled, are ignored. ([#78](https://github.com/luciqai/luciq-reactnative-sdk/pull/78))

### Changed

- Bump Luciq iOS SDK to v19.15.0 ([#78](https://github.com/luciqai/luciq-reactnative-sdk/pull/78)). [See release notes](https://github.com/luciqai/luciq-ios-sdk/releases/tag/19.15.0). This version is not on CocoaPods trunk: add `require_relative '../node_modules/@luciq/react-native/ios/native'` at the top of your `ios/Podfile` and `use_luciq!` inside your app target, then run `pod install`. Swift Package Manager users need no change.

- Bump Luciq Android SDK to v19.17.0 ([#78](https://github.com/luciqai/luciq-reactnative-sdk/pull/78)). [See release notes](https://github.com/luciqai/luciq-android-sdk/releases/tag/v19.17.0).

### Fixed

- Fix `Luciq.onReportSubmitHandler` never being called on Android: the native module sent the event under a different name than the one the JS handler listens to. ([#78](https://github.com/luciqai/luciq-reactnative-sdk/pull/78))

- Fix Android source map upload failing on Gradle 9

## [19.13.0](https://github.com/luciqai/luciq-reactnative-sdk/compare/v19.10.1...v19.13.0)

### Changed

- Bump Luciq iOS SDK to v19.13.0. [See release notes](https://github.com/luciqai/luciq-ios-sdk/releases/tag/19.13.0).

- Bump Luciq Android SDK to v19.15.0. [See release notes](https://github.com/luciqai/luciq-android-sdk/releases/tag/v19.15.0).

- On iOS, `Luciq.onReportSubmitHandler` now uses the native `onBeforeSendingEventHandler` instead of the deprecated `willSendReportHandler`. The SDK holds the report until the handler returns. On iOS, the `Report` passed to the handler no longer contains the report's existing tags, logs, user attributes, or file attachments, and `Report.appendConsoleLog` and `Report.logDebug`/`logVerbose`/`logInfo`/`logWarn`/`logError` have no effect. `appendTag`, `setUserAttribute`, `addFileAttachmentWithUrl`, and `addFileAttachmentWithData` are still supported and now use the provided `fileName` on iOS.

### Fixed

- The SDK-generated W3C `traceparent` header is now included in the request headers of network logs sent to Session Replay and bug reports. Previously the header was injected into the request but omitted from the logged copy, so only APM carried the trace ID.

### Deprecated

- Deprecate `BugReporting.setAutoScreenRecordingEnabled` and `BugReporting.setAutoScreenRecordingDurationIOS`. Auto screen recording is scheduled for removal; use manual screen recording via the `screenRecording` attachment type in `BugReporting.setEnabledAttachmentTypes` instead.

- Deprecate `BugReporting.setViewHierarchyEnabled`. View hierarchy capture is discontinued and the API has no effect on iOS.

- Deprecate `Luciq.getTags`. Use `Luciq.appendTags` to add tags.

- Deprecate `Luciq.clearLogs` with no replacement.

## [19.10.1](https://github.com/luciqai/luciq-reactnative-sdk/compare/v19.10.1...v19.9.3)

### Added

- Add support for React Native's new architecture (TurboModules) while maintaining backward compatibility with the old bridge architecture. ([#44](https://github.com/luciqai/luciq-reactnative-sdk/pull/44))

- **Redux state tracking**: Add `createLuciqReduxMiddleware(options?)`, a Redux middleware that records each dispatch as an APM custom span and a breadcrumb carrying the action type and the serialized payload size. Only the payload byte size is captured, never its contents. Async thunks are measured until their Promise settles, non-trackable actions pass through untouched, and the middleware never throws into the dispatch chain. Configurable via `LuciqReduxMiddlewareOptions` (`namePrefix`, `spans`, `breadcrumbs`, `trackAsyncThunks`, `actionFilter`). ([#66](https://github.com/luciqai/luciq-reactnative-sdk/pull/66))

- **Error boundary**: Add the `LuciqErrorBoundary` component, which catches React render errors, reports them as non-fatals through `CrashReporting.reportError`, and attaches the React component stack to the report. Supports a custom `FallbackComponent`, an `onError` callback, `resetError` recovery, and optionally invoking the bug reporting UI via `showBugReporting`. ([#57](https://github.com/luciqai/luciq-reactnative-sdk/pull/57))

- Add support for Gradle 9.

### Changed

- Bump Luciq Android SDK to v19.10.1 ([#44](https://github.com/luciqai/luciq-reactnative-sdk/pull/44)). [See release notes](https://github.com/luciqai/luciq-android-sdk/releases/tag/v19.10.1).

### Fixed

- Handler-based setters now replace the previously registered handler instead of stacking an additional one that also fires. Affects `BugReporting.onInvokeHandler`, `BugReporting.onSDKDismissedHandler`, `BugReporting.setDidSelectPromptOptionHandler`, `Luciq.onReportSubmitHandler`, `Replies.setOnNewReplyReceivedHandler`, `Surveys.setOnShowHandler`, and `Surveys.setOnDismissHandler`. ([#44](https://github.com/luciqai/luciq-reactnative-sdk/pull/44))

- Passing `null` to the handler-based setters listed above once again unregisters the handler, tearing down both the JS listener and the underlying native handler. ([#44](https://github.com/luciqai/luciq-reactnative-sdk/pull/44))

## [19.9.3](https://github.com/luciqai/luciq-reactnative-sdk/compare/v19.19.3...v19.8.0)

### Added

- Add support for logging user events with key-value parameters using `UserEventParam`. ([#64](https://github.com/luciqai/luciq-reactnative-sdk/pull/64))

- Add support for Swift-Package-Manager (SPM) ([#59](https://github.com/luciqai/luciq-reactnative-sdk/pull/59))

### Changed

- Bump Luciq iOS SDK to v19.9.3 ([#67](https://github.com/luciqai/luciq-reactnative-sdk/pull/67)). [See release notes](https://github.com/luciqai/luciq-ios-sdk/releases/tag/19.9.3).

- Bump Luciq Android SDK to v19.10.0 ([#67](https://github.com/luciqai/luciq-reactnative-sdk/pull/67)). [See release notes](https://github.com/luciqai/luciq-android-sdk/releases/tag/v19.10.0).

## [19.8.0](https://github.com/luciqai/luciq-reactnative-sdk/compare/v19.8.0...19.7.0)

### Added

- Enhance Lucia debug logging across all modules and hot paths while ensuring user privacy is maintained through data masking.

### Changed

- Bump Luciq iOS SDK to v19.8.1 ([#59](https://github.com/luciqai/luciq-reactnative-sdk/pull/59)). [See release notes](https://github.com/luciqai/luciq-ios-sdk/releases/tag/19.8.1).

- Bump Luciq Android SDK to v19.8.0 ([#59](https://github.com/luciqai/luciq-reactnative-sdk/pull/59)). [See release notes](https://github.com/luciqai/luciq-android-sdk/releases/tag/v19.8.0).

## [19.7.0](https://github.com/luciqai/luciq-reactnative-sdk/compare/v19.7.0...19.6.0)

### Fixed

- Fix NetworkLogger late initialization on Android.

### Changed

- Bump Luciq iOS SDK to v19.7.0 ([#54](https://github.com/luciqai/luciq-reactnative-sdk/pull/49)). [See release notes](https://github.com/luciqai/luciq-ios-sdk/releases/tag/19.7.0).

- Bump Luciq Android SDK to v19.7.0 ([#54](https://github.com/luciqai/luciq-reactnative-sdk/pull/49)). [See release notes](https://github.com/luciqai/luciq-android-sdk/releases/tag/v19.7.0).

## [19.6.0](https://github.com/luciqai/luciq-reactnative-sdk/compare/v19.6.0...19.4.0)

### Added

- Add support for Screen Loading with react-navigation integration and manual reporting API.

### Changed

- Bump Luciq iOS SDK to v19.6.1 ([#49](https://github.com/luciqai/luciq-reactnative-sdk/pull/49)). [See release notes](https://github.com/luciqai/luciq-ios-sdk/releases/tag/19.6.1).

- Bump Luciq Android SDK to v19.6.0 ([#49](https://github.com/luciqai/luciq-reactnative-sdk/pull/49)). [See release notes](https://github.com/luciqai/luciq-android-sdk/releases/tag/v19.6.0).

## [19.4.0](https://github.com/luciqai/luciq-reactnative-sdk/compare/v19.4.0...19.3.0)

### Added

- **WebView Monitoring**: Added comprehensive WebView monitoring to capture performance metrics, user interactions, and network requests from WebView components.
  - `Luciq.setWebViewMonitoringEnabled(boolean)` - Enable/disable master WebView monitoring
  - `Luciq.setWebViewUserInteractionsTrackingEnabled(boolean)` - Enable/disable user interaction tracking in WebViews
  - `Luciq.setWebViewNetworkTrackingEnabled(boolean`) - Enable/disable network logging from WebViews

### Changed

- Bump Luciq iOS SDK to v19.5.1 ([#42](https://github.com/luciqai/luciq-reactnative-sdk/pull/42)). [See release notes](https://github.com/luciqai/Luciq-iOS-sdk/releases/tag/19.5.1).

- Bump Luciq Android SDK to v19.4.0 ([#42](https://github.com/luciqai/luciq-reactnative-sdk/pull/42)). [See release notes](https://github.com/luciqai/Luciq-Android-sdk/releases/tag/v19.4.0).

## [19.3.0](https://github.com/luciqai/luciq-reactnative-sdk/compare/v19.3.0...19.2.1)

### Added

- **Custom Spans**: New feature to manually instrument code paths for performance tracking
  - `APM.startCustomSpan(name)` - Start a custom span and return a span object
  - `CustomSpan.end()` - End the span and report to SDK
  - `APM.addCompletedCustomSpan(name, startDate, endDate)` - Record a pre-completed span
  - Support for up to 100 concurrent spans
  - Comprehensive validation (name length, empty checks, timestamp validation)
  - Feature flag support to enable/disable custom spans

### Changed

- Bump Luciq iOS SDK to v19.5.0 ([#37](https://github.com/luciqai/luciq-reactnative-sdk/pull/37)). [See release notes](https://github.com/luciqai/Luciq-iOS-sdk/releases/tag/19.5.0).

- Bump Luciq Android SDK to v19.3.0 ([#37](https://github.com/luciqai/luciq-reactnative-sdk/pull/37)). [See release notes](https://github.com/luciqai/Luciq-Android-sdk/releases/tag/v19.4.0).

## [19.2.2](https://github.com/luciqai/luciq-reactnative-sdk/compare/v19.2.2...19.2.1)

### Changed

- Bump Luciq iOS SDK to v19.4.1 ([#34](https://github.com/luciqai/luciq-reactnative-sdk/pull/34)). [See release notes](https://github.com/luciqai/Luciq-iOS-sdk/releases/tag/19.4.1).

- Bump Luciq Android SDK to v19.2.2 ([#34](https://github.com/luciqai/luciq-reactnative-sdk/pull/34)). [See release notes](https://github.com/luciqai/Luciq-Android-sdk/releases/tag/v19.2.2).

## [19.2.1](https://github.com/luciqai/luciq-reactnative-sdk/compare/v19.2.1...19.1.0)

### Added

- Add support for handling aborted and canceled Axios network requests. ([#36](https://github.com/luciqai/luciq-reactnative-sdk/pull/36))

- Add new UserConsentActionType - noAutomaticBugGrouping. ([#20](https://github.com/luciqai/luciq-reactnative-sdk/pull/20))

### Changed

- Bump Luciq iOS SDK to v19.4.0 ([#29](https://github.com/luciqai/luciq-reactnative-sdk/pull/29)). [See release notes](https://github.com/luciqai/Luciq-iOS-sdk/releases/tag/19.4.0).

- Bump Luciq Android SDK to v19.2.1 ([#29](https://github.com/luciqai/luciq-reactnative-sdk/pull/29)). [See release notes](https://github.com/luciqai/Luciq-Android-sdk/releases/tag/v19.2.1).

### Fixed

- Running Expo Plugin on ios [#31](https://github.com/luciqai/luciq-reactnative-sdk/pull/31))

## [19.1.0](https://github.com/luciqai/luciq-reactnative-sdk/compare/v19.1.0...19.0.0)

### Added

- Add support session replay Video-Like. ([#19](https://github.com/luciqai/luciq-reactnative-sdk/pull/19))

### Changed

- Bump Luciq iOS SDK to v19.3.0 ([#22](https://github.com/luciqai/luciq-reactnative-sdk/pull/22)). [See release notes](https://github.com/luciqai/Luciq-iOS-sdk/releases/tag/19.3.0).

- Bump Luciq Android SDK to v19.1.0 ([#22](https://github.com/luciqai/luciq-reactnative-sdk/pull/22)). [See release notes](https://github.com/luciqai/Luciq-Android-sdk/releases/tag/v19.1.0).

## [19.0.0](https://github.com/luciqai/luciq-reactnative-sdk/compare/v19.0.0...dev)

### Added

- Add support for Screen Rendering ([#4](https://github.com/luciqai/luciq-reactnative-sdk/pull/4)).

### Changed

- Bump Luciq iOS SDK to v19.2.0 ([#4](https://github.com/luciqai/luciq-reactnative-sdk/pull/4)). [See release notes](https://github.com/luciqai/Luciq-iOS-sdk/releases/tag/19.2.0).

- Bump Luciq Android SDK to v19.0.0 ([#4](https://github.com/luciqai/luciq-reactnative-sdk/pull/4)). [See release notes](https://github.com/luciqai/Luciq-Android-sdk/releases/tag/v19.0.0).

## [18.2.0](https://github.com/luciqai/luciq-reactnative-sdk/compare/v18.2.0...18.0.1)

### Changed

- Bump Luciq iOS SDK to v18.2.0 ([#11](https://github.com/luciqai/luciq-reactnative-sdk/pull/11)). [See release notes](https://github.com/luciqai/Luciq-iOS-sdk/releases/tag/18.2.0).

- Bump Luciq Android SDK to v18.1.0 ([#11](https://github.com/luciqai/luciq-reactnative-sdk/pull/11)). [See release notes](https://github.com/luciqai/Luciq-Android-sdk/releases/tag/v19.1.0).

### Added

- Replace jcenter with mavencentral. ([#10](https://github.com/luciqai/luciq-reactnative-sdk/pull/10))

## [18.0.1] (https://github.com/luciqai/luciq-reactnative-sdk/compare/v18.0.1...18.0.0) (October 27, 2025)

### Added

- Add support for proactive bug-reporting ([#2](https://github.com/luciqai/luciq-reactnative-sdk/pull/2))
-
- Add support for chaining errors. ([#3](https://github.com/luciqai/luciq-reactnative-sdk/pull/3))

### Changed

- Bump Luciq iOS SDK to v18.0.1 ([#6](https://github.com/luciqai/luciq-reactnative-sdk/pull/7)). [See release notes](https://github.com/luciqai/Luciq-iOS-sdk/releases/tag/18.0.1).

- Bump Luciq Android SDK to v18.0.1 ([#6](https://github.com/luciqai/luciq-reactnative-sdk/pull/7)). [See release notes](https://github.com/luciqai/Luciq-Android-sdk/releases/tag/v18.0.1).

### Fixed

- guard GraphQL network parsing that caused a crash. ([#5](https://github.com/luciqai/luciq-reactnative-sdk/pull/5))

## [18.0.0](https://github.com/luciqai/luciq-reactnative-sdk/compare/v18.0.0...dev) (September 24, 2025)

- SDK rebranded from Instabug to Luciq.
