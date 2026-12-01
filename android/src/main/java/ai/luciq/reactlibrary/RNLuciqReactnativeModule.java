package ai.luciq.reactlibrary;

import static ai.luciq.apm.configuration.cp.APMFeature.APM_NETWORK_PLUGIN_INSTALLED;
import static ai.luciq.apm.configuration.cp.APMFeature.CP_NATIVE_INTERCEPTION_ENABLED;
import static ai.luciq.reactlibrary.utils.LuciqUtil.getMethod;

import android.app.Application;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.UiThread;
import androidx.annotation.VisibleForTesting;

import com.facebook.react.bridge.Arguments;
import com.facebook.react.bridge.Promise;
import com.facebook.react.bridge.ReactApplicationContext;
import com.facebook.react.bridge.ReactMethod;
import com.facebook.react.bridge.ReadableArray;
import com.facebook.react.bridge.ReadableMap;
import com.facebook.react.bridge.ReadableType;
import com.facebook.react.bridge.UIManager;
import com.facebook.react.bridge.WritableArray;
import com.facebook.react.bridge.WritableMap;
import com.facebook.react.bridge.WritableNativeArray;
import com.facebook.react.bridge.WritableNativeMap;
import com.facebook.react.modules.core.DeviceEventManagerModule;
import com.facebook.react.uimanager.UIManagerHelper;
import com.facebook.react.uimanager.UIManagerModule;

import org.json.JSONException;
import org.json.JSONObject;
import org.json.JSONTokener;

import java.io.File;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

import ai.luciq.apm.InternalAPM;
import ai.luciq.library.Feature;
import ai.luciq.library.IssueType;
import ai.luciq.library.LogLevel;
import ai.luciq.library.Luciq;
import ai.luciq.library.LuciqColorTheme;
import ai.luciq.library.LuciqCustomTextPlaceHolder;
import ai.luciq.library.ReproConfigurations;
import ai.luciq.library.core.InstabugCore;
import ai.luciq.library.featuresflags.model.LuciqFeatureFlag;
import ai.luciq.library.internal.crossplatform.CoreFeature;
import ai.luciq.library.internal.crossplatform.CoreFeaturesState;
import ai.luciq.library.internal.crossplatform.FeaturesStateListener;
import ai.luciq.library.internal.crossplatform.InternalCore;
import ai.luciq.library.internal.crossplatform.OnFeaturesUpdatedListener;
import ai.luciq.library.internal.module.LuciqLocale;
import ai.luciq.library.invocation.LuciqInvocationEvent;
import ai.luciq.library.logging.LuciqLog;
import ai.luciq.library.model.LuciqTheme;
import ai.luciq.library.model.NetworkLog;
import ai.luciq.library.model.Report;
import ai.luciq.library.ui.onboarding.WelcomeMessage;
import ai.luciq.library.user.UserEventParam;
import ai.luciq.reactlibrary.utils.ArrayUtil;
import ai.luciq.reactlibrary.utils.EventEmitterModule;
import ai.luciq.reactlibrary.utils.LuciqRNDebugTags;
import ai.luciq.reactlibrary.utils.LuciqRNLogger;
import ai.luciq.reactlibrary.utils.MainThreadHandler;
import ai.luciq.reactlibrary.utils.RNTouchedViewExtractor;


/**
 * The type Rn luciq reactnative module.
 */
public class RNLuciqReactnativeModule extends NativeLuciqSpec {

    private static final String TAG = "Luciq-RN-Core";

    private LuciqCustomTextPlaceHolder placeHolders;
    private static Report currentReport;
    private final ReactApplicationContext reactContext;
    private int listenerCount = 0;

    /**
     * Instantiates a new Rn Luciq ReactNative module.
     *
     * @param reactContext the react context
     */
    public RNLuciqReactnativeModule(ReactApplicationContext reactContext) {
        super(reactContext);

        this.reactContext = reactContext;

        //init placeHolders
        placeHolders = new LuciqCustomTextPlaceHolder();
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
        LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[addListener] called eventLen=" + (event == null ? 0 : event.length()) + ", present=" + (event != null));
        listenerCount++;
    }

    @ReactMethod
    public void removeListeners(double count) {
        LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[removeListeners] called count=" + count);
        listenerCount = Math.max(0, listenerCount - (int) count);
    }

