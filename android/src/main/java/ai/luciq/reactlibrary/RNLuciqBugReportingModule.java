package ai.luciq.reactlibrary;

import android.annotation.SuppressLint;
import android.annotation.TargetApi;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import androidx.annotation.Nullable;

import com.facebook.react.bridge.Arguments;
import com.facebook.react.bridge.Promise;
import com.facebook.react.bridge.ReactApplicationContext;
import com.facebook.react.bridge.ReactMethod;
import com.facebook.react.bridge.ReadableArray;
import com.facebook.react.bridge.ReadableMap;
import com.facebook.react.bridge.ReadableType;
import com.facebook.react.bridge.WritableArray;
import com.facebook.react.bridge.WritableMap;
import com.facebook.react.modules.core.DeviceEventManagerModule;
import ai.luciq.bug.BugReporting;
import ai.luciq.bug.invocation.Option;
import ai.luciq.library.Feature;
import ai.luciq.library.OnSdkDismissCallback;
import ai.luciq.library.extendedbugreport.ExtendedBugReport;
import ai.luciq.library.invocation.LuciqInvocationEvent;
import ai.luciq.library.invocation.OnInvokeCallback;
import ai.luciq.library.invocation.util.LuciqFloatingButtonEdge;
import ai.luciq.library.invocation.util.LuciqVideoRecordingButtonPosition;
import ai.luciq.bug.customreport.CustomReport;
import ai.luciq.bug.customreport.CustomReportResult;
import ai.luciq.bug.customreport.FieldError;
import ai.luciq.bug.customreport.NotSentReason;
import ai.luciq.bug.customreport.OnCustomReportResultCallback;
import ai.luciq.bug.customreport.OnReportConfigurationReadyCallback;
import ai.luciq.bug.customreport.ReportConfiguration;
import ai.luciq.bug.customreport.ReportConfigurationCategory;
import ai.luciq.bug.customreport.ReportConfigurationField;
import ai.luciq.bug.customreport.ReportConsent;
import ai.luciq.bug.customreport.ReportExtendedField;
import ai.luciq.bug.customreport.ReportRequirements;
import ai.luciq.bug.customreport.ReportScreenshot;
import ai.luciq.reactlibrary.utils.ArrayUtil;
import ai.luciq.reactlibrary.utils.EventEmitterModule;
import ai.luciq.reactlibrary.utils.LuciqRNDebugTags;
import ai.luciq.reactlibrary.utils.LuciqRNLogger;
import ai.luciq.reactlibrary.utils.MainThreadHandler;
import ai.luciq.reactlibrary.utils.MapUtil;
import ai.luciq.bug.userConsent.ActionType;
import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import ai.luciq.bug.ProactiveReportingConfigs;

public class RNLuciqBugReportingModule extends NativeLuciqBugReportingSpec {

    private int listenerCount = 0;

    public RNLuciqBugReportingModule(ReactApplicationContext reactContext) {
        super(reactContext);
    }

    protected void sendEvent(String event, @Nullable ReadableMap params) {
        if (listenerCount > 0) {
            getReactApplicationContext()
                    .getJSModule(DeviceEventManagerModule.RCTDeviceEventEmitter.class)
                    .emit(event, params);
        }
    }

    @ReactMethod
    public void addListener(String event) {
        listenerCount++;
    }

    @ReactMethod
    public void removeListeners(double count) {
        listenerCount = Math.max(0, listenerCount - (int) count);
    }

    // iOS-only stubs; present to satisfy TurboModule spec contract.
    @ReactMethod
    public void setDidSelectPromptOptionHandler() {}

    @ReactMethod
    public void unsetDidSelectPromptOptionHandler() {}

    @ReactMethod
    public void setShakingThresholdForiPhone(double threshold) {}

    @ReactMethod
    public void setShakingThresholdForiPad(double threshold) {}

    @ReactMethod
    public void setAutoScreenRecordingDuration(double maxDuration) {}

