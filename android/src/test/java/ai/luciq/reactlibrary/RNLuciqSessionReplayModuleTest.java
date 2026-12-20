package ai.luciq.reactlibrary;

import static junit.framework.TestCase.assertEquals;
import static junit.framework.TestCase.assertTrue;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Matchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.os.Handler;
import android.os.Looper;

import com.facebook.react.bridge.Arguments;
import com.facebook.react.bridge.JavaOnlyMap;
import com.facebook.react.bridge.Promise;
import com.facebook.react.bridge.ReactApplicationContext;
import com.facebook.react.bridge.WritableMap;
import ai.luciq.library.OnSessionReplayLinkReady;
import ai.luciq.library.SessionSyncListener;
import ai.luciq.library.sessionreplay.SessionReplay;
import ai.luciq.library.sessionreplay.model.SessionMetadata;
import ai.luciq.reactlibrary.utils.MainThreadHandler;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedConstruction;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.invocation.InvocationOnMock;
import org.mockito.stubbing.Answer;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.atomic.AtomicBoolean;


public class RNLuciqSessionReplayModuleTest {
    private RNLuciqSessionReplayModule sessionReplayModule = new RNLuciqSessionReplayModule(null);

    private final static ScheduledExecutorService mainThread = Executors.newSingleThreadScheduledExecutor();

    // Mock Objects
    private MockedStatic<Looper> mockLooper;
    private MockedStatic<MainThreadHandler> mockMainThreadHandler;
    private MockedStatic<SessionReplay> mockSessionReplay;

    @Before
    public void mockMainThreadHandler() throws Exception {
        // Mock static functions
        mockSessionReplay = mockStatic(SessionReplay.class);
        mockLooper = mockStatic(Looper.class);
        mockMainThreadHandler = mockStatic(MainThreadHandler.class);

        // Mock Looper class
        Looper mockMainThreadLooper = Mockito.mock(Looper.class);
        Mockito.when(Looper.getMainLooper()).thenReturn(mockMainThreadLooper);

        // Override runOnMainThread
        Answer<Boolean> handlerPostAnswer = new Answer<Boolean>() {
            @Override
            public Boolean answer(InvocationOnMock invocation) throws Throwable {
                invocation.getArgument(0, Runnable.class).run();
                return true;
            }
        };
        Mockito.doAnswer(handlerPostAnswer).when(MainThreadHandler.class);
        MainThreadHandler.runOnMainThread(any(Runnable.class));
    }
    @After
    public void tearDown() {
        // Remove static mocks
        mockLooper.close();
        mockMainThreadHandler.close();
        mockSessionReplay.close();
    }

    @Test
    public void testSetEnabled() {

        sessionReplayModule.setEnabled(true);

        mockSessionReplay.verify(() -> SessionReplay.setEnabled(true));
        mockSessionReplay.verifyNoMoreInteractions();
    }

    @Test
    public void testSetNetworkLogsEnabled() {

        sessionReplayModule.setNetworkLogsEnabled(true);

        mockSessionReplay.verify(() -> SessionReplay.setNetworkLogsEnabled(true));
        mockSessionReplay.verifyNoMoreInteractions();
    }

    @Test
    public void testSetLuciqLogsEnabled() {

        sessionReplayModule.setLuciqLogsEnabled(true);

        mockSessionReplay.verify(() -> SessionReplay.setLuciqLogsEnabled(true));
        mockSessionReplay.verifyNoMoreInteractions();
    }

    @Test
    public void testGetSessionReplayLink() {
        Promise promise = mock(Promise.class);
        String link = "luciq link";

        mockSessionReplay.when(() -> SessionReplay.getSessionReplayLink(any())).thenAnswer(
                invocation -> {
                    OnSessionReplayLinkReady callback = (OnSessionReplayLinkReady) invocation.getArguments()[0];
                    callback.onSessionReplayLinkReady(link);
                    return callback;
                });
        try (MockedConstruction<Handler> mockHandler = mockConstruction(Handler.class)) {
            sessionReplayModule.getSessionReplayLink(promise);

            Handler handler = mockHandler.constructed().get(0);
            ArgumentCaptor<Runnable> timeout = ArgumentCaptor.forClass(Runnable.class);
            verify(handler).postDelayed(timeout.capture(), eq(10000L));
            verify(handler).removeCallbacks(timeout.getValue());

            // A late timeout must not resolve the promise a second time.
            timeout.getValue().run();
        }

        mockSessionReplay.verify(() -> SessionReplay.getSessionReplayLink(any()));
        mockSessionReplay.verifyNoMoreInteractions();

        verify(promise, times(1)).resolve(any());
        verify(promise).resolve(link);
    }

    @Test
    public void testGetSessionReplayLinkResolvesNullOnTimeout() {
        Promise promise = mock(Promise.class);

        try (MockedConstruction<Handler> mockHandler = mockConstruction(Handler.class)) {
            sessionReplayModule.getSessionReplayLink(promise);

            Handler handler = mockHandler.constructed().get(0);
            ArgumentCaptor<Runnable> timeout = ArgumentCaptor.forClass(Runnable.class);
            verify(handler).postDelayed(timeout.capture(), eq(10000L));
            timeout.getValue().run();
        }

        verify(promise).resolve(null);
    }

