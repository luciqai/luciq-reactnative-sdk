package ai.luciq.reactlibrary;

import android.content.ContentResolver;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Looper;
import android.util.Log;

import com.facebook.react.bridge.Arguments;
import com.facebook.react.bridge.JavaOnlyArray;
import com.facebook.react.bridge.JavaOnlyMap;
import com.facebook.react.bridge.Promise;
import com.facebook.react.bridge.ReactApplicationContext;
import com.facebook.react.bridge.ReadableMap;
import com.facebook.react.bridge.WritableMap;

import ai.luciq.bug.BugReporting;
import ai.luciq.bug.customreport.CustomReport;
import ai.luciq.bug.customreport.CustomReportResult;
import ai.luciq.bug.customreport.EmailRequirement;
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
import ai.luciq.library.Feature;
import ai.luciq.library.OnSdkDismissCallback;
import ai.luciq.library.extendedbugreport.ExtendedBugReport;
import ai.luciq.library.invocation.LuciqInvocationEvent;
import ai.luciq.library.invocation.OnInvokeCallback;
import ai.luciq.library.invocation.util.LuciqVideoRecordingButtonPosition;
import ai.luciq.reactlibrary.utils.LuciqUtil;
import ai.luciq.reactlibrary.utils.MainThreadHandler;


import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedConstruction;
import org.mockito.MockedStatic;
import org.mockito.internal.verification.VerificationModeFactory;
import org.mockito.invocation.InvocationOnMock;
import org.mockito.stubbing.Answer;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.function.Consumer;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.argThat;

public class RNLuciqBugReportingModuleTest {

    private final ReactApplicationContext reactContext = mock(ReactApplicationContext.class);
    private RNLuciqBugReportingModule bugReportingModule = spy(new RNLuciqBugReportingModule(reactContext));
    private final static ScheduledExecutorService mainThread = Executors.newSingleThreadScheduledExecutor();

    // Mock Objects
    private MockedStatic<Looper> mockLooper;
    private MockedStatic<Log> mockLog;
    private MockedStatic <MainThreadHandler> mockMainThreadHandler;
    private MockedStatic <BugReporting> mockBugReporting;
    private MockedStatic <LuciqUtil> mockLuciqUtil;

    @Before
    public void mockMainThreadHandler() throws Exception {
        // Mock static functions
        mockLog = mockStatic(Log.class);
        mockBugReporting = mockStatic(BugReporting.class);
        mockLooper = mockStatic(Looper.class);
        mockMainThreadHandler = mockStatic(MainThreadHandler.class);
        mockLuciqUtil = mockStatic(LuciqUtil.class);

        // Mock Looper class
        Looper mockMainThreadLooper = mock(Looper.class);
        when(Looper.getMainLooper()).thenReturn(mockMainThreadLooper);

        // Override runOnMainThread
        Answer<Boolean> handlerPostAnswer = new Answer<Boolean>() {
            @Override
            public Boolean answer(InvocationOnMock invocation) throws Throwable {
                invocation.getArgument(0, Runnable.class).run();
                return true;
            }
        };
        doAnswer(handlerPostAnswer).when(MainThreadHandler.class);
        MainThreadHandler.runOnMainThread(any(Runnable.class));
    }
    @After
    public void tearDown() {
        // Remove static mocks
        mockLog.close();
        mockLooper.close();
        mockMainThreadHandler.close();
        mockBugReporting.close();
        mockLuciqUtil.close();
    }

    /********BugReporting*********/


    @Test
    public void givenShakingThreshold$setShakingThresholdForAndroid_whenQuery_thenShouldCallNativeApiWithShakingThreshold() {
        // given
        int shakingThreshold = 30;
        // when
        bugReportingModule.setShakingThresholdForAndroid(shakingThreshold);
        // then
        verify(BugReporting.class,VerificationModeFactory.times(1));
        BugReporting.setShakingThreshold(shakingThreshold);
    }

    @Test
    public void givenFalse$setBugReportingEnabled_whenQuery_thenShouldCallNativeApiWithDisabled() {
        // given

        // when
        bugReportingModule.setEnabled(false);
        // then
        verify(BugReporting.class,VerificationModeFactory.times(1));

        BugReporting.setState(Feature.State.DISABLED);
    }

