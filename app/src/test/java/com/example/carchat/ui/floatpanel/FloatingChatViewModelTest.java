package com.example.carchat.ui.floatpanel;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.arch.core.executor.ArchTaskExecutor;
import androidx.arch.core.executor.TaskExecutor;

import com.cornex.voicekit.VoiceKitManager;
import com.cornex.voicekit.tts.ITts;
import com.example.carchat.domain.model.Message;
import com.example.carchat.domain.model.ToolCall;
import com.example.carchat.domain.model.VehicleState;
import com.example.carchat.domain.usecase.FunctionCallUseCase;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Arrays;
import java.util.List;

public class FloatingChatViewModelTest {

    @Mock
    private Context context;
    @Mock
    private SharedPreferences sharedPreferences;
    @Mock
    private FunctionCallUseCase functionCallUseCase;
    @Mock
    private VehicleState vehicleState;
    @Mock
    private VoiceKitManager voiceKitManager;
    @Mock
    private ITts tts;
    @Mock
    private WindowOverlayManager windowOverlayManager;

    private FloatingChatViewModel viewModel;

    @Before
    public void setup() {
        MockitoAnnotations.openMocks(this);
        ArchTaskExecutor.getInstance().setDelegate(new TaskExecutor() {
            @Override
            public void executeOnDiskIO(Runnable runnable) {
                runnable.run();
            }

            @Override
            public void postToMainThread(Runnable runnable) {
                runnable.run();
            }

            @Override
            public boolean isMainThread() {
                return true;
            }
        });
        when(context.getSharedPreferences(anyString(), anyInt())).thenReturn(sharedPreferences);
        when(sharedPreferences.getString(eq("api_key"), eq(""))).thenReturn("test-key");
        when(voiceKitManager.tts()).thenReturn(tts);
        viewModel = new FloatingChatViewModel(context, functionCallUseCase, vehicleState, voiceKitManager, windowOverlayManager);
    }

    @After
    public void tearDown() {
        ArchTaskExecutor.getInstance().setDelegate(null);
    }

    @Test
    public void shouldInjectNaviConfirm_requiresNavigationChangeInCurrentTurn() {
        when(vehicleState.hasNavi()).thenReturn(true);
        when(vehicleState.hasCoordinates()).thenReturn(true);
        when(vehicleState.getDestination()).thenReturn("机场");
        when(vehicleState.getNavigationChangeVersion()).thenReturn(3);

        assertFalse(viewModel.shouldInjectNaviConfirm(3));
        assertTrue(viewModel.shouldInjectNaviConfirm(2));
    }

    @Test
    public void onToolPlan_keepsPlanAfterUserMessageSoCardIsVisible() {
        viewModel.init();
        viewModel.sendText("我好热");

        ArgumentCaptor<FunctionCallUseCase.FunctionCallCallback> callbackCaptor =
            ArgumentCaptor.forClass(FunctionCallUseCase.FunctionCallCallback.class);
        verify(functionCallUseCase).execute(
            anyString(), nullable(String.class), eq("我好热"), eq("text"), eq(false), callbackCaptor.capture());

        ToolCall acCall = new ToolCall("call-1", "vehicle_ac_control",
            "{\"on\":true,\"temperature\":22,\"mode\":\"cooling\",\"fan_speed\":4}");
        callbackCaptor.getValue().onToolPlan(Arrays.asList(acCall), decisions -> {});

        List<Message> messages = viewModel.getMessages().getValue();
        assertNotNull(messages);
        assertEquals(2, messages.size());
        assertEquals("user", messages.get(0).getRole());
        assertEquals("tool_plan", messages.get(1).getContentType());
    }

    @Test
    public void localVideoSearchTextReply_triggersTts() {
        viewModel.init();

        viewModel.sendText("搜索空调滤芯更换视频");

        verify(tts).startPlay("已为您找到以下视频结果");
    }

    @Test
    public void llmVideoSearchTextReply_triggersTts() {
        viewModel.init();
        viewModel.sendText("空调滤芯怎么换");

        ArgumentCaptor<FunctionCallUseCase.FunctionCallCallback> callbackCaptor =
            ArgumentCaptor.forClass(FunctionCallUseCase.FunctionCallCallback.class);
        verify(functionCallUseCase).execute(
            anyString(), nullable(String.class), eq("空调滤芯怎么换"), eq("text"), eq(false), callbackCaptor.capture());

        callbackCaptor.getValue().onVideoSearch("空调滤芯更换");

        verify(tts).startPlay("已为您找到以下视频结果");
    }