    @Test
    public void testSetUserStepsEnabled() {

        sessionReplayModule.setUserStepsEnabled(true);

        mockSessionReplay.verify(() -> SessionReplay.setUserStepsEnabled(true));
        mockSessionReplay.verifyNoMoreInteractions();
    }

    @Test
    public void testSetSyncCallback() throws Exception  {
            MockedStatic<Arguments> mockArguments = mockStatic(Arguments.class);
            MockedConstruction<CountDownLatch> mockCountDownLatch = mockConstruction(CountDownLatch.class);
            RNLuciqSessionReplayModule SRModule = spy(new RNLuciqSessionReplayModule(mock(ReactApplicationContext.class)));

            final boolean shouldSync = true;
            final AtomicBoolean actual = new AtomicBoolean();

            mockArguments.when(Arguments::createMap).thenReturn(new JavaOnlyMap());

            mockSessionReplay.when(() -> SessionReplay.setSyncCallback(any(SessionSyncListener.class)))
                    .thenAnswer((invocation) -> {
                        SessionSyncListener listener = (SessionSyncListener) invocation.getArguments()[0];
                        SessionMetadata metadata = mock(SessionMetadata.class);
                        actual.set(listener.onSessionReadyToSync(metadata));
                        return null;
                    });

            doAnswer((invocation) -> {
                SRModule.evaluateSync(shouldSync);
                return null;
            }).when(SRModule).sendEvent(eq(Constants.LCQ_SESSION_REPLAY_ON_SYNC_CALLBACK_INVOCATION), any());

            WritableMap params = Arguments.createMap();

            SRModule.setSyncCallback(mock(Promise.class));

            assertEquals(shouldSync, actual.get());
            verify(SRModule).sendEvent(Constants.LCQ_SESSION_REPLAY_ON_SYNC_CALLBACK_INVOCATION, params);
            mockSessionReplay.verify(() -> SessionReplay.setSyncCallback(any(SessionSyncListener.class)));

            mockArguments.close();
            mockCountDownLatch.close();
    }

    @Test
    public void testSetCapturingModeNavigation() {
        sessionReplayModule.setCapturingMode("capturingModeNavigation");

        mockSessionReplay.verify(() -> SessionReplay.setCapturingMode(ai.luciq.library.sessionreplay.CapturingMode.NAVIGATION));
        mockSessionReplay.verifyNoMoreInteractions();
    }

    @Test
    public void testSetCapturingModeInteractions() {
        sessionReplayModule.setCapturingMode("capturingModeInteractions");

        mockSessionReplay.verify(() -> SessionReplay.setCapturingMode(ai.luciq.library.sessionreplay.CapturingMode.INTERACTIONS));
        mockSessionReplay.verifyNoMoreInteractions();
    }

    @Test
    public void testSetCapturingModeFrequency() {
        sessionReplayModule.setCapturingMode("capturingModeFrequency");

        mockSessionReplay.verify(() -> SessionReplay.setCapturingMode(ai.luciq.library.sessionreplay.CapturingMode.FREQUENCY));
        mockSessionReplay.verifyNoMoreInteractions();
    }

    @Test
    public void testSetScreenshotQualityHigh() {
        sessionReplayModule.setScreenshotQuality("screenshotQualityHigh");

        mockSessionReplay.verify(() -> SessionReplay.setScreenshotQuality(ai.luciq.library.sessionreplay.ScreenshotQuality.HIGH));
        mockSessionReplay.verifyNoMoreInteractions();
    }

    @Test
    public void testSetScreenshotQualityNormal() {
        sessionReplayModule.setScreenshotQuality("screenshotQualityNormal");

        mockSessionReplay.verify(() -> SessionReplay.setScreenshotQuality(ai.luciq.library.sessionreplay.ScreenshotQuality.NORMAL));
        mockSessionReplay.verifyNoMoreInteractions();
    }

    @Test
    public void testSetScreenshotQualityGreyscale() {
        sessionReplayModule.setScreenshotQuality("screenshotQualityGreyscale");

        mockSessionReplay.verify(() -> SessionReplay.setScreenshotQuality(ai.luciq.library.sessionreplay.ScreenshotQuality.GREYSCALE));
        mockSessionReplay.verifyNoMoreInteractions();
    }

    @Test
    public void testSetScreenshotCaptureInterval() {
        sessionReplayModule.setScreenshotCaptureInterval(1000);

        mockSessionReplay.verify(() -> SessionReplay.setScreenshotCaptureInterval(1000));
        mockSessionReplay.verifyNoMoreInteractions();
    }

    @Test
    public void testSetScreenshotCaptureIntervalMinimum() {
        sessionReplayModule.setScreenshotCaptureInterval(500);

        mockSessionReplay.verify(() -> SessionReplay.setScreenshotCaptureInterval(500));
        mockSessionReplay.verifyNoMoreInteractions();
    }

    @Test
    public void testSetCapturingModeInvalid() {
        sessionReplayModule.setCapturingMode("invalidMode");

        mockSessionReplay.verifyNoInteractions();
    }

    @Test
    public void testSetScreenshotQualityInvalid() {
        sessionReplayModule.setScreenshotQuality("invalidQuality");

        mockSessionReplay.verifyNoInteractions();
    }

}