    @Test
    public void givenTrue$setBugReportingEnabled_whenQuery_thenShouldCallNativeApiWithEnabled() {
        // given

        // when
        bugReportingModule.setEnabled(true);
        // then
        verify(BugReporting.class,VerificationModeFactory.times(1));

        BugReporting.setState(Feature.State.ENABLED);
    }

    @Test
    public void givenIsEnabled$setAutoScreenRecordingEnabled_whenQuery_thenShouldCallNativeApiWithIsEnabled() {
        // given

        // when
        bugReportingModule.setAutoScreenRecordingEnabled(true);
        // then
        verify(BugReporting.class,VerificationModeFactory.times(1));

        BugReporting.setAutoScreenRecordingEnabled(true);
    }

    @Test
    public void givenTrue$setViewHierarchyEnabled_whenQuery_shouldCallNativeApiWithEnabled() {
        // given

        // when
        bugReportingModule.setViewHierarchyEnabled(true);
        // then
        verify(BugReporting.class,VerificationModeFactory.times(1));

        BugReporting.setViewHierarchyState(Feature.State.ENABLED);
    }

    @Test
    public void givenFalse$setViewHierarchyEnabled_whenQuery_shouldCallNativeApiWithDisabled() {
        // given

        // when
        bugReportingModule.setViewHierarchyEnabled(false);
        // then
        verify(BugReporting.class,VerificationModeFactory.times(1));

        BugReporting.setViewHierarchyState(Feature.State.DISABLED);
    }

    @Test
    public void givenBooleanArgs$setEnabledAttachmentTypes_whenQuery_shouldCallNativeApiWithBooleanArgs() {
        // given

        // when
        bugReportingModule.setEnabledAttachmentTypes(true, true, false, true);
        // then
        verify(BugReporting.class,VerificationModeFactory.times(1));

        BugReporting.setAttachmentTypesEnabled(true, true, false, true);
    }

    @Test
    public void givenExtendedBugReportMode$setExtendedBugReportMode_whenQuery_thenShouldCallNativeApiWithArgs() {
        // given
        Map<String, ExtendedBugReport.State> args = ArgsRegistry.extendedBugReportStates;

        // when
        for (String strExtendedBugReportMode : args.keySet()) {
            bugReportingModule.setExtendedBugReportMode(strExtendedBugReportMode);
        }

        // then
        for (ExtendedBugReport.State extendedBugReportMode : args.values()) {
            verify(BugReporting.class,VerificationModeFactory.times(1));
            BugReporting.setExtendedBugReportState(extendedBugReportMode);
        }
    }

    @Test
    public void givenInvocationEvent$setInvocationEvents_whenQuery_thenShouldCallNativeApiWithArgs() {
        // given
        final Map<String,LuciqInvocationEvent> args = ArgsRegistry.invocationEvents;
        final String[] keysArray = args.keySet().toArray(new String[0]);
        JavaOnlyArray actualArray = new JavaOnlyArray();
        for (String key : keysArray) {
            actualArray.pushString(key);
        }

        // when
        bugReportingModule.setInvocationEvents(actualArray);

        // then
        verify(BugReporting.class,VerificationModeFactory.times(1));
        BugReporting.setInvocationEvents(args.values().toArray(new LuciqInvocationEvent[0]));
    }

    @Test
    public void givenOptions$setOptions_whenQuery_thenShouldCallNativeApiWithArgs() {
        // given
        final Map<String, Integer> args = ArgsRegistry.invocationOptions;
        final String[] keysArray = args.keySet().toArray(new String[0]);
        JavaOnlyArray actualArray = new JavaOnlyArray();
        actualArray.pushString(keysArray[0]);
        actualArray.pushString(keysArray[1]);

        // when
        bugReportingModule.setOptions(actualArray);

        // then
        verify(BugReporting.class,VerificationModeFactory.times(1));
        int option1 = args.get(keysArray[0]);
        int option2 = args.get(keysArray[1]);
        BugReporting.setOptions(option1);
        verify(BugReporting.class,VerificationModeFactory.times(1));
        BugReporting.setOptions(option2);
    }

    @Test
    public void given$setOnInvokeHandler_whenQuery_thenShouldSetNativeCallback() {
        // when
        mockBugReporting.when(() -> BugReporting.setOnInvokeCallback(any(OnInvokeCallback.class)))
                .thenAnswer(new Answer<Object>() {
                    @Override
                    public Object answer(InvocationOnMock invocation) {
                        ((OnInvokeCallback) invocation.getArguments()[0]).onInvoke();
                        return null;
                    }
                });

        bugReportingModule.setOnInvokeHandler();

        // then
        verify(bugReportingModule).sendEvent(Constants.LCQ_PRE_INVOCATION_HANDLER, null);
    }


