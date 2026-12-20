import {
  NativeEventEmitter,
  NativeModule,
  NativeModules as ReactNativeModules,
  ProcessedColorValue,
} from 'react-native';

import type {
  AutoMaskingType,
  ColorTheme,
  InvocationEvent,
  Locale,
  LogLevel,
  ReproStepsMode,
  StringKey,
  WelcomeMessageMode,
} from '../utils/Enums';
import type { NativeConstants } from './NativeConstants';
import type { W3cExternalTraceAttributes } from '../models/W3cExternalTraceAttributes';
import type { OverAirUpdate } from '../models/OverAirUpdate';
import type { ThemeConfig } from '../models/ThemeConfig';
import type { UserEventParam } from '../models/UserEventParam';
import LuciqTurboSpec from '../specs/NativeLuciq';

export interface LuciqNativeModule extends NativeModule {
  getAllConstants(): NativeConstants;

  // Essential APIs //
  setEnabled(isEnabled: boolean): void;
  isBuilt(): Promise<boolean>;
  init(
    token: string,
    invocationEvents: InvocationEvent[],
    debugLogsLevel: LogLevel,
    useNativeNetworkInterception: boolean,
    codePushVersion?: string,
    appVariant?: string,
    options?: {
      ignoreAndroidSecureFlag?: boolean;
      locale?: Locale;
      reproStepsMode?: ReproStepsMode;
    },
    overAirVersion?: OverAirUpdate,
  ): void;
  show(): void;

  // Misc APIs //
  setCodePushVersion(version: string): void;
  setOverAirVersion(OTAserviceVersion: OverAirUpdate): void;
  setAppVariant(appVariant: string): void;
  setLCQLogPrintsToConsole(printsToConsole: boolean): void;
  setSessionProfilerEnabled(isEnabled: boolean): void;

  // Customization APIs //
  setLocale(sdkLocale: Locale): void;
  setColorTheme(sdkTheme: ColorTheme): void;
  setPrimaryColor(color: ProcessedColorValue | null | undefined): void;
  setString(string: string, key: StringKey): void;

  // Network APIs //
  networkLogAndroid(
    url: string,
    requestBody: string,
    responseBody: string | null,
    method: string,
    responseCode: number,
    requestHeaders: string,
    responseHeaders: string,
    duration: number,
  ): void;

  networkLogIOS(
    url: string,
    method: string,
    requestBody: string | null,
    requestBodySize: number,
    responseBody: string | null,
    responseBodySize: number,
    responseCode: number,
    requestHeaders: Record<string, string>,
    responseHeaders: Record<string, string>,
    contentType: string,
    errorDomain: string,
    errorCode: number,
    startTime: number,
    duration: number,
    gqlQueryName: string | undefined,
    serverErrorMessage: string | undefined,
    W3cExternalTraceAttributes: W3cExternalTraceAttributes,
  ): void;

  setNetworkLoggingEnabled(isEnabled: boolean): void;
  setNetworkLogBodyEnabled(isEnabled: boolean): void;

  // Repro Steps APIs //
  setReproStepsMode(mode: ReproStepsMode): void;
  setReproStepsConfig(
    bugMode: ReproStepsMode,
    crashMode: ReproStepsMode,
    sessionReplay: ReproStepsMode,
  ): void;
  setTrackUserSteps(isEnabled: boolean): void;
  reportScreenChange(screenName: string, spanId: string | null): void;
  reportCurrentViewChange(screenName: string): void;
  addPrivateView(nativeTag: number | null): void;
  removePrivateView(nativeTag: number | null): void;

  // Logging APIs //
  logVerbose(message: string): void;
  logInfo(message: string): void;
  logDebug(message: string): void;
  logError(message: string): void;
  logWarn(message: string): void;
  clearLogs(): void;
  setLuciqLogsEnabled(isEnabled: boolean): void; // iOS only

  // User APIs //
  identifyUser(email: string, name: string, id?: string): void;
  logOut(): void;
  logUserEvent(name: string, parameters: UserEventParam[]): void;
  setUserData(data: string): void;

  // User Attributes APIs //
  setUserAttribute(key: string, value: string): void;
  getUserAttribute(key: string): Promise<string>;
  removeUserAttribute(key: string): void;
  getAllUserAttributes(): Promise<Record<string, string>>;
  clearAllUserAttributes(): void;

  // Welcome Message APIs //
  showWelcomeMessageWithMode(mode: WelcomeMessageMode): void;
  setWelcomeMessageMode(mode: WelcomeMessageMode): void;

  // Tags APIs //
  appendTags(tags: string[]): void;
  resetTags(): void;
  getTags(): Promise<string[]>;

  // Experiments APIs //
  addFeatureFlags(featureFlags: Record<string, string | undefined>): void;

  removeFeatureFlags(featureFlags: string[]): void;

  removeAllFeatureFlags(): void;

  // Files APIs //
  setFileAttachment(filePath: string, fileName?: string): void;

  // Report APIs //
  setPreSendingHandler(): void;
  unsetPreSendingHandler(): void;
  completePreSendingHandler(): void;
  appendTagToReport(tag: string): void;
  appendConsoleLogToReport(consoleLog: string): void;
  setUserAttributeToReport(key: string, value: string): void;
  logDebugToReport(log: string): void;
  logVerboseToReport(log: string): void;
  logWarnToReport(log: string): void;
  logErrorToReport(log: string): void;
  logInfoToReport(log: string): void;
  addFileAttachmentWithURLToReport(url: string, filename?: string): void;
  addFileAttachmentWithDataToReport(data: string, filename?: string): void;
  willRedirectToStore(): void;

  // W3C Feature Flags
  isW3ExternalTraceIDEnabled(): Promise<boolean>;

  isW3ExternalGeneratedHeaderEnabled(): Promise<boolean>;

  isW3CaughtHeaderEnabled(): Promise<boolean>;

  // Feature Flags Listener for Android
  registerFeatureFlagsChangeListener(): void;

  setOnFeaturesUpdatedListener(): void; // android only
  enableAutoMasking(autoMaskingTypes: AutoMaskingType[]): void;
  getNetworkBodyMaxSize(): Promise<number>;

  setTheme(theme: ThemeConfig): void;
  setFullscreen(isEnabled: boolean): void;

  // WebView APIs //
  setWebViewMonitoringEnabled(isEnabled: boolean): void;
  setWebViewNetworkTrackingEnabled(isEnabled: boolean): void;
  setWebViewUserInteractionsTrackingEnabled(isEnabled: boolean): void;
}

export const NativeLuciq = (LuciqTurboSpec ??
  ReactNativeModules.Luciq) as unknown as LuciqNativeModule;

export enum NativeEvents {
  PRESENDING_HANDLER = 'LCQpreSendingHandler',
  LCQ_ON_FEATURES_UPDATED_CALLBACK = 'LCQOnFeatureUpdatedCallback',
  ON_FEATURE_FLAGS_CHANGE = 'LCQOnNewFeatureFlagsUpdateReceivedCallback',
}

export const emitter = new NativeEventEmitter(NativeLuciq);