    @Test
    public void llmVideoSearch_preservesReasoningOnTextReply() {
        viewModel.init();
        viewModel.sendText("video reasoning request");

        ArgumentCaptor<FunctionCallUseCase.FunctionCallCallback> callbackCaptor =
            ArgumentCaptor.forClass(FunctionCallUseCase.FunctionCallCallback.class);
        verify(functionCallUseCase).execute(
            anyString(), nullable(String.class), eq("video reasoning request"), eq("text"), eq(false), callbackCaptor.capture());

        FunctionCallUseCase.FunctionCallCallback callback = callbackCaptor.getValue();
        callback.onReasoningContent("decide to search video");
        callback.onVideoSearch("tire repair");

        List<Message> messages = viewModel.getMessages().getValue();
        assertNotNull(messages);
        assertEquals(3, messages.size());

        Message textReply = messages.get(1);
        assertEquals("assistant", textReply.getRole());
        assertEquals("text", textReply.getContentType());
        assertEquals("已为您找到以下视频结果", textReply.getContent());
        assertTrue(textReply.isReasoningEnabled());
        assertTrue(textReply.isReasoningFinished());
        assertFalse(textReply.isReasoningExpanded());
        assertEquals("decide to search video", textReply.getReasoningContent());

        assertEquals("video_search", messages.get(2).getContentType());
        assertEquals("tire repair", messages.get(2).getContent());
    }

    @Test
    public void llmVideoSearch_afterFinalReply_appendsVideoCardWithoutReplacingFinalReply() {
        viewModel.init();
        viewModel.sendText("导航到黄鹤楼，打开座椅按摩，我的车子怎么不制热");

        ArgumentCaptor<FunctionCallUseCase.FunctionCallCallback> callbackCaptor =
            ArgumentCaptor.forClass(FunctionCallUseCase.FunctionCallCallback.class);
        verify(functionCallUseCase).execute(
            anyString(), nullable(String.class), eq("导航到黄鹤楼，打开座椅按摩，我的车子怎么不制热"), eq("text"), eq(false), callbackCaptor.capture());

        FunctionCallUseCase.FunctionCallCallback callback = callbackCaptor.getValue();
        Message finalMessage = new Message(
            "assistant-1", "session-1", "assistant", "text", "已为你规划路线并打开座椅按摩", null, System.currentTimeMillis());
        callback.onComplete(finalMessage);
        callback.onVideoSearch("汽车空调不制热排查");

        List<Message> messages = viewModel.getMessages().getValue();
        assertNotNull(messages);
        assertEquals(4, messages.size());
        assertEquals("已为你规划路线并打开座椅按摩", messages.get(1).getContent());
        assertEquals("text", messages.get(2).getContentType());
        assertEquals("已为您找到以下视频结果", messages.get(2).getContent());
        assertEquals("video_search", messages.get(3).getContentType());
        assertEquals("汽车空调不制热排查", messages.get(3).getContent());
        verify(tts).startPlay("已为你规划路线并打开座椅按摩");
        verify(tts).startPlay("已为您找到以下视频结果");
    }

    @Test
    public void sendText_startsAndEndsAutoShowContextOnComplete() {
        viewModel.init();
        when(vehicleState.getNavigationChangeVersion()).thenReturn(1);
        viewModel.sendText("打开空调");

        ArgumentCaptor<FunctionCallUseCase.FunctionCallCallback> callbackCaptor =
            ArgumentCaptor.forClass(FunctionCallUseCase.FunctionCallCallback.class);
        verify(functionCallUseCase).execute(
            anyString(), nullable(String.class), eq("打开空调"), eq("text"), eq(false), callbackCaptor.capture());

        verify(windowOverlayManager).beginAutoShowVehicleChanges();

        Message fullMessage = new Message(
            "assistant-1", "session-1", "assistant", "text", "已打开空调", null, System.currentTimeMillis());
        callbackCaptor.getValue().onComplete(fullMessage);

        verify(windowOverlayManager).endAutoShowVehicleChanges();
    }

    @Test
    public void sendText_endsAutoShowContextOnError() {
        viewModel.init();
        when(vehicleState.getNavigationChangeVersion()).thenReturn(1);
        viewModel.sendText("打开空调");

        ArgumentCaptor<FunctionCallUseCase.FunctionCallCallback> callbackCaptor =
            ArgumentCaptor.forClass(FunctionCallUseCase.FunctionCallCallback.class);
        verify(functionCallUseCase).execute(
            anyString(), nullable(String.class), eq("打开空调"), eq("text"), eq(false), callbackCaptor.capture());

        callbackCaptor.getValue().onError("network error");

        verify(windowOverlayManager).endAutoShowVehicleChanges();
    }

    @Test
    public void sendText_endsAutoShowContextOnLlmVideoSearch() {
        viewModel.init();
        when(vehicleState.getNavigationChangeVersion()).thenReturn(1);
        viewModel.sendText("空调滤芯怎么换");

        ArgumentCaptor<FunctionCallUseCase.FunctionCallCallback> callbackCaptor =
            ArgumentCaptor.forClass(FunctionCallUseCase.FunctionCallCallback.class);
        verify(functionCallUseCase).execute(
            anyString(), nullable(String.class), eq("空调滤芯怎么换"), eq("text"), eq(false), callbackCaptor.capture());

        callbackCaptor.getValue().onVideoSearch("空调滤芯更换");

        verify(windowOverlayManager).endAutoShowVehicleChanges();
    }
}