    @Test
    public void given$setOnSDKDismissedHandler_whenQuery_thenShouldSetNativeCallback() {
        // given
        MockedStatic mockArgument = mockStatic(Arguments.class);
        MockedStatic mockReactApplicationContext = mockStatic(ReactApplicationContext.class);

        // when
        when(Arguments.createMap()).thenReturn(new JavaOnlyMap());
        mockBugReporting.when(() -> BugReporting.setOnDismissCallback(any(OnSdkDismissCallback.class))).thenAnswer(new Answer() {
            public Object answer(InvocationOnMock invocation) {
                ((OnSdkDismissCallback) invocation.getArguments()[0])
                        .call(OnSdkDismissCallback.DismissType.CANCEL, OnSdkDismissCallback.ReportType.BUG);
                return null;
            }});
        bugReportingModule.setOnSDKDismissedHandler();

        // then
        WritableMap params = new JavaOnlyMap();
        params.putString("dismissType", OnSdkDismissCallback.DismissType.CANCEL.toString());
        params.putString("reportType", OnSdkDismissCallback.ReportType.BUG.toString());
        verify(bugReportingModule).sendEvent(Constants.LCQ_POST_INVOCATION_HANDLER, params);
        mockArgument.close();
        mockReactApplicationContext.close();
    }

    @Test
    public void givenArray$setReportTypes_whenQuery_thenShouldCallNativeApiWithEnumArgs() {
        // given
        final Map<String, Integer> args = ArgsRegistry.reportTypes;
        final String[] keysArray = args.keySet().toArray(new String[0]);
        JavaOnlyArray actualArray = new JavaOnlyArray();
        actualArray.pushString(keysArray[0]);
        actualArray.pushString(keysArray[1]);

        // when
        bugReportingModule.setReportTypes(actualArray);

        // then
        verify(BugReporting.class,VerificationModeFactory.times(1));

        int type1 = args.get(keysArray[0]);
        int type2 = args.get(keysArray[1]);
        BugReporting.setReportTypes(type1, type2);
    }

    @Test
    public void givenString$setVideoRecordingFloatingButtonPosition_whenQuery_thenShouldCallNativeApi() {
        // given
        final Map<String,LuciqVideoRecordingButtonPosition> args = ArgsRegistry.recordButtonPositions;
        final String[] keysArray = args.keySet().toArray(new String[0]);

        // when
        bugReportingModule.setVideoRecordingFloatingButtonPosition(keysArray[0]);

        // then
        verify(BugReporting.class,VerificationModeFactory.times(1));
       LuciqVideoRecordingButtonPosition position = (LuciqVideoRecordingButtonPosition) args.get(keysArray[0]);
        BugReporting.setVideoRecordingFloatingButtonPosition(position);
    }

    @Test
    public void givenArgs$showBugReportingWithReportTypeAndOptions_whenQuery_thenShouldCallNativeApiWithEnums() {
        // given
        final Map<String, Integer> optionsArgs = ArgsRegistry.invocationOptions;
        final Map<String, Integer> reportTypeArgs = ArgsRegistry.reportTypes;
        final String[] keysArray = optionsArgs.keySet().toArray(new String[0]);
        final String[] reportTypeKeys = reportTypeArgs.keySet().toArray(new String[0]);
        JavaOnlyArray actualArray = new JavaOnlyArray();
        actualArray.pushString(keysArray[0]);
        actualArray.pushString(keysArray[1]);

        // when
        bugReportingModule.show(reportTypeKeys[0], actualArray);

        // then
        int option1 = optionsArgs.get(keysArray[0]);
        int option2 = optionsArgs.get(keysArray[1]);
        verify(BugReporting.class,VerificationModeFactory.times(1));

        BugReporting.setOptions(option1);
        verify(BugReporting.class,VerificationModeFactory.times(1));

        BugReporting.setOptions(option2);
        verify(BugReporting.class,VerificationModeFactory.times(1));

        BugReporting.show(reportTypeArgs.get(reportTypeKeys[0]));
    }

    @Test
    public void given$showPrompt_whenQuery_thenShouldCallNativeApi() {
        bugReportingModule.showPrompt();

        verify(BugReporting.class, VerificationModeFactory.times(1));
        BugReporting.show();
    }