    /**
     * Enable or disable all BugReporting related features.
     * @param isEnabled boolean indicating enabled or disabled.
     */
    @ReactMethod
    public void setEnabled(final boolean isEnabled) {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                try {
                    LuciqRNLogger.d(LuciqRNDebugTags.BUG_REPORTING, "[setEnabled] called isEnabled=" + isEnabled);
                    if (isEnabled) {
                        BugReporting.setState(Feature.State.ENABLED);
                    } else {
                        BugReporting.setState(Feature.State.DISABLED);
                    }
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.BUG_REPORTING, "[setEnabled] failed", e);
                }
            }
        });

    }


    /**
     * Enable/Disable screen recording
     *
     * @param autoScreenRecordingEnabled boolean for enable/disable
     *                                   screen recording on crash feature
     */
    @TargetApi(21)
    @ReactMethod
    public void setAutoScreenRecordingEnabled(final boolean autoScreenRecordingEnabled) {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                try {
                    LuciqRNLogger.d(LuciqRNDebugTags.BUG_REPORTING, "[setAutoScreenRecordingEnabled] called autoScreenRecordingEnabled=" + autoScreenRecordingEnabled);
                    BugReporting.setAutoScreenRecordingEnabled(autoScreenRecordingEnabled);
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.BUG_REPORTING, "[setAutoScreenRecordingEnabled] failed", e);
                }
            }
        });
    }

    /**
     * Sets whether the extended bug report mode should be disabled,
     * enabled with required fields,  or enabled with optional fields.
     *
     * @param extendedBugReportMode
     */
    @ReactMethod
    public void setExtendedBugReportMode(final String extendedBugReportMode) {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                try {
                    LuciqRNLogger.d(LuciqRNDebugTags.BUG_REPORTING, "[setExtendedBugReportMode] called extendedBugReportMode=" + extendedBugReportMode);
                    final ExtendedBugReport.State parsedState = ArgsRegistry.extendedBugReportStates.get(extendedBugReportMode);
                    if (parsedState == null) {
                        LuciqRNLogger.w(LuciqRNDebugTags.BUG_REPORTING, "[setExtendedBugReportMode] ignored: unknown mode=" + extendedBugReportMode);
                        return;
                    }
                    BugReporting.setExtendedBugReportState(parsedState);
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.BUG_REPORTING, "[setExtendedBugReportMode] failed", e);
                }
            }
        });
    }

    /**
     * Enables or disables view hierarchy in the dashboard.
     * @param isEnabled boolean indicating enabled or disabled.
     */
    @ReactMethod
    public void setViewHierarchyEnabled(final boolean isEnabled) {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                try {
                    LuciqRNLogger.d(LuciqRNDebugTags.BUG_REPORTING, "[setViewHierarchyEnabled] called isEnabled=" + isEnabled);
                    if (isEnabled) {
                        BugReporting.setViewHierarchyState(Feature.State.ENABLED);
                    } else {
                        BugReporting.setViewHierarchyState(Feature.State.DISABLED);
                    }
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.BUG_REPORTING, "[setViewHierarchyEnabled] failed", e);
                }
            }
        });
    }

    /**
     * Sets the default corner at which the video recording floating button will be shown
     *
     * @param corner corner to stick the video recording floating button to
     */
    @ReactMethod
    public void setVideoRecordingFloatingButtonPosition(final String corner) {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                try {
                    LuciqRNLogger.d(LuciqRNDebugTags.BUG_REPORTING, "[setVideoRecordingFloatingButtonPosition] called corner=" + corner);
                    final LuciqVideoRecordingButtonPosition parsedPosition = ArgsRegistry.recordButtonPositions.get(corner);
                    if (parsedPosition == null) {
                        LuciqRNLogger.w(LuciqRNDebugTags.BUG_REPORTING, "[setVideoRecordingFloatingButtonPosition] ignored: unknown corner=" + corner);
                        return;
                    }
                    BugReporting.setVideoRecordingFloatingButtonPosition(parsedPosition);
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.BUG_REPORTING, "[setVideoRecordingFloatingButtonPosition] failed", e);
                }
            }
        });
    }

    /**
     * Sets whether attachments in bug reporting and in-app messaging are enabled or not.
     *
     * @param  screenshot A boolean to enable or disable screenshot attachments.
     * @param {boolean} extraScreenShot A boolean to enable or disable extra screenshot attachments.
     * @param {boolean} galleryImage A boolean to enable or disable gallery image attachments.
     * @param {boolean} screenRecording A boolean to enable or disable screen recording attachments.
     */
    @ReactMethod
    public void setEnabledAttachmentTypes(final boolean screenshot, final boolean extraScreenshot, final boolean
            galleryImage, final boolean screenRecording) {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                try {
                    LuciqRNLogger.d(LuciqRNDebugTags.BUG_REPORTING, "[setEnabledAttachmentTypes] called screenshot=" + screenshot + " extraScreenshot=" + extraScreenshot + " galleryImage=" + galleryImage + " screenRecording=" + screenRecording);
                    BugReporting.setAttachmentTypesEnabled(screenshot, extraScreenshot, galleryImage,
                            screenRecording);
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.BUG_REPORTING, "[setEnabledAttachmentTypes] failed", e);
                }
            }
        });
    }

    /**
     * Sets the event used to invoke Luciq SDK
     *
     * @param invocationEventValues the invocation event value
     * @see LuciqInvocationEvent
     */
    @ReactMethod
    public void setInvocationEvents(final ReadableArray invocationEventValues) {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                try {
                    LuciqRNLogger.d(LuciqRNDebugTags.BUG_REPORTING, "[setInvocationEvents] called present=" + (invocationEventValues != null));
                    final ArrayList<String> keys = ArrayUtil.parseReadableArrayOfStrings(invocationEventValues);
                    final ArrayList<LuciqInvocationEvent> parsedInvocationEvents = ArgsRegistry.invocationEvents.getAll(keys);
                    BugReporting.setInvocationEvents(parsedInvocationEvents.toArray(new LuciqInvocationEvent[0]));
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.BUG_REPORTING, "[setInvocationEvents] failed", e);
                }
            }
        });
    }

    /**
     * Sets the options for the features in the SDK
     *
     * @param optionValues the invocation option value
     */
    @ReactMethod
    public void setOptions(final ReadableArray optionValues) {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @SuppressLint("WrongConstant")
            @Override
            public void run() {
                try {
                    LuciqRNLogger.d(LuciqRNDebugTags.BUG_REPORTING, "[setOptions] called present=" + (optionValues != null));
                    final ArrayList<String> keys = ArrayUtil.parseReadableArrayOfStrings(optionValues);
                    final ArrayList<Integer> options = ArgsRegistry.invocationOptions.getAll(keys);

                    for (int i = 0; i < options.size(); i++) {
                        BugReporting.setOptions(options.get(i));
                    }

                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.BUG_REPORTING, "[setOptions] failed", e);
                }
            }
        });
    }

    /**
     * Sets a block of code to be executed just before the SDK's UI is presented.
     * This block is executed on the UI thread. Could be used for performing any
     * UI changes before the SDK's UI is shown.
     *
     * @param onInvokeHandler - A callback that gets executed before
     *                             invoking the SDK
     */
    @ReactMethod
    public void setOnInvokeHandler() {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                try {
                    LuciqRNLogger.d(LuciqRNDebugTags.BUG_REPORTING, "[setOnInvokeHandler] called");
                    BugReporting.setOnInvokeCallback(new OnInvokeCallback() {
                        @Override
                        public void onInvoke() {
                            LuciqRNLogger.d(LuciqRNDebugTags.BUG_REPORTING, "[" + Constants.LCQ_PRE_INVOCATION_HANDLER + "] emitted");
                            sendEvent(Constants.LCQ_PRE_INVOCATION_HANDLER, null);
                        }
                    });
                } catch (java.lang.Exception exception) {
                    LuciqRNLogger.e(LuciqRNDebugTags.BUG_REPORTING, "[setOnInvokeHandler] failed", exception);
                }
            }
        });
    }

    /**
     * Detaches the handler previously set by {@link #setOnInvokeHandler()}.
     */
    @ReactMethod
    public void unsetOnInvokeHandler() {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                try {
                    LuciqRNLogger.d(LuciqRNDebugTags.BUG_REPORTING, "[unsetOnInvokeHandler] called");
                    // The Android SDK setters carry no null contract, so detach by installing a
                    // callback that emits nothing instead of passing null.
                    BugReporting.setOnInvokeCallback(new OnInvokeCallback() {
                        @Override
                        public void onInvoke() {
                        }
                    });
                } catch (java.lang.Exception exception) {
                    LuciqRNLogger.e(LuciqRNDebugTags.BUG_REPORTING, "[unsetOnInvokeHandler] failed", exception);
                }
            }
        });
    }

    /**
     * Sets the position of the Luciq floating button on the screen.
     * @param floatingButtonEdge left or right edge of the screen.
     * @param floatingButtonOffset integer offset from the left or right edge of the screen.
     */
    @ReactMethod
    public void setFloatingButtonEdge(final String floatingButtonEdge, final double floatingButtonOffset) {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.BUG_REPORTING, "[setFloatingButtonEdge] called floatingButtonEdge=" + floatingButtonEdge + " floatingButtonOffset=" + floatingButtonOffset);
                final LuciqFloatingButtonEdge parsedEdge = ArgsRegistry.floatingButtonEdges
                        .getOrDefault(floatingButtonEdge, LuciqFloatingButtonEdge.RIGHT);
                BugReporting.setFloatingButtonOffset((int) floatingButtonOffset);
                BugReporting.setFloatingButtonEdge(parsedEdge);
            }
        });
    }

    /**
     * Sets a block of code to be executed right after the SDK's UI is dismissed.
     * This block is executed on the UI thread. Could be used for performing any
     * UI changes after the SDK's UI is dismissed.
     *
     * @param handler - A callback to get executed after
     *                              dismissing the SDK.
     */
    @ReactMethod
    public void setOnSDKDismissedHandler() {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                try {
                    LuciqRNLogger.d(LuciqRNDebugTags.BUG_REPORTING, "[setOnSDKDismissedHandler] called");
                    BugReporting.setOnDismissCallback(new OnSdkDismissCallback() {
                        @Override
                        public void call(DismissType dismissType, ReportType reportType) {
                            LuciqRNLogger.d(LuciqRNDebugTags.BUG_REPORTING, "[" + Constants.LCQ_POST_INVOCATION_HANDLER + "] emitted");
                            WritableMap params = Arguments.createMap();
                            params.putString("dismissType", dismissType.toString());
                            params.putString("reportType", reportType.toString());
                            sendEvent(Constants.LCQ_POST_INVOCATION_HANDLER, params);
                        }
                    });
                } catch (java.lang.Exception exception) {
                    LuciqRNLogger.e(LuciqRNDebugTags.BUG_REPORTING, "[setOnSDKDismissedHandler] failed", exception);
                }
            }
        });
    }

    /**
     * Detaches the handler previously set by {@link #setOnSDKDismissedHandler()}.
     */
    @ReactMethod
    public void unsetOnSDKDismissedHandler() {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                try {
                    LuciqRNLogger.d(LuciqRNDebugTags.BUG_REPORTING, "[unsetOnSDKDismissedHandler] called");
                    BugReporting.setOnDismissCallback(new OnSdkDismissCallback() {
                        @Override
                        public void call(DismissType dismissType, ReportType reportType) {
                        }
                    });
                } catch (java.lang.Exception exception) {
                    LuciqRNLogger.e(LuciqRNDebugTags.BUG_REPORTING, "[unsetOnSDKDismissedHandler] failed", exception);
                }
            }
        });
    }

    /**
     * Sets the threshold value of the shake gesture for android devices.
     * Default for android is an integer value equals 350.
     * you could increase the shaking difficulty level by
     * increasing the `350` value and vice versa.
     *
     * @param androidThreshold Threshold for android devices.
     */
    @ReactMethod
    public void setShakingThresholdForAndroid(final double androidThreshold) {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.BUG_REPORTING, "[setShakingThresholdForAndroid] called androidThreshold=" + androidThreshold);
                try {
                    BugReporting.setShakingThreshold((int) androidThreshold);
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.BUG_REPORTING, "[setShakingThresholdForAndroid] failed", e);
                }
            }
        });
    }

    /**
     * Sets the enabled report types to be shown in the prompt. Bug or Feedback or both.
     * @param types
     * @see BugReporting.ReportType
     */
    @ReactMethod
    public void setReportTypes(final ReadableArray types) {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @SuppressLint("WrongConstant")
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.BUG_REPORTING, "[setReportTypes] called typesCount=" + (types == null ? 0 : types.size()));
                try {
                    final ArrayList<String> keys = ArrayUtil.parseReadableArrayOfStrings(types);
                    final ArrayList<Integer> types = ArgsRegistry.reportTypes.getAll(keys);

                    final int[] typesInts = new int[types.size()];
                    for (int i = 0; i < types.size(); i++) {
                        typesInts[i] = types.get(i);
                    }

                    BugReporting.setReportTypes(typesInts);
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.BUG_REPORTING, "[setReportTypes] failed", e);
                }
            }
        });
    }

    /**
     * Shows a bug or feedback report with optional options.
     * @param reportType Bug or Feedback.
     * @param options array of options
     * @see BugReporting.ReportType
     * @see Option
     */
    @ReactMethod
    public void show(final String reportType, final ReadableArray options) {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.BUG_REPORTING, "[show] called reportType=" + reportType + " optionsCount=" + (options == null ? 0 : options.size()));
                final Integer parsedReportType = ArgsRegistry.reportTypes.get(reportType);
                if (parsedReportType == null) {
                    LuciqRNLogger.w(LuciqRNDebugTags.BUG_REPORTING, "[show] ignored: unknown reportType=" + reportType);
                    return;
                }
                BugReporting.show(parsedReportType);
                setOptions(options);
            }
        });
    }

    /**
     * Shows the bug reporting prompt.
     */
    @ReactMethod
    public void showPrompt() {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.BUG_REPORTING, "[showPrompt] called");
                try {
                    BugReporting.show();
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.BUG_REPORTING, "[showPrompt] failed", e);
                }
            }
        });
    }

    /**
    * Adds a disclaimer text within the bug reporting form, which can include hyperlinked text.
    * @param text String text.
    */
    @ReactMethod
    public void setDisclaimerText(final String text){
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.BUG_REPORTING, "[setDisclaimerText] called textLen=" + (text == null ? 0 : text.length()) + " present=" + (text != null));
                BugReporting.setDisclaimerText(text);
            }
        });
    }
    /**
    * Sets a minimum number of characters as a requirement for the comments field in the different report types.
    * @param limit int number of characters.
    * @param reportTypes (Optional) Array of reportType. If it's not passed, the limit will apply to all report types.
    */
    @ReactMethod
    public void setCommentMinimumCharacterCount(final double limit, final ReadableArray reportTypes){
        MainThreadHandler.runOnMainThread(new Runnable() {
            @SuppressLint("WrongConstant")
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.BUG_REPORTING, "[setCommentMinimumCharacterCount] called limit=" + limit + " reportTypesCount=" + (reportTypes == null ? 0 : reportTypes.size()));
                try {
                    final ArrayList<String> keys = ArrayUtil.parseReadableArrayOfStrings(reportTypes);
                    final ArrayList<Integer> types = ArgsRegistry.reportTypes.getAll(keys);

                    final int[] typesInts = new int[types.size()];
                    for (int i = 0; i < types.size(); i++) {
                        typesInts[i] = types.get(i);
                    }

                    BugReporting.setCommentMinimumCharacterCountForBugReportType((int) limit, typesInts);                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.BUG_REPORTING, "[setCommentMinimumCharacterCount] failed", e);
                }
            }
        });
    }

    /**
    * Adds a user consent item to the bug reporting
    * @param key A unique identifier string for the consent item.
    * @param description The text shown to the user describing the consent item.
    * @param mandatory Whether the user must agree to this item before submitting a report.
    * @param checked Whether the consent checkbox is pre-selected.
    * @param actionType A string representing the action type to map to SDK behavior.
    */
    @ReactMethod
    public void addUserConsent(String key, String description, boolean mandatory, boolean checked, @Nullable String actionType) {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.BUG_REPORTING, "[addUserConsent] called keyLen=" + (key == null ? 0 : key.length()) + " descLen=" + (description == null ? 0 : description.length()) + " mandatory=" + mandatory + " checked=" + checked + " actionType=" + actionType);
                try {
                    String mappedActionType = ArgsRegistry.userConsentActionType.get(actionType);
                    BugReporting.addUserConsent(key, description, mandatory, checked, mappedActionType);
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.BUG_REPORTING, "[addUserConsent] failed", e);
                }
            }
    });

    }
 /**
     * prompts end users to submit their feedback after our SDK automatically detects a frustrating experience.
     *
     * @param enabled                  controls the state of the feature
     * @param modalDelayAfterDetection controls the time gap between detecting a frustrating experience
     * @param gapBetweenModals         controls the time gap between showing 2 proactive reporting dialogs in seconds
     */
    @ReactMethod
    public void setProactiveReportingConfigurations(final boolean enabled, final double gapBetweenModals, final double modalDelayAfterDetection) {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.BUG_REPORTING, "[setProactiveReportingConfigurations] called enabled=" + enabled + " gapBetweenModals=" + gapBetweenModals + " modalDelayAfterDetection=" + modalDelayAfterDetection);
                ProactiveReportingConfigs configs = new ProactiveReportingConfigs.Builder()
                        .setGapBetweenModals((int) gapBetweenModals) // Time in seconds
                        .setModalDelayAfterDetection((int) modalDelayAfterDetection) // Time in seconds
                        .isEnabled(enabled) //Enable/disable
                        .build();
                BugReporting.setProactiveReportingConfigurations(configs);


            }
        });
    }

    /**
     * Limits the report categories users see to the ones with these dashboard identifiers.
     *
     * @param identifiers the category identifiers, or null for all categories.
     */
    @ReactMethod
    public void setReportCategoriesScope(@Nullable final ReadableArray identifiers) {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                try {
                    // Identifiers name dashboard categories; log only the count.
                    LuciqRNLogger.d(LuciqRNDebugTags.BUG_REPORTING, "[setReportCategoriesScope] called count=" + (identifiers == null ? 0 : identifiers.size()));
                    BugReporting.setReportCategoriesScope(identifiers == null ? null
                            : ArrayUtil.parseReadableArrayOfStrings(identifiers).toArray(new String[0]));
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.BUG_REPORTING, "[setReportCategoriesScope] failed", e);
                }
            }
        });
    }

    /**
     * Resolves the categories and requirements of a report type, or null when they aren't available.
     *
     * @param reportType a key of {@link ArgsRegistry#reportTypes}.
     */
    @ReactMethod
    public void getReportConfiguration(final String reportType, final Promise promise) {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                try {
                    LuciqRNLogger.d(LuciqRNDebugTags.BUG_REPORTING, "[getReportConfiguration] called reportType=" + reportType);
                    BugReporting.getReportConfiguration(ArgsRegistry.reportTypes.get(reportType), new OnReportConfigurationReadyCallback() {
                        @Override
                        public void onReady(@Nullable final ReportConfiguration configuration) {
                            // The SDK answers on the main thread; a large category tree takes a while to map.
                            getReactApplicationContext().runOnNativeModulesQueueThread(new Runnable() {
                                @Override
                                public void run() {
                                    try {
                                        promise.resolve(configuration == null ? null : toMap(configuration));
                                    } catch (Exception e) {
                                        LuciqRNLogger.e(LuciqRNDebugTags.BUG_REPORTING, "[getReportConfiguration] failed", e);
                                        promise.resolve(null);
                                    }
                                }
                            });
                        }
                    });
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.BUG_REPORTING, "[getReportConfiguration] failed", e);
                    promise.resolve(null);
                }
            }
        });
    }

    /**
     * Submits a report collected by the app's own UI and resolves the SDK's result.
     *
     * @param reportType a key of {@link ArgsRegistry#reportTypes}.
     * @param report     the payload JS builds with toNativeCustomReport (src/models/CustomReport.ts).
     */
    @ReactMethod
    public void submitReport(final String reportType, final ReadableMap report, final Promise promise) {
        try {
            // The report is user content; log only its type.
            LuciqRNLogger.d(LuciqRNDebugTags.BUG_REPORTING, "[submitReport] called reportType=" + reportType);
            // Built here, on the native modules thread: an image screenshot is read from storage and copied.
            final CustomReport customReport = toReport(getReactApplicationContext(), ArgsRegistry.reportTypes.get(reportType), report);
            MainThreadHandler.runOnMainThread(new Runnable() {
                @Override
                public void run() {
                    try {
                        BugReporting.submitReport(customReport, new OnCustomReportResultCallback() {
                            @Override
                            public void onResult(CustomReportResult result) {
                                try {
                                    promise.resolve(toMap(result));
                                } catch (Exception e) {
                                    resolveSubmitFailure(promise, e);
                                }
                            }
                        });
                    } catch (Exception e) {
                        resolveSubmitFailure(promise, e);
                    }
                }
            });
        } catch (Exception e) {
            resolveSubmitFailure(promise, e);
        }
    }

    private static void resolveSubmitFailure(Promise promise, Exception e) {
        LuciqRNLogger.e(LuciqRNDebugTags.BUG_REPORTING, "[submitReport] failed", e);
        promise.resolve(toMap(new CustomReportResult.NotSent(NotSentReason.UNAVAILABLE)));
    }

    // Custom report mapping. The JS shapes are in src/models (CustomReport.ts, CustomReportResult.ts,
    // ReportConfiguration.ts); enums cross the bridge by lower-camel name, as on iOS.

    /** Reads an image screenshot from storage, so call it off the main thread. */
    private static CustomReport toReport(Context context, int reportType, ReadableMap report) {
        final CustomReport.Builder builder = new CustomReport.Builder(reportType);
        builder.setComment(report.getString("comment"));
        builder.setEmail(report.getString("email"));
        builder.setCategory(report.getString("categoryIdentifier"));
        if (report.hasKey("screenshot") && report.getType("screenshot") == ReadableType.Map) {
            // { imageUri }. A null image (it couldn't be read) is passed on: the SDK then answers invalid.
            builder.setScreenshot(ReportScreenshot.fromBitmap(
                    readImage(context, report.getMap("screenshot").getString("imageUri"))));
        } else if ("currentScreen".equals(report.getString("screenshot"))) {
            builder.setScreenshot(ReportScreenshot.CURRENT_SCREEN);
        }
        for (Map.Entry<String, Object> answer : entries(report, "answers")) {
            final Object[] values = (Object[]) answer.getValue();
            builder.setAnswer(answer.getKey(), Arrays.copyOf(values, values.length, String[].class));
        }
        for (Map.Entry<String, Object> consent : entries(report, "consents")) {
            builder.setConsent(consent.getKey(), (Boolean) consent.getValue());
        }
        for (Map.Entry<String, Object> field : entries(report, "extendedFields")) {
            builder.setExtendedField(field.getKey(), (String) field.getValue());
        }
        return builder.build();
    }

    private static Iterable<Map.Entry<String, Object>> entries(ReadableMap report, String key) {
        final ReadableMap map = report.getMap(key);
        return map == null ? Collections.<Map.Entry<String, Object>>emptySet() : MapUtil.toMap(map).entrySet();
    }

    /** The image at a file path, or a file:// or content:// URI; null when it can't be read. */
    @Nullable
    private static Bitmap readImage(Context context, String image) {
        try {
            final Uri uri = Uri.parse(image);
            // A path without a scheme is a file path, as on iOS.
            try (InputStream stream = context.getContentResolver()
                    .openInputStream(uri.getScheme() == null ? Uri.fromFile(new File(image)) : uri)) {
                return BitmapFactory.decodeStream(stream);
            }
        } catch (Exception | OutOfMemoryError e) {
            // No detail: the message would carry the image's path.
            LuciqRNLogger.e(LuciqRNDebugTags.BUG_REPORTING, "[submitReport] couldn't read the screenshot image");
            return null;
        }
    }

    /** { status, notSentReason?, errors: [{ field, key, problem }] } */
    private static WritableMap toMap(CustomReportResult result) {
        final WritableMap map = Arguments.createMap();
        final WritableArray errors = Arguments.createArray();
        if (result instanceof CustomReportResult.Queued) {
            map.putString("status", "queued");
        } else if (result instanceof CustomReportResult.Invalid) {
            map.putString("status", "invalid");
            for (FieldError error : ((CustomReportResult.Invalid) result).getErrors()) {
                final WritableMap errorMap = Arguments.createMap();
                errorMap.putString("field", jsName(error.getField()));
                errorMap.putString("key", error.getKey());
                errorMap.putString("problem", jsName(error.getProblem()));
                errors.pushMap(errorMap);
            }
        } else {
            // Not sent, or a result type this bridge doesn't know (newer SDK).
            map.putString("status", "notSent");
            map.putString("notSentReason", result instanceof CustomReportResult.NotSent
                    ? jsName(((CustomReportResult.NotSent) result).getReason()) : "unavailable");
        }
        map.putArray("errors", errors);
        return map;
    }

    /** { categories, preselectedCategory, requirements }; JS adds the report type it asked for. */
    private static WritableMap toMap(ReportConfiguration configuration) {
        final ReportConfigurationCategory preselected = configuration.getPreselectedCategory();
        final ReportRequirements requirements = configuration.getRequirements();

        final WritableArray consents = Arguments.createArray();
        for (ReportConsent consent : requirements.getConsents()) {
            final WritableMap consentMap = Arguments.createMap();
            consentMap.putString("key", consent.getKey());
            consentMap.putString("description", consent.getDescription());
            consentMap.putBoolean("mandatory", consent.getMandatory());
            consentMap.putBoolean("checkedByDefault", consent.getCheckedByDefault());
            consents.pushMap(consentMap);
        }
        final WritableArray extendedFields = Arguments.createArray();
        for (ReportExtendedField field : requirements.getExtendedFields()) {
            final WritableMap fieldMap = Arguments.createMap();
            fieldMap.putString("id", field.getId());
            fieldMap.putString("label", field.getLabel());
            fieldMap.putBoolean("required", field.getRequired());
            extendedFields.pushMap(fieldMap);
        }
        final WritableMap requirementsMap = Arguments.createMap();
        requirementsMap.putString("email", jsName(requirements.getEmail()));
        requirementsMap.putString("identifiedEmail", requirements.getIdentifiedEmail());
        requirementsMap.putInt("commentMinLength", requirements.getCommentMinLength());
        requirementsMap.putInt("commentMaxLength", requirements.getCommentMaxLength());
        requirementsMap.putArray("consents", consents);
        requirementsMap.putArray("extendedFields", extendedFields);
        requirementsMap.putBoolean("screenshotRequired", requirements.getScreenshotRequired());

        final WritableMap map = Arguments.createMap();
        map.putArray("categories", toArray(configuration.getCategories()));
        map.putMap("preselectedCategory", preselected == null ? null : toMap(preselected));
        map.putMap("requirements", requirementsMap);
        return map;
    }

    private static WritableArray toArray(List<ReportConfigurationCategory> categories) {
        final WritableArray array = Arguments.createArray();
        for (ReportConfigurationCategory category : categories) {
            array.pushMap(toMap(category));
        }
        return array;
    }

    private static WritableMap toMap(ReportConfigurationCategory category) {
        final WritableArray fields = Arguments.createArray();
        for (ReportConfigurationField field : category.getFields()) {
            final WritableArray options = Arguments.createArray();
            for (ReportConfigurationField.Option option : field.getOptions()) {
                final WritableMap optionMap = Arguments.createMap();
                optionMap.putString("key", option.getKey());
                optionMap.putString("label", option.getLabel());
                options.pushMap(optionMap);
            }
            final WritableMap fieldMap = Arguments.createMap();
            fieldMap.putString("key", field.getKey());
            fieldMap.putString("type", jsName(field.getType()));
            fieldMap.putString("label", field.getLabel());
            fieldMap.putString("placeholder", field.getPlaceholder());
            fieldMap.putBoolean("required", field.getRequired());
            fieldMap.putArray("options", options);
            fields.pushMap(fieldMap);
        }
        final WritableMap map = Arguments.createMap();
        map.putString("identifier", category.getIdentifier());
        map.putString("title", category.getTitle());
        map.putString("description", category.getDescription());
        map.putBoolean("leaf", category.getChildren().isEmpty());
        map.putArray("children", toArray(category.getChildren()));
        map.putArray("fields", fields);
        return map;
    }

    /** TRY_LATER to tryLater. Locale.ROOT: the default locale can change letters (Turkish "I"). */
    static String jsName(Enum<?> value) {
        final String[] words = value.name().toLowerCase(Locale.ROOT).split("_");
        final StringBuilder name = new StringBuilder(words[0]);
        for (int i = 1; i < words.length; i++) {
            name.append(Character.toUpperCase(words[i].charAt(0))).append(words[i].substring(1));
        }
        return name.toString();
    }
}
