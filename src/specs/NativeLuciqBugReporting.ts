import type { TurboModule } from 'react-native';
import { TurboModuleRegistry } from 'react-native';
import type { UnsafeObject } from 'react-native/Libraries/Types/CodegenTypes';

export interface Spec extends TurboModule {
  setEnabled(isEnabled: boolean): void;
  show(type: string, options: Array<string>): void;
  showPrompt(): void;

  setInvocationEvents(events: Array<string>): void;
  setOptions(options: Array<string>): void;
  setExtendedBugReportMode(mode: string): void;
  setReportTypes(types: Array<string>): void;
  setDisclaimerText(text: string): void;
  setCommentMinimumCharacterCount(limit: number, reportTypes: Array<string>): void;
  setFloatingButtonEdge(edge: string, offset: number): void;
  setVideoRecordingFloatingButtonPosition(buttonPosition: string): void;
  setEnabledAttachmentTypes(
    screenshot: boolean,
    extraScreenshot: boolean,
    galleryImage: boolean,
    screenRecording: boolean,
  ): void;

  setAutoScreenRecordingEnabled(isEnabled: boolean): void;
  setAutoScreenRecordingDuration(maxDuration: number): void;
  setViewHierarchyEnabled(isEnabled: boolean): void;

  setShakingThresholdForiPhone(threshold: number): void;
  setShakingThresholdForiPad(threshold: number): void;
  setShakingThresholdForAndroid(threshold: number): void;

  setOnInvokeHandler(): void;
  unsetOnInvokeHandler(): void;
  setDidSelectPromptOptionHandler(): void;
  unsetDidSelectPromptOptionHandler(): void;
  setOnSDKDismissedHandler(): void;
  unsetOnSDKDismissedHandler(): void;

  addUserConsent(
    key: string,
    description: string,
    mandatory: boolean,
    checked: boolean,
    actionType: string | null,
  ): void;

  setProactiveReportingConfigurations(
    enabled: boolean,
    gapBetweenModals: number,
    modalDelayAfterDetection: number,
  ): void;

  // Custom reports (categories scope, report configuration, headless submit) //
  setReportCategoriesScope(identifiers: Array<string> | null): void;
  getReportConfiguration(reportType: string): Promise<UnsafeObject | null>;
  submitReport(reportType: string, report: UnsafeObject): Promise<UnsafeObject>;

  addListener(eventName: string): void;
  removeListeners(count: number): void;
}

export default TurboModuleRegistry.get<Spec>('LCQBugReporting');