    @Test
    public void givenArgs$setDisclaimerText_whenQuery_shouldCallNativeApiWithArgs() {
        // given
        String text = "This is a disclaimer text!";

        // when
        bugReportingModule.setDisclaimerText(text);

        // then
        verify(BugReporting.class, VerificationModeFactory.times(1));

        BugReporting.setDisclaimerText(text);
    }

    @Test
    public void givenArgs$setCommentMinimumCharacterCount_whenQuery_thenShouldCallNativeApiWithArgs() {
        // given
        final int count = 20;
        final Map<String, Integer> args = ArgsRegistry.reportTypes;
        final String[] keysArray = args.keySet().toArray(new String[0]);
        JavaOnlyArray actualArray = new JavaOnlyArray();
        actualArray.pushString(keysArray[0]);

        // when
        bugReportingModule.setCommentMinimumCharacterCount(count, actualArray);

        // then
        verify(BugReporting.class, VerificationModeFactory.times(1));
        int type1 = args.get(keysArray[0]);

        BugReporting.setCommentMinimumCharacterCountForBugReportType(count, type1);
    }
    @Test
    public void TestAddUserConsent() {
               final Map<String, String> args = ArgsRegistry.userConsentActionType;
               final String[] keysArray = args.keySet().toArray(new String[0]);

               final String key = "testKey";
               final String description = "Consent description";
               final boolean mandatory = true;
               final boolean checked = true;
               final String inputAction = keysArray[0];

               final String expectedMappedAction = args.get(inputAction);

               bugReportingModule.addUserConsent(key, description, mandatory, checked, inputAction);

               verify(BugReporting.class, VerificationModeFactory.times(1));
               BugReporting.addUserConsent(key, description, mandatory, checked, expectedMappedAction);
    }

      @Test
        public void testSetProactiveReportingConfigurations() {
            // given
            boolean enabled = true;
            int gapBetweekDialogs = 20;
            int modeDelay = 30;

            // when
            bugReportingModule.setProactiveReportingConfigurations(enabled, gapBetweekDialogs, modeDelay);

            // then
            mockBugReporting.verify(() -> BugReporting.setProactiveReportingConfigurations(argThat(config ->
                    config.getModalsGap() == gapBetweekDialogs &&
                            config.getDetectionGap() == modeDelay &&
                            config.isEnabled() == enabled
            )));


        }

    /******** Custom reports *********/

    private static final String BUG_KEY = "bugReportingReportTypeBug";

    @Test
    public void givenIdentifiersOrNone$setReportCategoriesScope_whenQuery_thenShouldCallNativeApiWithThem() {
        bugReportingModule.setReportCategoriesScope(JavaOnlyArray.of("checkout", "refund"));
        mockBugReporting.verify(() -> BugReporting.setReportCategoriesScope("checkout", "refund"));

        bugReportingModule.setReportCategoriesScope(new JavaOnlyArray());
        mockBugReporting.verify(() -> BugReporting.setReportCategoriesScope(new String[0]));

        bugReportingModule.setReportCategoriesScope(null);
        mockBugReporting.verify(() -> BugReporting.setReportCategoriesScope((String[]) null));
    }