    /**
     * Enables or disables Luciq functionality.
     *
     * @param isEnabled A boolean to enable/disable Luciq.
     */
    @ReactMethod
    public void setEnabled(final boolean isEnabled) {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[setEnabled] called isEnabled=" + isEnabled);
                try {
                    if (isEnabled)
                        Luciq.enable();
                    else
                        Luciq.disable();
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.CORE, "[setEnabled] failed", e);
                }
            }
        });
    }

    /**
     * Initializes the SDK.
     *
     * @param token                 The token that identifies the app. You can find it on your dashboard.
     * @param invocationEventValues The events that invoke the SDK's UI.
     * @param logLevel              The level of detail in logs that you want to print.
     * @param codePushVersion       The Code Push version to be used for all reports.
     */
    @ReactMethod
    public void init(
            final String token,
            final ReadableArray invocationEventValues,
            final String logLevel,
            final boolean useNativeNetworkInterception,
            @Nullable final String codePushVersion,
            @Nullable final String appVariant,
            final ReadableMap map,
            @Nullable final ReadableMap overAirVersion


    ) {
        final int parsedLogLevel = ArgsRegistry.sdkLogLevels.getOrDefault(logLevel, LogLevel.ERROR);
        LuciqRNLogger.setLevel(parsedLogLevel);
        LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[init] called tokenLen=" + (token == null ? 0 : token.length()) + ", present=" + (token != null) + ", logLevel=" + logLevel + ", useNativeNetworkInterception=" + useNativeNetworkInterception + ", codePushVersionLen=" + (codePushVersion == null ? 0 : codePushVersion.length()) + ", appVariantLen=" + (appVariant == null ? 0 : appVariant.length()) + ", mapPresent=" + (map != null) + ", overAirVersionPresent=" + (overAirVersion != null));
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                final RNTouchedViewExtractor rnTouchedViewExtractor = new RNTouchedViewExtractor();
                InstabugCore.setTouchedViewExtractorExtension(rnTouchedViewExtractor);
                final ArrayList<String> keys = ArrayUtil.parseReadableArrayOfStrings(invocationEventValues);
                final ArrayList<LuciqInvocationEvent> parsedInvocationEvents = ArgsRegistry.invocationEvents.getAll(keys);
                final LuciqInvocationEvent[] invocationEvents = parsedInvocationEvents.toArray(new LuciqInvocationEvent[0]);

                final Application application = (Application) reactContext.getApplicationContext();

                RNLuciq.Builder builder = new RNLuciq.Builder(application, token)
                        .setInvocationEvents(invocationEvents)
                        .setLogLevel(parsedLogLevel);

                if (map != null && map.hasKey("ignoreAndroidSecureFlag")) {
                    builder.ignoreFlagSecure(map.getBoolean("ignoreAndroidSecureFlag"));
                }

                if (map != null && map.hasKey("trackNativeScreens")) {
                    builder.trackNativeScreens(map.getBoolean("trackNativeScreens"));
                }

                if (codePushVersion != null) {
                    if (Luciq.isBuilt()) {
                        Luciq.setCodePushVersion(codePushVersion);
                    } else {
                        builder.setCodePushVersion(codePushVersion);
                    }
                }
                if (appVariant != null) {
                    builder.setAppVariant(appVariant);
                }

                if (overAirVersion != null) {
                    if (Luciq.isBuilt()) {
                        Luciq.setOverAirVersion(overAirVersion.getString("version"),
                                ArgsRegistry.overAirUpdateService.get(overAirVersion.getString("service")));
                    } else {
                        builder.setOverAirVersion(overAirVersion);
                    }
                }

                builder.build();
                LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[init] SDK build complete");
            }
        });
    }

    /**
     * Connects React Native to the SDK the native app already started (hybrid apps).
     *
     * Unlike {@link #init}, it never builds the SDK, so it leaves the native app's configuration
     * alone: no second {@code Luciq.Builder}, and no change to the native log level, secure flag or
     * APM hot launches. It only installs what React Native screens need from the native side: the
     * touched-view extractor that labels RN taps, and React Native's own containers as hosts
     * (hybrid mode on, {@code ReactActivity} and {@code ReactFragment} declared as React Native).
     *
     * It never sets the React Native platform, and {@code RNLuciqReactnativePackage} skips it too when
     * the native app already started Luciq, so the native app's screens keep their native platform.
     * Native apps on a recent SDK declare their React Native screens with
     * {@code Luciq.Builder.registerCrossPlatformHosts}.
     *
     * @param logLevel the React Native SDK's own log level. It does not change the native SDK's.
     */
    @ReactMethod
    public void attachToNativeApp(final String logLevel) {
        final int parsedLogLevel = ArgsRegistry.sdkLogLevels.getOrDefault(logLevel, LogLevel.ERROR);
        LuciqRNLogger.setLevel(parsedLogLevel);
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                try {
                    if (!Luciq.isBuilt()) {
                        LuciqRNLogger.e(LuciqRNDebugTags.CORE, "[attachToNativeApp] Luciq isn't running in the "
                                + "native app. Start it with Luciq.Builder in Application.onCreate, before React "
                                + "Native starts.");
                        return;
                    }
                    InstabugCore.setTouchedViewExtractorExtension(new RNTouchedViewExtractor());
                    RNLuciq.getInstance().registerReactHostsForNativeApp();
                    LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[attachToNativeApp] attached to the SDK started by the native app");
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.CORE, "[attachToNativeApp] failed", e);
                }
            }
        });
    }

    @ReactMethod
    public void setCodePushVersion(@Nullable final String version) {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[setCodePushVersion] called versionLen=" + (version == null ? 0 : version.length()) + ", present=" + (version != null));
                try {
                    Luciq.setCodePushVersion(version);
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.CORE, "[setCodePushVersion] failed", e);
                }
            }
        });
    }

    /**
     * Checks if the SDK is built or not.
     *
     * @param promise Promise that resolves with boolean indicating if enabled
     */
    @ReactMethod
    public void isBuilt(final Promise promise) {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[isBuilt] called");
                try {
                    boolean result = Luciq.isBuilt();
                    LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[isBuilt] success result=" + result);
                    promise.resolve(result);
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.CORE, "[isBuilt] failed", e);
                    promise.resolve(false);
                }
            }
        });
    }

    @ReactMethod
    public void setOverAirVersion(@Nullable final ReadableMap overAirVersion) {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[setOverAirVersion] called present=" + (overAirVersion != null));
                try {
                    Luciq.setOverAirVersion(overAirVersion.getString("version"),
                            ArgsRegistry.overAirUpdateService.get(overAirVersion.getString("service")));

                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.CORE, "[setOverAirVersion] failed", e);
                }
            }
        });
    }


    /**
     * Adds tag(s) to issues before sending them
     *
     * @param tags
     */
    @ReactMethod
    public void appendTags(final ReadableArray tags) {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[appendTags] called present=" + (tags != null));
                try {
                    Object[] objectArray = ArrayUtil.toArray(tags);
                    String[] stringArray = Arrays.copyOf(objectArray, objectArray.length, String[].class);
                    Luciq.addTags(stringArray);
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.CORE, "[appendTags] failed", e);
                }
            }
        });

    }

    /**
     * Change Locale of Luciq UI elements(defaults to English)
     *
     * @param luciqLocale
     */
    @ReactMethod
    public void setLocale(final String luciqLocale) {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[setLocale] called luciqLocale=" + luciqLocale);
                try {
                    final LuciqLocale parsedLocale = ArgsRegistry.locales
                            .getOrDefault(luciqLocale, LuciqLocale.ENGLISH);
                    final Locale locale = new Locale(parsedLocale.getCode(), parsedLocale.getCountry());
                    Luciq.setLocale(locale);
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.CORE, "[setLocale] failed", e);
                }
            }
        });
    }

    /**
     * The file at filePath will be uploaded along upcoming reports with the name
     * fileNameWithExtension
     *
     * @param fileUri               the file uri
     * @param fileNameWithExtension the file name with extension
     */
    @ReactMethod
    public void setFileAttachment(final String fileUri, final String fileNameWithExtension) {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[setFileAttachment] called fileUriLen=" + (fileUri == null ? 0 : fileUri.length()) + ", fileNameLen=" + (fileNameWithExtension == null ? 0 : fileNameWithExtension.length()));
                try {
                    File file = new File(fileUri);
                    if (file.exists()) {
                        Luciq.addFileAttachment(Uri.fromFile(file), fileNameWithExtension);
                    }
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.CORE, "[setFileAttachment] failed", e);
                }
            }
        });

    }

    /**
     * Adds specific user data that you need to be added to the reports
     *
     * @param userData
     */
    @ReactMethod
    public void setUserData(final String userData) {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[setUserData] called userDataLen=" + (userData == null ? 0 : userData.length()) + ", present=" + (userData != null));
                try {
                    Luciq.setUserData(userData);
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.CORE, "[setUserData] failed", e);
                }
            }
        });
    }


    /**
     * Gets tags.
     *
     * @return all tags added
     * @see #resetTags()
     */
    @ReactMethod
    public void getTags(final Promise promise) {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[getTags] called");
                WritableArray tagsArray = Arguments.createArray();
                try {
                    ArrayList<String> tags = Luciq.getTags();
                    for (int i = 0; i < tags.size(); i++) {
                        tagsArray.pushString(tags.get(i));
                    }
                    LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[getTags] success");
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.CORE, "[getTags] failed", e);
                }
                promise.resolve(tagsArray);
            }
        });
    }

    /**
     * Set the user identity.
     * Luciq will pre-fill the user email in reports.
     *
     * @param userEmail User's default email
     * @param userName  Username.
     * @param userId    User's ID
     */
    @ReactMethod
    public void identifyUser(
            final String userEmail,
            final String userName,
            @Nullable final String userId
    ) {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[identifyUser] called userEmailLen=" + (userEmail == null ? 0 : userEmail.length()) + ", userNameLen=" + (userName == null ? 0 : userName.length()) + ", userIdLen=" + (userId == null ? 0 : userId.length()) + ", userIdPresent=" + (userId != null));
                try {
                    // The arguments get re-ordered here to match the API signature.
                    Luciq.identifyUser(userName, userEmail, userId);
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.CORE, "[identifyUser] failed", e);
                }
            }
        });
    }

    /**
     * Reset ALL tags added
     */
    @ReactMethod
    public void resetTags() {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[resetTags] called");
                try {
                    Luciq.resetTags();
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.CORE, "[resetTags] failed", e);
                }
            }
        });
    }

    @ReactMethod
    public void logVerbose(final String message) {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[logVerbose] called messageLen=" + (message == null ? 0 : message.length()));
                try {
                    LuciqLog.v(message);
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.CORE, "[logVerbose] failed", e);
                }
            }
        });
    }

    @ReactMethod
    public void logDebug(final String message) {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[logDebug] called messageLen=" + (message == null ? 0 : message.length()));
                try {
                    LuciqLog.d(message);
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.CORE, "[logDebug] failed", e);
                }
            }
        });
    }

    @ReactMethod
    public void logInfo(final String message) {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[logInfo] called messageLen=" + (message == null ? 0 : message.length()));
                try {
                    LuciqLog.i(message);
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.CORE, "[logInfo] failed", e);
                }
            }
        });
    }

    @ReactMethod
    public void logError(final String message) {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[logError] called messageLen=" + (message == null ? 0 : message.length()));
                try {
                    LuciqLog.e(message);
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.CORE, "[logError] failed", e);
                }
            }
        });
    }

    @ReactMethod
    public void logWarn(final String message) {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[logWarn] called messageLen=" + (message == null ? 0 : message.length()));
                try {
                    LuciqLog.w(message);
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.CORE, "[logWarn] failed", e);
                }
            }
        });
    }

    /**
     * Clears Luciq internal log
     */
    @ReactMethod
    public void clearLogs() {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[clearLogs] called");
                try {
                    LuciqLog.clearLogs();
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.CORE, "[clearLogs] failed", e);
                }
            }
        });
    }

    /**
     * Sets user attribute to overwrite it's value or create a new one if it doesn't exist.
     *
     * @param key   the attribute
     * @param value the value
     */
    @ReactMethod
    public void setUserAttribute(final String key, final String value) {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[setUserAttribute] called keyLen=" + (key == null ? 0 : key.length()) + ", valueLen=" + (value == null ? 0 : value.length()));
                try {
                    Luciq.setUserAttribute(key, value);
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.CORE, "[setUserAttribute] failed", e);
                }
            }
        });
    }

    /**
     * Gets specific user attribute.
     *
     * @param key the attribute key as string
     * @return the desired user attribute
     */
    @ReactMethod
    public void getUserAttribute(final String key, final Promise promise) {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[getUserAttribute] called keyLen=" + (key == null ? 0 : key.length()) + ", present=" + (key != null));
                String userAttribute = "";
                try {
                    userAttribute = Luciq.getUserAttribute(key);
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.CORE, "[getUserAttribute] failed", e);
                }
                promise.resolve(userAttribute);
            }
        });
    }


    /**
     * Removes user attribute if exists.
     *
     * @param key the attribute key as string
     * @see #setUserAttribute(String, String)
     */
    @ReactMethod
    public void removeUserAttribute(final String key) {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[removeUserAttribute] called keyLen=" + (key == null ? 0 : key.length()) + ", present=" + (key != null));
                try {
                    Luciq.removeUserAttribute(key);
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.CORE, "[removeUserAttribute] failed", e);
                }
            }
        });
    }

    /**
     * Gets all saved user attributes.
     *
     * @return all user attributes as HashMap<String, String>
     */
    @ReactMethod
    public void getAllUserAttributes(final Promise promise) {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[getAllUserAttributes] called");
                WritableMap writableMap = Arguments.createMap();
                try {
                    HashMap<String, String> map = Luciq.getAllUserAttributes();
                    for (HashMap.Entry<String, String> entry : map.entrySet()) {
                        writableMap.putString(entry.getKey(), entry.getValue());
                    }
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.CORE, "[getAllUserAttributes] failed", e);
                }
                promise.resolve(writableMap);
            }
        });
    }

    /**
     * Clears all user attributes if exists.
     */
    @ReactMethod
    public void clearAllUserAttributes() {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[clearAllUserAttributes] called");
                try {
                    Luciq.clearAllUserAttributes();
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.CORE, "[clearAllUserAttributes] failed", e);
                }
            }
        });
    }

    /**
     * Sets LuciqSDK theme color.
     *
     * @param theme which is a constant String "light" or "dark"
     */
    @ReactMethod
    public void setColorTheme(final String theme) {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[setColorTheme] called themeLen=" + (theme == null ? 0 : theme.length()) + ", present=" + (theme != null));
                try {
                    final LuciqColorTheme colorTheme = ArgsRegistry.colorThemes
                            .getOrDefault(theme, LuciqColorTheme.LuciqColorThemeLight);
                    Luciq.setColorTheme(colorTheme);
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.CORE, "[setColorTheme] failed", e);
                }
            }
        });
    }

    /**
     * Overrides any of the strings shown in the SDK with custom ones.
     * Allows you to customize any of the strings shown to users in the SDK.
     *
     * @param string String value to override the default one.
     * @param key    Key of string to override.
     */
    @ReactMethod
    public void setString(final String string, final String key) {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[setString] called stringLen=" + (string == null ? 0 : string.length()) + ", keyLen=" + (key == null ? 0 : key.length()));
                try {
                    final LuciqCustomTextPlaceHolder.Key parsedKey = ArgsRegistry.placeholders.get(key);
                    placeHolders.set(parsedKey, string);
                    Luciq.setCustomTextPlaceHolders(placeHolders);
                } catch (java.lang.Exception exception) {
                    LuciqRNLogger.e(LuciqRNDebugTags.CORE, "[setString] failed", exception);
                }
            }
        });
    }

    /**
     * Sets the default value of the user's email to null and show email field and remove user
     * name from all reports
     * It also reset the chats on device and removes user attributes, user data and completed
     * surveys.
     */
    @ReactMethod
    public void logOut() {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[logOut] called");
                try {
                    Luciq.logoutUser();
                } catch (java.lang.Exception exception) {
                    LuciqRNLogger.e(LuciqRNDebugTags.CORE, "[logOut] failed", exception);
                }
            }
        });
    }

    /**
     * Logs a user event that happens through the lifecycle of the application.
     * Logged user events are going to be sent with each report, as well as at the end of a session.
     *
     * @param name Event name.
     * @param parameters User event parameters.
     */
    @ReactMethod
    public void logUserEvent(final String name, @Nullable final ReadableArray parameters) {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[logUserEvent] called nameLen=" + (name == null ? 0 : name.length()) + ", present=" + (name != null) + ", parametersCount=" + (parameters == null ? 0 : parameters.size()));
                try {
                    UserEventParam[] userEventParams = convertReadableArrayToUserEventParams(parameters);
                    if (userEventParams.length == 0) {
                        Luciq.logUserEvent(name);
                    } else {
                        Luciq.logUserEvent(name, userEventParams);
                    }
                } catch (java.lang.Exception exception) {
                    LuciqRNLogger.e(LuciqRNDebugTags.CORE, "[logUserEvent] failed", exception);
                }
            }
        });
    }

    private UserEventParam[] convertReadableArrayToUserEventParams(@Nullable ReadableArray parameters) {
        if (parameters == null || parameters.size() == 0) {
            return new UserEventParam[0];
        }

        List<UserEventParam> userEventParams = new ArrayList<>();
        for (int i = 0; i < parameters.size(); i++) {
            if (parameters.isNull(i) || parameters.getType(i) != ReadableType.Map) {
                continue;
            }
            ReadableMap parameter = parameters.getMap(i);
            String key = getUserEventParamString(parameter, "key");
            String value = getUserEventParamString(parameter, "value");
            if (key == null || value == null) {
                continue;
            }
            userEventParams.add(new UserEventParam(key, value));
        }

        return userEventParams.toArray(new UserEventParam[0]);
    }

    @Nullable
    private String getUserEventParamString(ReadableMap parameter, String field) {
        if (!parameter.hasKey(field) || parameter.isNull(field) || parameter.getType(field) != ReadableType.String) {
            return null;
        }
        return parameter.getString(field);
    }

    /**
     * Sets a block of code to be executed before sending each report.
     * This block is executed in the background before sending each report. Could
     * be used for attaching logs and extra data to reports.
     *
     */
    @ReactMethod
    public void setPreSendingHandler() {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.BUG_REPORTING, "[setPreSendingHandler] called");
                Luciq.onReportSubmitHandler(new Report.OnReportCreatedListener() {
                    @Override
                    public void onReportCreated(Report report) {
                        LuciqRNLogger.d(LuciqRNDebugTags.BUG_REPORTING, "[LuciqpreSendingHandler] emitted");
                        WritableMap reportParam = Arguments.createMap();
                        reportParam.putArray("tagsArray", convertArrayListToWritableArray(report.getTags()));
                        reportParam.putArray("consoleLogs", convertArrayListToWritableArray(report.getConsoleLog()));
                        reportParam.putString("userData", report.getUserData());
                        reportParam.putMap("userAttributes", convertFromHashMapToWriteableMap(report.getUserAttributes()));
                        reportParam.putMap("fileAttachments", convertFromHashMapToWriteableMap(report.getFileAttachments()));
                        sendEvent("LuciqpreSendingHandler", reportParam);
                        currentReport = report;
                    }
                });
            }
        });
    }

    /**
     * Detaches the handler previously set by {@link #setPreSendingHandler()}.
     */
    @ReactMethod
    public void unsetPreSendingHandler() {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.BUG_REPORTING, "[unsetPreSendingHandler] called");
                // The Android SDK setters carry no null contract, so detach by installing a
                // listener that emits nothing instead of passing null.
                Luciq.onReportSubmitHandler(new Report.OnReportCreatedListener() {
                    @Override
                    public void onReportCreated(Report report) {
                    }
                });
                currentReport = null;
            }
        });
    }

    /**
     * iOS-only: releases the report held open for the JS pre-sending handler. No-op on Android.
     */
    @ReactMethod
    public void completePreSendingHandler() {
    }

    protected static void clearCurrentReport() {
        currentReport = null;
    }

    @ReactMethod
    public void appendTagToReport(String tag) {
        LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[appendTagToReport] called tagLen=" + (tag == null ? 0 : tag.length()) + ", present=" + (tag != null));
        if (currentReport != null) {
            currentReport.addTag(tag);
        }
    }

    @ReactMethod
    public void appendConsoleLogToReport(String consoleLog) {
        LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[appendConsoleLogToReport] called consoleLogLen=" + (consoleLog == null ? 0 : consoleLog.length()) + ", present=" + (consoleLog != null));
        if (currentReport != null) {
            currentReport.appendToConsoleLogs(consoleLog);
        }
    }

    @ReactMethod
    public void setUserAttributeToReport(String key, String value) {
        LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[setUserAttributeToReport] called keyLen=" + (key == null ? 0 : key.length()) + ", valueLen=" + (value == null ? 0 : value.length()));
        if (currentReport != null) {
            currentReport.setUserAttribute(key, value);
        }
    }

    @ReactMethod
    public void logDebugToReport(String log) {
        LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[logDebugToReport] called logLen=" + (log == null ? 0 : log.length()) + ", present=" + (log != null));
        if (currentReport != null) {
            currentReport.logDebug(log);
        }
    }

    @ReactMethod
    public void logVerboseToReport(String log) {
        LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[logVerboseToReport] called logLen=" + (log == null ? 0 : log.length()) + ", present=" + (log != null));
        if (currentReport != null) {
            currentReport.logVerbose(log);
        }
    }

    @ReactMethod
    public void logWarnToReport(String log) {
        LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[logWarnToReport] called logLen=" + (log == null ? 0 : log.length()) + ", present=" + (log != null));
        if (currentReport != null) {
            currentReport.logWarn(log);
        }
    }

    @ReactMethod
    public void logErrorToReport(String log) {
        LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[logErrorToReport] called logLen=" + (log == null ? 0 : log.length()) + ", present=" + (log != null));
        if (currentReport != null) {
            currentReport.logError(log);
        }
    }

    @ReactMethod
    public void logInfoToReport(String log) {
        LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[logInfoToReport] called logLen=" + (log == null ? 0 : log.length()) + ", present=" + (log != null));
        if (currentReport != null) {
            currentReport.logInfo(log);
        }
    }

    @ReactMethod
    public void addFileAttachmentWithURLToReport(String urlString, String fileName) {
        LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[addFileAttachmentWithURLToReport] called url=" + LuciqRNLogger.redactUrl(urlString) + ", fileNameLen=" + (fileName == null ? 0 : fileName.length()));
        if (currentReport != null) {
            Uri uri = Uri.parse(urlString);
            currentReport.addFileAttachment(uri, fileName);
        }
    }

    @ReactMethod
    public void addFileAttachmentWithDataToReport(String data, String fileName) {
        LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[addFileAttachmentWithDataToReport] called dataLen=" + (data == null ? 0 : data.length()) + ", fileNameLen=" + (fileName == null ? 0 : fileName.length()));
        if (currentReport != null) {
            currentReport.addFileAttachment(data.getBytes(), fileName);
        }
    }

    private WritableMap convertFromHashMapToWriteableMap(HashMap hashMap) {
        WritableMap writableMap = new WritableNativeMap();
        for (int i = 0; i < hashMap.size(); i++) {
            Object key = hashMap.keySet().toArray()[i];
            Object value = hashMap.get(key);
            writableMap.putString((String) key, (String) value);
        }
        return writableMap;
    }

    private static JSONObject objectToJSONObject(Object object) {
        Object json = null;
        JSONObject jsonObject = null;
        try {
            json = new JSONTokener(object.toString()).nextValue();
        } catch (JSONException e) {
            LuciqRNLogger.e(LuciqRNDebugTags.CORE, "[objectToJSONObject] failed parsing JSON", e);
        }
        if (json instanceof JSONObject) {
            jsonObject = (JSONObject) json;
        } else if (json != null) {
            LuciqRNLogger.w(LuciqRNDebugTags.CORE, "[objectToJSONObject] parsed value not a JSONObject; actualType=" + json.getClass().getSimpleName());
        }
        return jsonObject;
    }

    private WritableArray convertArrayListToWritableArray(List arrayList) {
        WritableArray writableArray = new WritableNativeArray();

        for (int i = 0; i < arrayList.size(); i++) {
            Object object = arrayList.get(i);

            if (object instanceof String) {
                writableArray.pushString((String) object);
            } else {
                JSONObject jsonObject = objectToJSONObject(object);
                if (jsonObject == null) {
                    LuciqRNLogger.w(LuciqRNDebugTags.CORE, "[convertArrayListToWritableArray] skipping non-string entry at index=" + i + " (failed JSON conversion)");
                    continue;
                }
                writableArray.pushMap((WritableMap) jsonObject);
            }
        }

        return writableArray;

    }

    /**
     * Clears all Uris of the attached files.
     * The URIs which added via {@link Luciq#addFileAttachment} API not the physical files.
     */
    @ReactMethod
    public void clearFileAttachment() {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[clearFileAttachment] called");
                try {
                    Luciq.clearFileAttachment();
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.CORE, "[clearFileAttachment] failed", e);
                }
            }
        });
    }

    @ReactMethod
    public void setReproStepsConfig(final String bugMode, final String crashMode, final String sessionReplayMode) {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[setReproStepsConfig] called bugMode=" + bugMode + ", crashMode=" + crashMode + ", sessionReplayMode=" + sessionReplayMode);
                try {
                    final Integer resolvedBugMode = ArgsRegistry.reproModes.get(bugMode);
                    final Integer resolvedCrashMode = ArgsRegistry.reproModes.get(crashMode);
                    final Integer resolvedSessionReplayMode = ArgsRegistry.reproModes.get(sessionReplayMode);

                    final ReproConfigurations config = new ReproConfigurations.Builder()
                            .setIssueMode(IssueType.Bug, resolvedBugMode)
                            .setIssueMode(IssueType.Crash, resolvedCrashMode)
                            .setIssueMode(IssueType.SessionReplay, resolvedSessionReplayMode)
                            .build();

                    Luciq.setReproConfigurations(config);
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.CORE, "[setReproStepsConfig] failed", e);
                }
            }
        });
    }

    /**
     * Shows the welcome message in a specific mode.
     *
     * @param welcomeMessageMode An enum to set the welcome message mode to
     *                           live, or beta.
     */
    @ReactMethod
    public void showWelcomeMessageWithMode(final String welcomeMessageMode) {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[showWelcomeMessageWithMode] called welcomeMessageMode=" + welcomeMessageMode);
                try {
                    final WelcomeMessage.State parsedState = ArgsRegistry.welcomeMessageStates
                            .getOrDefault(welcomeMessageMode, WelcomeMessage.State.LIVE);
                    Luciq.showWelcomeMessage(parsedState);
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.CORE, "[showWelcomeMessageWithMode] failed", e);
                }
            }
        });
    }

    /**
     * Sets the welcome message mode to live, beta or disabled.
     *
     * @param welcomeMessageMode An enum to set the welcome message mode to
     *                           live, beta or disabled.
     */
    @ReactMethod
    public void setWelcomeMessageMode(final String welcomeMessageMode) {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[setWelcomeMessageMode] called welcomeMessageMode=" + welcomeMessageMode);
                try {
                    final WelcomeMessage.State parsedState = ArgsRegistry.welcomeMessageStates
                            .getOrDefault(welcomeMessageMode, WelcomeMessage.State.LIVE);
                    Luciq.setWelcomeMessageState(parsedState);
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.CORE, "[setWelcomeMessageMode] failed", e);
                }
            }
        });
    }

    @ReactMethod
    public void show() {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[show] called");
                Luciq.show();
            }
        });
    }

    /**
     * Enable/disable session profiler
     *
     * @param sessionProfilerEnabled desired state of the session profiler feature
     */
    @ReactMethod
    public void setSessionProfilerEnabled(final boolean sessionProfilerEnabled) {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[setSessionProfilerEnabled] called sessionProfilerEnabled=" + sessionProfilerEnabled);
                try {
                    if (sessionProfilerEnabled) {
                        Luciq.setSessionProfilerState(Feature.State.ENABLED);
                    } else {
                        Luciq.setSessionProfilerState(Feature.State.DISABLED);
                    }
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.CORE, "[setSessionProfilerEnabled] failed", e);
                }
            }
        });
    }

    @ReactMethod
    public void networkLogAndroid(final String url,
                                  final String requestBody,
                                  final String responseBody,
                                  final String method,
                                  final double responseCode,
                                  final String requestHeaders,
                                  final String responseHeaders,
                                  final double duration) {
        LuciqRNLogger.d(LuciqRNDebugTags.NETWORK, "[networkLogAndroid-Core] Received from JS: " + method + " " + LuciqRNLogger.redactUrl(url) + ", status=" + (int) responseCode + ", duration=" + (long) duration + "ms, reqBodyLen=" + (requestBody != null ? requestBody.length() : 0) + ", resBodyLen=" + (responseBody != null ? responseBody.length() : 0));
        try {
            final String date = String.valueOf(System.currentTimeMillis());

            NetworkLog networkLog = new NetworkLog();
            networkLog.setDate(date);
            networkLog.setUrl(url);
            networkLog.setMethod(method);
            networkLog.setResponseCode((int) responseCode);
            networkLog.setTotalDuration((long) duration);

            try {
                networkLog.setRequest(requestBody);
                networkLog.setResponse(responseBody);
                networkLog.setRequestHeaders(requestHeaders);
                networkLog.setResponseHeaders(responseHeaders);
            } catch (OutOfMemoryError | Exception exception) {
                LuciqRNLogger.e(LuciqRNDebugTags.NETWORK, "[networkLogAndroid-Core] OOM/Error setting log contents: " + exception.getMessage() + " for " + method + " " + LuciqRNLogger.redactUrl(url));
            }

            networkLog.insert();
            LuciqRNLogger.d(LuciqRNDebugTags.NETWORK, "[networkLogAndroid-Core] Successfully inserted NetworkLog: " + method + " " + LuciqRNLogger.redactUrl(url));
        } catch (OutOfMemoryError | Exception exception) {
            LuciqRNLogger.e(LuciqRNDebugTags.NETWORK, "[networkLogAndroid-Core] OOM/Error inserting network log: " + exception.getMessage() + " for " + method + " " + LuciqRNLogger.redactUrl(url));
        }
    }

    @UiThread
    @Nullable
    @VisibleForTesting
    View resolveReactView(final int reactTag) {
        try {
            final ReactApplicationContext reactContext = getReactApplicationContext();
            final UIManagerModule uiManagerModule = reactContext.getNativeModule(UIManagerModule.class);

            if (uiManagerModule == null) {
                UIManager uiNewManagerModule = UIManagerHelper.getUIManagerForReactTag(reactContext, reactTag);
                if (uiNewManagerModule != null) {
                    return uiNewManagerModule.resolveView(reactTag);
                }
                return null;
            }

            return uiManagerModule.resolveView(reactTag);
        } catch (Exception e) {
            return null;
        }
    }


    /**
     * How long addPrivateView waits for a view to be mounted: PRIVATE_VIEW_MAX_ATTEMPTS lookups,
     * PRIVATE_VIEW_RETRY_INTERVAL_MS apart (about one second).
     */
    @VisibleForTesting
    static final int PRIVATE_VIEW_MAX_ATTEMPTS = 60;
    @VisibleForTesting
    static final long PRIVATE_VIEW_RETRY_INTERVAL_MS = 16;

    /**
     * React tags whose addPrivateView is waiting for the native view to be mounted. A ref callback
     * runs when JavaScript commits a render, and with the new architecture the native view is mounted
     * afterwards on the main thread, so the first lookup often finds nothing. removePrivateView drops
     * a pending tag, so a view unmounted before it was found is never made private.
     * Only touched on the main thread.
     */
    private final Set<Integer> pendingPrivateViewTags = new HashSet<>();

    @ReactMethod
    public void addPrivateView(@Nullable final Double reactTag) {
        if (reactTag == null) {
            return;
        }
        final int tag = reactTag.intValue();
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.PRIVATE_VIEW, "[addPrivateView] called reactTag=" + reactTag);
                markPrivateView(tag, 0);
            }
        });
    }

    /** Main thread only. Retries until the view for {@code tag} is mounted, removed, or the wait ends. */
    @VisibleForTesting
    void markPrivateView(final int tag, final int attempt) {
        if (attempt > 0 && !pendingPrivateViewTags.contains(tag)) {
            // removePrivateView ran while the view was not mounted yet.
            return;
        }
        try {
            final View view = resolveReactView(tag);
            if (view != null) {
                pendingPrivateViewTags.remove(tag);
                Luciq.addPrivateViews(view);
                if (attempt > 0) {
                    LuciqRNLogger.d(LuciqRNDebugTags.PRIVATE_VIEW, "[addPrivateView] view for reactTag=" + tag + " found after " + attempt + " retries");
                }
                return;
            }
        } catch (Exception e) {
            LuciqRNLogger.e(LuciqRNDebugTags.PRIVATE_VIEW, "[addPrivateView] failed", e);
        }
        if (attempt + 1 >= PRIVATE_VIEW_MAX_ATTEMPTS) {
            pendingPrivateViewTags.remove(tag);
            LuciqRNLogger.e(LuciqRNDebugTags.PRIVATE_VIEW, "[addPrivateView] view not found for reactTag=" + tag + " (will NOT be masked)");
            return;
        }
        pendingPrivateViewTags.add(tag);
        privateViewRetryHandler().postDelayed(new Runnable() {
            @Override
            public void run() {
                markPrivateView(tag, attempt + 1);
            }
        }, PRIVATE_VIEW_RETRY_INTERVAL_MS);
    }

    @VisibleForTesting
    Handler privateViewRetryHandler() {
        return new Handler(Looper.getMainLooper());
    }

    @ReactMethod
    public void removePrivateView(@Nullable final Double reactTag) {
        if (reactTag == null) {
            return;
        }
        final int tag = reactTag.intValue();
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.PRIVATE_VIEW, "[removePrivateView] called reactTag=" + reactTag);
                pendingPrivateViewTags.remove(tag);
                try {
                    final View view = resolveReactView(tag);
                    if (view != null) {

                        Luciq.removePrivateViews(view);
                    }
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.PRIVATE_VIEW, "[removePrivateView] failed", e);
                }
            }
        });
    }

    /**
     * Reports that the screen name been changed (Current View).
     *
     * @param screenName string containing the screen name
     */
    @ReactMethod
    public void reportCurrentViewChange(final String screenName) {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.SCREEN_TRACKING, "[reportCurrentViewChange] called screenNameLen=" + (screenName == null ? 0 : screenName.length()) + ", present=" + (screenName != null));
                try {
                    Method method = getMethod(Class.forName("ai.luciq.library.Luciq"), "reportCurrentViewChange", String.class);
                    if (method != null) {
                        method.invoke(null, screenName);
                    }
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.SCREEN_TRACKING, "[reportCurrentViewChange] failed", e);
                }
            }
        });
    }

    /**
     * Reports that the screen has been changed (Repro Steps) the screen sent to this method will be the 'current view' on the dashboard
     *
     * @param screenName string containing the screen name
     * @param spanId     the span ID for screen loading tracking (nullable)
     */
    @ReactMethod
    public void reportScreenChange(final String screenName, @Nullable final String spanId) {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.SCREEN_TRACKING, "[reportScreenChange] called screenNameLen=" + (screenName == null ? 0 : screenName.length()) + ", present=" + (screenName != null) + ", spanIdPresent=" + (spanId != null));
                try {
                    Long uiTraceId = spanId != null ? Long.parseLong(spanId) : null;
                    Method method = getMethod(Class.forName("ai.luciq.library.Luciq"), "reportScreenChange", Bitmap.class, String.class, Long.class);
                    if (method != null) {
                        method.invoke(null, null, screenName, uiTraceId);
                    }
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.SCREEN_TRACKING, "[reportScreenChange] failed", e);
                }
            }
        });
    }


    @ReactMethod
    public void addFeatureFlags(final ReadableMap featureFlagsMap) {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.FEATURE_FLAGS, "[addFeatureFlags] called present=" + (featureFlagsMap != null));
                try {
                    Iterator<Map.Entry<String, Object>> iterator = featureFlagsMap.getEntryIterator();
                    ArrayList<LuciqFeatureFlag> featureFlags = new ArrayList<>();
                    while (iterator.hasNext()) {
                        Map.Entry<String, Object> item = iterator.next();
                        String variant = (String) item.getValue();
                        String name = item.getKey();
                        featureFlags.add(new LuciqFeatureFlag(name, variant.isEmpty() ? null : variant));
                    }
                    if (!featureFlags.isEmpty()) {
                        Luciq.addFeatureFlags(featureFlags);
                    }
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.FEATURE_FLAGS, "[addFeatureFlags] failed", e);
                }
            }
        });
    }

    @ReactMethod
    public void removeFeatureFlags(final ReadableArray featureFlags) {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.FEATURE_FLAGS, "[removeFeatureFlags] called present=" + (featureFlags != null));
                try {
                    ArrayList<String> stringArray = ArrayUtil.parseReadableArrayOfStrings(featureFlags);
                    Luciq.removeFeatureFlag(stringArray);
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.FEATURE_FLAGS, "[removeFeatureFlags] failed", e);
                }
            }
        });
    }

    @ReactMethod
    public void removeAllFeatureFlags() {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.FEATURE_FLAGS, "[removeAllFeatureFlags] called");
                try {
                    Luciq.removeAllFeatureFlags();
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.FEATURE_FLAGS, "[removeAllFeatureFlags] failed", e);
                }
            }
        });
    }

    @ReactMethod
    public void willRedirectToStore() {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[willRedirectToStore] called");
                try {
                    Luciq.willRedirectToStore();
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.CORE, "[willRedirectToStore] failed", e);
                }
            }
        });
    }

    /**
     * Register a listener for feature flags value change
     */
    @ReactMethod
    public void registerFeatureFlagsChangeListener() {
        LuciqRNLogger.d(LuciqRNDebugTags.FEATURE_FLAGS, "[registerFeatureFlagsChangeListener] Registering native feature flags listener");
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                try {
                    InternalCore.INSTANCE._setFeaturesStateListener(new FeaturesStateListener() {
                        @Override
                        public void invoke(@NonNull CoreFeaturesState featuresState) {
                            LuciqRNLogger.d(LuciqRNDebugTags.FEATURE_FLAGS, "[FeatureFlagsListener] Received update - W3CTraceID=" + featuresState.isW3CExternalTraceIdEnabled() + ", generatedHeader=" + featuresState.isAttachingGeneratedHeaderEnabled() + ", caughtHeader=" + featuresState.isAttachingCapturedHeaderEnabled() + ", networkBodyLimit=" + featuresState.getNetworkLogCharLimit());
                            WritableMap params = Arguments.createMap();
                            params.putBoolean("isW3ExternalTraceIDEnabled", featuresState.isW3CExternalTraceIdEnabled());
                            params.putBoolean("isW3ExternalGeneratedHeaderEnabled", featuresState.isAttachingGeneratedHeaderEnabled());
                            params.putBoolean("isW3CaughtHeaderEnabled", featuresState.isAttachingCapturedHeaderEnabled());
                            params.putInt("networkBodyLimit", featuresState.getNetworkLogCharLimit());

                            sendEvent(Constants.LCQ_ON_FEATURE_FLAGS_UPDATE_RECEIVED_CALLBACK, params);
                            LuciqRNLogger.d(LuciqRNDebugTags.FEATURE_FLAGS, "[FeatureFlagsListener] Sent event to JS: " + Constants.LCQ_ON_FEATURE_FLAGS_UPDATE_RECEIVED_CALLBACK);
                        }
                    });
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.FEATURE_FLAGS, "[registerFeatureFlagsChangeListener] Failed to register listener", e);
                }

            }

        });
    }


    /**
     * Get first time Value of W3ExternalTraceID flag
     */
    @ReactMethod
    public void isW3ExternalTraceIDEnabled(Promise promise) {
        LuciqRNLogger.d(LuciqRNDebugTags.NETWORK, "[isW3ExternalTraceIDEnabled] Querying native flag");
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                try {
                    boolean enabled = InternalCore.INSTANCE._isFeatureEnabled(CoreFeature.W3C_EXTERNAL_TRACE_ID);
                    LuciqRNLogger.d(LuciqRNDebugTags.NETWORK, "[isW3ExternalTraceIDEnabled] Result=" + enabled);
                    promise.resolve(enabled);
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.NETWORK, "[isW3ExternalTraceIDEnabled] Error querying flag", e);
                    promise.resolve(false);
                }

            }

        });
    }


    /**
     * Get first time Value of W3ExternalGeneratedHeader flag
     */
    @ReactMethod
    public void isW3ExternalGeneratedHeaderEnabled(Promise promise) {
        LuciqRNLogger.d(LuciqRNDebugTags.NETWORK, "[isW3ExternalGeneratedHeaderEnabled] Querying native flag");
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                try {
                    boolean enabled = InternalCore.INSTANCE._isFeatureEnabled(CoreFeature.W3C_ATTACHING_GENERATED_HEADER);
                    LuciqRNLogger.d(LuciqRNDebugTags.NETWORK, "[isW3ExternalGeneratedHeaderEnabled] Result=" + enabled);
                    promise.resolve(enabled);
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.NETWORK, "[isW3ExternalGeneratedHeaderEnabled] Error querying flag", e);
                    promise.resolve(false);
                }

            }

        });
    }

    /**
     * Get first time Value of W3CaughtHeader flag
     */
    @ReactMethod
    public void isW3CaughtHeaderEnabled(Promise promise) {
        LuciqRNLogger.d(LuciqRNDebugTags.NETWORK, "[isW3CaughtHeaderEnabled] Querying native flag");
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                try {
                    boolean enabled = InternalCore.INSTANCE._isFeatureEnabled(CoreFeature.W3C_ATTACHING_CAPTURED_HEADER);
                    LuciqRNLogger.d(LuciqRNDebugTags.NETWORK, "[isW3CaughtHeaderEnabled] Result=" + enabled);
                    promise.resolve(enabled);
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.NETWORK, "[isW3CaughtHeaderEnabled] Error querying flag", e);
                    promise.resolve(false);
                }

            }

        });
    }


    /**
     * Map between the exported JS constant and the arg key in {@link ArgsRegistry}.
     * The constant name and the arg key should match to be able to resolve the
     * constant with its actual value from the {@link ArgsRegistry} maps.
     * <p>
     * This is a workaround, because RN cannot resolve enums in the constants map.
     */
    @Override
    public Map<String, Object> getConstants() {
        final Map<String, Object> args = ArgsRegistry.getAll();
        final Map<String, Object> constants = new HashMap<>();

        for (String key : args.keySet()) {
            constants.put(key, key);
        }

        return constants;
    }


    @ReactMethod
    public void setOnFeaturesUpdatedListener() {
        LuciqRNLogger.d(LuciqRNDebugTags.FEATURE_FLAGS, "[setOnFeaturesUpdatedListener] called");
        InternalCore.INSTANCE._setOnFeaturesUpdatedListener(new OnFeaturesUpdatedListener() {
            @Override
            public void invoke() {
                final boolean cpNativeInterceptionEnabled = InternalAPM._isFeatureEnabledCP(CP_NATIVE_INTERCEPTION_ENABLED, "");
                final boolean hasAPMPlugin = InternalAPM._isFeatureEnabledCP(APM_NETWORK_PLUGIN_INSTALLED, "");

                LuciqRNLogger.d(LuciqRNDebugTags.FEATURE_FLAGS, "[OnFeaturesUpdated] emitted cpNativeInterceptionEnabled=" + cpNativeInterceptionEnabled + " hasAPMPlugin=" + hasAPMPlugin);
                WritableMap params = Arguments.createMap();
                params.putBoolean("cpNativeInterceptionEnabled", cpNativeInterceptionEnabled);
                params.putBoolean("hasAPMPlugin", hasAPMPlugin);
                sendEvent(Constants.LCQ_ON_FEATURES_UPDATED_CALLBACK, params);
            }
        });
    }

    /**
     * Enables or disables capturing network body.
     *
     * @param isEnabled A boolean to enable/disable capturing network body.
     */
    @ReactMethod
    public void setNetworkLogBodyEnabled(final boolean isEnabled) {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.NETWORK, "[setNetworkLogBodyEnabled] called isEnabled=" + isEnabled);
                try {
                    Luciq.setNetworkLogBodyEnabled(isEnabled);
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.NETWORK, "[setNetworkLogBodyEnabled] failed", e);
                }
            }
        });
    }

    /**
     * Sets the auto mask screenshots types.
     *
     * @param autoMaskingTypes The masking type to be applied.
     */
    @ReactMethod
    public void enableAutoMasking(@NonNull ReadableArray autoMaskingTypes) {
        MainThreadHandler.runOnMainThread(new Runnable() {

            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.PRIVATE_VIEW, "[enableAutoMasking] called typesCount=" + autoMaskingTypes.size());
                int[] autoMassingTypesArray = new int[autoMaskingTypes.size()];
                for (int i = 0; i < autoMaskingTypes.size(); i++) {
                    String key = autoMaskingTypes.getString(i);

                    autoMassingTypesArray[i] = ArgsRegistry.autoMaskingTypes.get(key);

                }

                Luciq.setAutoMaskScreenshotsTypes(autoMassingTypesArray);
            }

        });
    }

    /**
     * Get network body size limit
     */
    @ReactMethod
    public void getNetworkBodyMaxSize(Promise promise) {
        LuciqRNLogger.d(LuciqRNDebugTags.NETWORK, "[getNetworkBodyMaxSize] Querying network body size limit");
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                try {
                    Object limit = InternalCore.INSTANCE.get_networkLogCharLimit();
                    LuciqRNLogger.d(LuciqRNDebugTags.NETWORK, "[getNetworkBodyMaxSize] Result=" + limit);
                    promise.resolve(limit);
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.NETWORK, "[getNetworkBodyMaxSize] Error querying limit", e);
                    promise.resolve(false);
                }
            }
        });
    }

    // iOS-only stubs; present to satisfy TurboModule spec contract.
    @ReactMethod
    public void setTrackUserSteps(final boolean isEnabled) {}

    @ReactMethod
    public void setLCQLogPrintsToConsole(final boolean printsToConsole) {}

    @ReactMethod
    public void setNetworkLoggingEnabled(final boolean isEnabled) {}

    @ReactMethod
    public void setPrimaryColor(@Nullable final Double color) {}

    @ReactMethod
    public void networkLogIOS(
            String url,
            String method,
            @Nullable String requestBody,
            double requestBodySize,
            @Nullable String responseBody,
            double responseBodySize,
            double responseCode,
            ReadableMap requestHeaders,
            ReadableMap responseHeaders,
            String contentType,
            String errorDomain,
            double errorCode,
            double startTime,
            double duration,
            @Nullable String gqlQueryName,
            @Nullable String serverErrorMessage,
            ReadableMap w3cExternalTraceAttributes) {}

    @ReactMethod(isBlockingSynchronousMethod = true)
    public WritableMap getAllConstants() {
        final WritableMap out = Arguments.createMap();
        for (Map.Entry<String, Object> entry : getConstants().entrySet()) {
            final String key = entry.getKey();
            final Object value = entry.getValue();
            if (value == null) {
                out.putNull(key);
            } else if (value instanceof String) {
                out.putString(key, (String) value);
            } else if (value instanceof Boolean) {
                out.putBoolean(key, (Boolean) value);
            } else if (value instanceof Integer) {
                out.putInt(key, (Integer) value);
            } else if (value instanceof Number) {
                out.putDouble(key, ((Number) value).doubleValue());
            } else {
                out.putString(key, value.toString());
            }
        }
        return out;
    }

     /**
         * Sets current App variant
         *
         * @param appVariant The app variant name .
         */
       @ReactMethod
        public void setAppVariant(@NonNull String appVariant) {
            LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[setAppVariant] called appVariantLen=" + appVariant.length());
            try {
                Luciq.setAppVariant(appVariant);

        } catch (Exception e) {
            LuciqRNLogger.e(LuciqRNDebugTags.CORE, "[setAppVariant] failed", e);
        }
    }

    /**
     * Enables or disables WebView monitoring.
     *
     * @param isEnabled A boolean to enable/disable WebView monitoring.
     */
    @ReactMethod
    public void setWebViewMonitoringEnabled(final boolean isEnabled) {
        LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[setWebViewMonitoringEnabled] called isEnabled=" + isEnabled);
        try {
            Luciq.setWebViewMonitoringEnabled(isEnabled);
        } catch (Exception e) {
            LuciqRNLogger.e(LuciqRNDebugTags.CORE, "[setWebViewMonitoringEnabled] failed", e);
        }
    }

    /**
     * Enables or disables WebView network tracking.
     *
     * @param isEnabled A boolean to enable/disable WebView network tracking.
     */
    @ReactMethod
    public void setWebViewNetworkTrackingEnabled(final boolean isEnabled) {
        LuciqRNLogger.d(LuciqRNDebugTags.NETWORK, "[setWebViewNetworkTrackingEnabled] called isEnabled=" + isEnabled);
        try {
            Luciq.setWebViewNetworkTrackingEnabled(isEnabled);
        } catch (Exception e) {
            LuciqRNLogger.e(LuciqRNDebugTags.NETWORK, "[setWebViewNetworkTrackingEnabled] failed", e);
        }
    }

    /**
     * Enables or disables WebView user interactions tracking.
     *
     * @param isEnabled A boolean to enable/disable WebView user interactions tracking.
     */
    @ReactMethod
    public void setWebViewUserInteractionsTrackingEnabled(final boolean isEnabled) {
        LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[setWebViewUserInteractionsTrackingEnabled] called isEnabled=" + isEnabled);
        try {
            Luciq.setWebViewUserInteractionsTrackingEnabled(isEnabled);
        } catch (Exception e) {
            LuciqRNLogger.e(LuciqRNDebugTags.CORE, "[setWebViewUserInteractionsTrackingEnabled] failed", e);
        }
    }

    /**
     * Sets the theme for Luciq using a configuration object.
     *
     * @param themeConfig A ReadableMap containing theme properties such as colors, fonts, and text styles.
     */
    @ReactMethod
    public void setTheme(final ReadableMap themeConfig) {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[setTheme] called present=" + (themeConfig != null));
                try {
                    ai.luciq.library.model.LuciqTheme.Builder builder = new ai.luciq.library.model.LuciqTheme.Builder();

                    // Apply colors
                    applyColorIfPresent(themeConfig, builder, "primaryColor", (themeBuilder, color) -> themeBuilder.setPrimaryColor(color));
                    applyColorIfPresent(themeConfig, builder, "secondaryTextColor", (themeBuilder, color) -> themeBuilder.setSecondaryTextColor(color));
                    applyColorIfPresent(themeConfig, builder, "primaryTextColor", (themeBuilder, color) -> themeBuilder.setPrimaryTextColor(color));
                    applyColorIfPresent(themeConfig, builder, "titleTextColor", (themeBuilder, color) -> themeBuilder.setTitleTextColor(color));
                    applyColorIfPresent(themeConfig, builder, "backgroundColor", (themeBuilder, color) -> themeBuilder.setBackgroundColor(color));

                    // Apply text styles
                    applyTextStyleIfPresent(themeConfig, builder, "primaryTextStyle", (themeBuilder, style) -> themeBuilder.setPrimaryTextStyle(style));
                    applyTextStyleIfPresent(themeConfig, builder, "secondaryTextStyle", (themeBuilder, style) -> themeBuilder.setSecondaryTextStyle(style));
                    applyTextStyleIfPresent(themeConfig, builder, "ctaTextStyle", (themeBuilder, style) -> themeBuilder.setCtaTextStyle(style));
                    setFontIfPresent(themeConfig, builder, "primaryFontPath", "primaryFontAsset", "primary");
                    setFontIfPresent(themeConfig, builder, "secondaryFontPath", "secondaryFontAsset", "secondary");
                    setFontIfPresent(themeConfig, builder, "ctaFontPath", "ctaFontAsset", "CTA");

                    LuciqTheme theme = builder.build();
                    Luciq.setTheme(theme);

                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.CORE, "[setTheme] failed", e);
                }
            }
        });
    }

    /**
     * Retrieves a color value from the ReadableMap.
     *
     * @param map The ReadableMap object.
     * @param key The key to look for.
     * @return The parsed color as an integer, or black if missing or invalid.
     */
    private int getColor(ReadableMap map, String key) {
        try {
            if (map != null && map.hasKey(key) && !map.isNull(key)) {
                String colorString = map.getString(key);
                return Color.parseColor(colorString);
            }
        } catch (Exception e) {
            LuciqRNLogger.e(LuciqRNDebugTags.CORE, "[getColor] failed parsing color key=" + key, e);
        }
        return Color.BLACK;
    }

    /**
     * Retrieves a text style from the ReadableMap.
     *
     * @param map The ReadableMap object.
     * @param key The key to look for.
     * @return The corresponding Typeface style, or Typeface.NORMAL if missing or invalid.
     */
    private int getTextStyle(ReadableMap map, String key) {
        try {
            if (map != null && map.hasKey(key) && !map.isNull(key)) {
                String style = map.getString(key);
                switch (style.toLowerCase()) {
                    case "bold":
                        return Typeface.BOLD;
                    case "italic":
                        return Typeface.ITALIC;
                    case "bold_italic":
                        return Typeface.BOLD_ITALIC;
                    case "normal":
                    default:
                        return Typeface.NORMAL;
                }
            }
        } catch (Exception e) {
            LuciqRNLogger.e(LuciqRNDebugTags.CORE, "[getTextStyle] failed parsing style key=" + key, e);
        }
        return Typeface.NORMAL;
    }


    /**
     * Applies a color to the theme builder if present in the configuration.
     *
     * @param themeConfig The theme configuration map
     * @param builder     The theme builder
     * @param key         The configuration key
     * @param setter      The color setter function
     */
    private void applyColorIfPresent(ReadableMap themeConfig, ai.luciq.library.model.LuciqTheme.Builder builder,
                                     String key, java.util.function.BiConsumer<ai.luciq.library.model.LuciqTheme.Builder, Integer> setter) {
        if (themeConfig.hasKey(key)) {
            int color = getColor(themeConfig, key);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                setter.accept(builder, color);
            }
        }
    }

    /**
     * Applies a text style to the theme builder if present in the configuration.
     *
     * @param themeConfig The theme configuration map
     * @param builder     The theme builder
     * @param key         The configuration key
     * @param setter      The text style setter function
     */
    private void applyTextStyleIfPresent(ReadableMap themeConfig, ai.luciq.library.model.LuciqTheme.Builder builder,
                                         String key, java.util.function.BiConsumer<ai.luciq.library.model.LuciqTheme.Builder, Integer> setter) {
        if (themeConfig.hasKey(key)) {
            int style = getTextStyle(themeConfig, key);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                setter.accept(builder, style);
            }
        }
    }

    /**
     * Sets a font on the theme builder if the font configuration is present in the theme config.
     *
     * @param themeConfig The theme configuration map
     * @param builder     The theme builder
     * @param fileKey     The key for font file path
     * @param assetKey    The key for font asset path
     * @param fontType    The type of font (for logging purposes)
     */
    private void setFontIfPresent(ReadableMap themeConfig, ai.luciq.library.model.LuciqTheme.Builder builder,
                                  String fileKey, String assetKey, String fontType) {
        if (themeConfig.hasKey(fileKey) || themeConfig.hasKey(assetKey)) {
            Typeface typeface = getTypeface(themeConfig, fileKey, assetKey);
            if (typeface != null) {
                switch (fontType) {
                    case "primary":
                        builder.setPrimaryTextFont(typeface);
                        break;
                    case "secondary":
                        builder.setSecondaryTextFont(typeface);
                        break;
                    case "CTA":
                        builder.setCtaTextFont(typeface);
                        break;
                }
            } else {
                LuciqRNLogger.e(LuciqRNDebugTags.CORE, "[setTheme] failed to load " + fontType + " font");
            }
        }
    }

    /**
     * Loads a Typeface from a file path.
     *
     * @param fileName The filename to load
     * @return The loaded Typeface or null if failed
     */
    private Typeface loadTypefaceFromFile(String fileName) {
        try {
            Typeface typeface = Typeface.create(fileName, Typeface.NORMAL);
            if (typeface != null && !typeface.equals(Typeface.DEFAULT)) {
                return typeface;
            }
        } catch (Exception e) {
            LuciqRNLogger.e(LuciqRNDebugTags.CORE, "[loadTypefaceFromFile] failed loading typeface", e);
        }
        return null;
    }

    /**
     * Loads a Typeface from assets.
     *
     * @param fileName The filename in assets/fonts/ directory
     * @return The loaded Typeface or null if failed
     */
    private Typeface loadTypefaceFromAssets(String fileName) {
        try {
            return Typeface.createFromAsset(getReactApplicationContext().getAssets(), "fonts/" + fileName);
        } catch (Exception e) {
            LuciqRNLogger.e(LuciqRNDebugTags.CORE, "[loadTypefaceFromAssets] failed loading typeface from assets", e);
            return null;
        }
    }

    private Typeface getTypeface(ReadableMap map, String fileKey, String assetKey) {
        try {
            if (fileKey != null && map.hasKey(fileKey) && !map.isNull(fileKey)) {
                String fontPath = map.getString(fileKey);
                String fileName = getFileName(fontPath);

                // Try loading from file first
                Typeface typeface = loadTypefaceFromFile(fileName);
                if (typeface != null) {
                    return typeface;
                }

                // Try loading from assets
                typeface = loadTypefaceFromAssets(fileName);
                if (typeface != null) {
                    return typeface;
                }
            }

            if (assetKey != null && map.hasKey(assetKey) && !map.isNull(assetKey)) {
                String assetPath = map.getString(assetKey);
                String fileName = getFileName(assetPath);
                return loadTypefaceFromAssets(fileName);
            }
        } catch (Exception e) {
            LuciqRNLogger.e(LuciqRNDebugTags.CORE, "[getTypeface] failed resolving typeface fileKey=" + fileKey + " assetKey=" + assetKey, e);
        }

        return Typeface.DEFAULT;
    }

    /**
     * Extracts the filename from a path, removing any directory prefixes.
     *
     * @param path The full path to the file
     * @return Just the filename with extension
     */
    private String getFileName(String path) {
        if (path == null || path.isEmpty()) {
            return path;
        }

        int lastSeparator = Math.max(path.lastIndexOf('/'), path.lastIndexOf('\\'));
        if (lastSeparator >= 0 && lastSeparator < path.length() - 1) {
            return path.substring(lastSeparator + 1);
        }

        return path;
    }

    /**
     * Enables or disables displaying in full-screen mode, hiding the status and navigation bars.
     *
     * @param isEnabled A boolean to enable/disable setFullscreen.
     */
    @ReactMethod
    public void setFullscreen(final boolean isEnabled) {
        MainThreadHandler.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                LuciqRNLogger.d(LuciqRNDebugTags.CORE, "[setFullscreen] called isEnabled=" + isEnabled);
                try {
                    Luciq.setFullscreen(isEnabled);
                } catch (Exception e) {
                    LuciqRNLogger.e(LuciqRNDebugTags.CORE, "[setFullscreen] failed", e);
                }
            }
        });
    }
}