    @Test
    public void givenConfiguration$getReportConfiguration_whenReady_thenShouldResolveItMapped() {
        // given
        ReportConfigurationCategory refund = new ReportConfigurationCategory(
                "checkout-refund", "Refund", "Refund issues", Collections.emptyList(), Arrays.asList(
                new ReportConfigurationField("f_reason", ReportConfigurationField.Type.DROPDOWN, "Reason", "Pick one", true,
                        Arrays.asList(new ReportConfigurationField.Option("o_wrong_amount", "Wrong amount"),
                                new ReportConfigurationField.Option("o_not_received", "Not received"))),
                new ReportConfigurationField("f_details", ReportConfigurationField.Type.TEXT, null, null, false,
                        Collections.emptyList())));
        ReportConfigurationCategory checkout = new ReportConfigurationCategory(
                "checkout", "Checkout", null, Collections.singletonList(refund), Collections.emptyList());
        // A mock, not the constructor: it is internal to the SDK and its parameters change between versions.
        ReportRequirements requirements = mock(ReportRequirements.class);
        when(requirements.getEmail()).thenReturn(EmailRequirement.OPTIONAL);
        when(requirements.getIdentifiedEmail()).thenReturn("identified@example.com");
        when(requirements.getCommentMinLength()).thenReturn(2);
        when(requirements.getCommentMaxLength()).thenReturn(4000);
        when(requirements.getConsents()).thenReturn(
                Collections.singletonList(new ReportConsent("c_share_logs", null, true, false)));
        when(requirements.getExtendedFields()).thenReturn(
                Collections.singletonList(new ReportExtendedField("repro_steps", "Steps to reproduce", true)));
        when(requirements.getScreenshotRequired()).thenReturn(true);

        // when: the scope matched the parent category, so it is also the preselected one
        Object map = resolvedConfiguration(new ReportConfiguration(
                BugReporting.ReportType.BUG, Collections.singletonList(checkout), checkout, requirements));

        // then
        JavaOnlyMap expectedRefund = JavaOnlyMap.of(
                "identifier", "checkout-refund", "title", "Refund", "description", "Refund issues", "leaf", true,
                "children", new JavaOnlyArray(),
                "fields", JavaOnlyArray.of(
                        JavaOnlyMap.of("key", "f_reason", "type", "dropdown", "label", "Reason", "placeholder", "Pick one",
                                "required", true, "options", JavaOnlyArray.of(
                                        JavaOnlyMap.of("key", "o_wrong_amount", "label", "Wrong amount"),
                                        JavaOnlyMap.of("key", "o_not_received", "label", "Not received"))),
                        JavaOnlyMap.of("key", "f_details", "type", "text", "label", null, "placeholder", null,
                                "required", false, "options", new JavaOnlyArray())));
        JavaOnlyMap expectedCheckout = JavaOnlyMap.of(
                "identifier", "checkout", "title", "Checkout", "description", null, "leaf", false,
                "children", JavaOnlyArray.of(expectedRefund), "fields", new JavaOnlyArray());
        assertEquals(JavaOnlyMap.of(
                "categories", JavaOnlyArray.of(expectedCheckout),
                "preselectedCategory", expectedCheckout,
                "requirements", JavaOnlyMap.of(
                        "email", "optional", "identifiedEmail", "identified@example.com",
                        "commentMinLength", 2, "commentMaxLength", 4000,
                        "consents", JavaOnlyArray.of(JavaOnlyMap.of(
                                "key", "c_share_logs", "description", null, "mandatory", true, "checkedByDefault", false)),
                        "extendedFields", JavaOnlyArray.of(JavaOnlyMap.of(
                                "id", "repro_steps", "label", "Steps to reproduce", "required", true)),
                        "screenshotRequired", true)), map);
    }

    @Test
    public void givenNoConfiguration$getReportConfiguration_whenReady_thenShouldResolveNull() {
        assertNull(resolvedConfiguration(null));
    }

    @Test
    public void givenUnknownType$getReportConfiguration_whenQuery_thenShouldResolveNull() {
        assertNull(resolved(promise -> bugReportingModule.getReportConfiguration("notAReportType", promise)));
        mockBugReporting.verify(() -> BugReporting.getReportConfiguration(any(Integer.class), any()), never());
    }

    @Test
    public void givenFullReport$submitReport_whenResult_thenShouldSubmitEveryPartAndResolveQueued() {
        // given
        JavaOnlyMap report = JavaOnlyMap.of(
                "comment", "Refund was for the wrong amount",
                "email", "reporter@example.com",
                "categoryIdentifier", "checkout-refund",
                "answers", JavaOnlyMap.of(
                        "f_reason", JavaOnlyArray.of("o_wrong_amount"),
                        "f_items", JavaOnlyArray.of("o_item_a", "o_item_b")),
                "consents", JavaOnlyMap.of("c_share_logs", true, "c_contact_me", false),
                "extendedFields", JavaOnlyMap.of("repro_steps", "1. Pay 2. Request a refund"),
                "screenshot", "currentScreen");

        // CustomReport exposes no getters, so the builder is observed.
        try (MockedConstruction<CustomReport.Builder> builders = mockConstruction(CustomReport.Builder.class)) {
            // when
            Object result = submitted(report, CustomReportResult.Queued.INSTANCE);

            // then
            CustomReport.Builder builder = builders.constructed().get(0);
            verify(builder).setComment("Refund was for the wrong amount");
            verify(builder).setEmail("reporter@example.com");
            verify(builder).setCategory("checkout-refund");
            verify(builder).setScreenshot(ReportScreenshot.CURRENT_SCREEN);
            verify(builder).setAnswer("f_reason", "o_wrong_amount");
            verify(builder).setAnswer("f_items", "o_item_a", "o_item_b");
            verify(builder).setConsent("c_share_logs", true);
            verify(builder).setConsent("c_contact_me", false);
            verify(builder).setExtendedField("repro_steps", "1. Pay 2. Request a refund");
            assertEquals(JavaOnlyMap.of("status", "queued", "errors", new JavaOnlyArray()), result);
        }
    }

    @Test
    public void givenNotSentOrInvalid$submitReport_whenResult_thenShouldResolveTheReasonOrEveryError() {
        assertEquals(JavaOnlyMap.of("status", "notSent", "notSentReason", "duplicate", "errors", new JavaOnlyArray()),
                submitted(new JavaOnlyMap(), new CustomReportResult.NotSent(NotSentReason.DUPLICATE)));

        assertEquals(JavaOnlyMap.of("status", "invalid", "errors", JavaOnlyArray.of(
                        JavaOnlyMap.of("field", "answer", "key", "f_reason", "problem", "missing"),
                        JavaOnlyMap.of("field", "extendedField", "key", null, "problem", "tooLong"))),
                submitted(new JavaOnlyMap(), new CustomReportResult.Invalid(Arrays.asList(
                        new FieldError(FieldError.Field.ANSWER, "f_reason", FieldError.Problem.MISSING),
                        new FieldError(FieldError.Field.EXTENDED_FIELD, null, FieldError.Problem.TOO_LONG)))));
    }

    @Test
    public void givenResultThatCannotBeMapped$submitReport_whenResult_thenShouldResolveUnavailable() {
        CustomReportResult.Invalid broken = mock(CustomReportResult.Invalid.class);
        when(broken.getErrors()).thenThrow(new RuntimeException("boom"));

        assertEquals(JavaOnlyMap.of("status", "notSent", "notSentReason", "unavailable", "errors", new JavaOnlyArray()),
                submitted(new JavaOnlyMap(), broken));
    }

    @Test
    public void givenUnknownType$submitReport_whenQuery_thenShouldResolveUnavailable() {
        assertEquals(JavaOnlyMap.of("status", "notSent", "notSentReason", "unavailable", "errors", new JavaOnlyArray()),
                resolved(promise -> bugReportingModule.submitReport("notAReportType", new JavaOnlyMap(), promise)));
        mockBugReporting.verify(() -> BugReporting.submitReport(any(), any()), never());
    }

    @Test
    public void givenImagePath$submitReport_whenQuery_thenShouldReadItAsAFile() throws Exception {
        // given
        Bitmap image = mock(Bitmap.class);
        InputStream stream = new ByteArrayInputStream(new byte[0]);
        ContentResolver resolver = mock(ContentResolver.class);
        when(reactContext.getContentResolver()).thenReturn(resolver);
        when(resolver.openInputStream(argThat(uri -> "file:///cache/shot.png".equals(uri.toString())))).thenReturn(stream);

        try (MockedStatic<Uri> mockUri = mockUris();
             MockedStatic<BitmapFactory> mockBitmapFactory = mockStatic(BitmapFactory.class);
             MockedConstruction<CustomReport.Builder> builders = mockConstruction(CustomReport.Builder.class)) {
            mockBitmapFactory.when(() -> BitmapFactory.decodeStream(stream)).thenReturn(image);

            // when
            submitted(imageScreenshot("/cache/shot.png"), CustomReportResult.Queued.INSTANCE);

            // then
            verify(builders.constructed().get(0)).setScreenshot(argThat(screenshot ->
                    ((ReportScreenshot.FromBitmap) screenshot).getBitmap() == image));
        }
    }

    @Test
    public void givenUnreadableImage$submitReport_whenQuery_thenShouldPassNullForTheSdkToReject() throws Exception {
        // given
        ContentResolver resolver = mock(ContentResolver.class);
        when(reactContext.getContentResolver()).thenReturn(resolver);
        when(resolver.openInputStream(any())).thenThrow(new FileNotFoundException());

        try (MockedStatic<Uri> mockUri = mockUris();
             MockedStatic<ReportScreenshot> mockScreenshot = mockStatic(ReportScreenshot.class);
             MockedConstruction<CustomReport.Builder> builders = mockConstruction(CustomReport.Builder.class)) {
            // when
            submitted(imageScreenshot("content://media/external/images/media/42"), CustomReportResult.Queued.INSTANCE);

            // then
            mockScreenshot.verify(() -> ReportScreenshot.fromBitmap(null));
        }
    }

    @Test
    public void givenEveryEnumValue$jsName_thenShouldBeTheNameJsExpects() {
        assertJsNames(NotSentReason.values(), "unavailable", "tryLater", "duplicate");
        assertJsNames(FieldError.Problem.values(), "missing", "unknown", "invalid", "tooShort", "tooLong");
        assertJsNames(EmailRequirement.values(), "hidden", "optional", "required");
        assertJsNames(new Enum<?>[]{FieldError.Field.CATEGORY, FieldError.Field.ANSWER, FieldError.Field.COMMENT,
                        FieldError.Field.EMAIL, FieldError.Field.CONSENT, FieldError.Field.EXTENDED_FIELD, FieldError.Field.SCREENSHOT},
                "category", "answer", "comment", "email", "consent", "extendedField", "screenshot");
        assertJsNames(new Enum<?>[]{ReportConfigurationField.Type.CHECKBOX, ReportConfigurationField.Type.SEARCH,
                ReportConfigurationField.Type.DROPDOWN, ReportConfigurationField.Type.TEXT}, "checkbox", "search", "dropdown", "text");
    }

    private static void assertJsNames(Enum<?>[] values, String... names) {
        assertEquals(names.length, values.length);
        for (int i = 0; i < values.length; i++) {
            assertEquals(names[i], RNLuciqBugReportingModule.jsName(values[i]));
        }
    }

    /** What a custom report API resolved its promise with; Arguments gives JavaOnly maps and arrays here. */
    private static Object resolved(Consumer<Promise> call) {
        try (MockedStatic<Arguments> mockArguments = mockStatic(Arguments.class)) {
            mockArguments.when(Arguments::createMap).thenAnswer(invocation -> new JavaOnlyMap());
            mockArguments.when(Arguments::createArray).thenAnswer(invocation -> new JavaOnlyArray());
            Promise promise = mock(Promise.class);
            call.accept(promise);
            ArgumentCaptor<Object> value = ArgumentCaptor.forClass(Object.class);
            verify(promise).resolve(value.capture());
            return value.getValue();
        }
    }

    private Object resolvedConfiguration(ReportConfiguration configuration) {
        // The configuration is mapped on the native modules thread: run that work in place.
        doAnswer(invocation -> {
            invocation.<Runnable>getArgument(0).run();
            return null;
        }).when(reactContext).runOnNativeModulesQueueThread(any());
        mockBugReporting.when(() -> BugReporting.getReportConfiguration(eq(BugReporting.ReportType.BUG), any()))
                .thenAnswer(invocation -> {
                    invocation.getArgument(1, OnReportConfigurationReadyCallback.class).onReady(configuration);
                    return null;
                });
        return resolved(promise -> bugReportingModule.getReportConfiguration(BUG_KEY, promise));
    }

    private Object submitted(ReadableMap report, CustomReportResult result) {
        mockBugReporting.when(() -> BugReporting.submitReport(any(), any())).thenAnswer(invocation -> {
            invocation.getArgument(1, OnCustomReportResultCallback.class).onResult(result);
            return null;
        });
        return resolved(promise -> bugReportingModule.submitReport(BUG_KEY, report, promise));
    }

    private static JavaOnlyMap imageScreenshot(String imageUri) {
        return JavaOnlyMap.of("screenshot", JavaOnlyMap.of("imageUri", imageUri));
    }

    /** Uri is a stub in unit tests: parse and fromFile give mocks that know their text and scheme. */
    private static MockedStatic<Uri> mockUris() {
        MockedStatic<Uri> mockUri = mockStatic(Uri.class);
        Answer<Uri> uri = invocation -> {
            Object argument = invocation.getArgument(0);
            String text = argument instanceof File ? "file://" + ((File) argument).getPath() : (String) argument;
            Uri mock = mock(Uri.class);
            when(mock.toString()).thenReturn(text);
            when(mock.getScheme()).thenReturn(text.contains("://") ? text.substring(0, text.indexOf("://")) : null);
            return mock;
        };
        mockUri.when(() -> Uri.parse(anyString())).thenAnswer(uri);
        mockUri.when(() -> Uri.fromFile(any(File.class))).thenAnswer(uri);
        return mockUri;
    }
}
