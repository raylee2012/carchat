package com.example.carchat.ui.chat;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import androidx.arch.core.executor.ArchTaskExecutor;
import androidx.arch.core.executor.TaskExecutor;

import com.example.carchat.data.repository.ChatRepository;
import com.example.carchat.domain.model.Message;
import com.example.carchat.domain.model.ToolCall;
import com.example.carchat.domain.model.VehicleState;
import com.example.carchat.domain.usecase.DeleteSessionUseCase;
import com.example.carchat.domain.usecase.GetSessionsUseCase;
import com.example.carchat.domain.usecase.FunctionCallUseCase;
import com.example.carchat.domain.usecase.SendMessageUseCase;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Collections;
import java.util.List;

public class ChatViewModelTest {

    @Mock
    private SendMessageUseCase sendMessageUseCase;
    @Mock
    private FunctionCallUseCase functionCallUseCase;
    @Mock
    private GetSessionsUseCase getSessionsUseCase;
    @Mock
    private DeleteSessionUseCase deleteSessionUseCase;
    @Mock
    private ChatRepository chatRepository;
    @Mock
    private VehicleState vehicleState;
    @Captor
    private ArgumentCaptor<FunctionCallUseCase.FunctionCallCallback> callbackCaptor;
    @Captor
    private ArgumentCaptor<Message> messageCaptor;

    private ChatViewModel viewModel;

    @Before
    public void setup() {
        MockitoAnnotations.openMocks(this);

        // Make LiveData work synchronously in tests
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

        viewModel = new ChatViewModel(sendMessageUseCase, functionCallUseCase, getSessionsUseCase, deleteSessionUseCase, chatRepository, vehicleState);
    }

    @After
    public void tearDown() {
        ArchTaskExecutor.getInstance().setDelegate(null);
    }

    @Test
    public void initialLoadingState_isFalse() {
        assertFalse(viewModel.getIsLoading().getValue());
    }

    @Test
    public void initialErrorState_isNull() {
        assertNull(viewModel.getError().getValue());
    }

    @Test
    public void webSearchEnabled_byDefault() {
        assertFalse(viewModel.isWebSearchEnabled());
    }

    @Test
    public void setWebSearchEnabled_togglesValue() {
        viewModel.setWebSearchEnabled(false);
        assertFalse(viewModel.isWebSearchEnabled());

        viewModel.setWebSearchEnabled(true);
        assertTrue(viewModel.isWebSearchEnabled());
    }

    @Test
    public void sendText_withoutSessionId_doesNothing() {
        viewModel.sendText("hello");
        verify(functionCallUseCase, never()).execute(anyString(), any(), anyString(), anyString(), anyBoolean(), any());
    }

    @Test
    public void sendText_withEmptyText_doesNothing() {
        viewModel.setCurrentSession("session-1");
        viewModel.sendText("");
        viewModel.sendText("   ");
        viewModel.sendText(null);
        verify(functionCallUseCase, never()).execute(anyString(), any(), anyString(), anyString(), anyBoolean(), any());
    }

    @Test
    public void sendText_updatesLoadingState() {
        viewModel.setCurrentSession("session-1");
        viewModel.sendText("hello");
        assertTrue(viewModel.getIsLoading().getValue());
    }

    @Test
    public void sendText_addsUserMessageToList() {
        viewModel.setCurrentSession("session-1");
        viewModel.sendText("Hello world");

        List<Message> messages = viewModel.getMessages().getValue();
        assertNotNull(messages);
        assertEquals(2, messages.size()); // user message + typing indicator

        Message userMsg = messages.get(0);
        assertEquals("user", userMsg.getRole());
        assertEquals("Hello world", userMsg.getContent());

        Message typingMsg = messages.get(1);
        assertEquals("assistant", typingMsg.getRole());
        assertEquals("typing", typingMsg.getContentType());
    }

    @Test
    public void sendText_addsAssistantPlaceholder() {
        viewModel.setCurrentSession("session-1");
        viewModel.sendText("Hi");

        verify(functionCallUseCase).execute(
            eq("session-1"), nullable(String.class), eq("Hi"), eq("text"), eq(false), callbackCaptor.capture());

        // Before delta: user + typing
        assertEquals(2, viewModel.getMessages().getValue().size());
        assertEquals("typing", viewModel.getMessages().getValue().get(1).getContentType());

        // First delta removes typing and creates assistant placeholder
        callbackCaptor.getValue().onStreamContent("");

        List<Message> messages = viewModel.getMessages().getValue();
        assertNotNull(messages);
        assertEquals(2, messages.size());

        Message placeholder = messages.get(1);
        assertEquals("assistant", placeholder.getRole());
        assertTrue(placeholder.isStreaming());
        assertEquals("text", placeholder.getContentType());
    }

    @Test
    public void sendText_withVideoSearchRequest_addsVideoSearchCardWithoutCallingLlm() {
        viewModel.setCurrentSession("session-1");

        viewModel.sendText("帮我搜一个补胎的视频");

        verify(functionCallUseCase, never()).execute(anyString(), any(), anyString(), anyString(), anyBoolean(), any());
        assertFalse(viewModel.getIsLoading().getValue());

        List<Message> messages = viewModel.getMessages().getValue();
        assertNotNull(messages);
        assertEquals(2, messages.size());
        assertEquals("user", messages.get(0).getRole());
        assertEquals("帮我搜一个补胎的视频", messages.get(0).getContent());
        assertEquals("assistant", messages.get(1).getRole());
        assertEquals("video_search", messages.get(1).getContentType());
        assertEquals("补胎", messages.get(1).getContent());
        verify(chatRepository, times(2)).saveMessageSync(any(Message.class));
    }

    @Test
    public void sendText_withVideoSearchRequest_savesUserBeforeVideoSearchCard() {
        viewModel.setCurrentSession("session-1");

        viewModel.sendText("帮我搜一个补胎的视频");

        verify(chatRepository, times(2)).saveMessageSync(messageCaptor.capture());
        List<Message> savedMessages = messageCaptor.getAllValues();
        assertEquals("user", savedMessages.get(0).getRole());
        assertEquals("text", savedMessages.get(0).getContentType());
        assertEquals("assistant", savedMessages.get(1).getRole());
        assertEquals("video_search", savedMessages.get(1).getContentType());
        assertTrue(savedMessages.get(0).getCreatedAt() < savedMessages.get(1).getCreatedAt());
    }

    @Test
    public void onVideoSearch_preservesReasoningOnTextReply() {
        viewModel.setCurrentSession("session-1");
        viewModel.sendText("video reasoning request");

        verify(functionCallUseCase).execute(
            eq("session-1"), nullable(String.class), eq("video reasoning request"), eq("text"), eq(false), callbackCaptor.capture());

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
    public void onVideoSearch_afterFinalReply_appendsVideoCardWithoutReplacingFinalReply() {
        viewModel.setCurrentSession("session-1");
        viewModel.sendText("导航到黄鹤楼，打开座椅按摩，我的车子怎么不制热");

        verify(functionCallUseCase).execute(
            eq("session-1"), nullable(String.class), eq("导航到黄鹤楼，打开座椅按摩，我的车子怎么不制热"), eq("text"), eq(false), callbackCaptor.capture());

        FunctionCallUseCase.FunctionCallCallback callback = callbackCaptor.getValue();
        Message finalMsg = new Message(
            "final-1", "session-1", "assistant", "text",
            "已为你规划路线并打开座椅按摩", null, System.currentTimeMillis()
        );
        callback.onComplete(finalMsg);
        callback.onVideoSearch("汽车空调不制热排查");

        List<Message> messages = viewModel.getMessages().getValue();
        assertNotNull(messages);
        assertEquals(4, messages.size());
        assertEquals("已为你规划路线并打开座椅按摩", messages.get(1).getContent());
        assertEquals("text", messages.get(2).getContentType());
        assertEquals("已为您找到以下视频结果", messages.get(2).getContent());
        assertEquals("video_search", messages.get(3).getContentType());
        assertEquals("汽车空调不制热排查", messages.get(3).getContent());
    }

    @Test
    public void onStreamContent_appendsToAssistantMessage() throws InterruptedException {
        viewModel.setCurrentSession("session-1");
        viewModel.sendText("Hello");

        verify(functionCallUseCase).execute(
            eq("session-1"), nullable(String.class), eq("Hello"), eq("text"), eq(false), callbackCaptor.capture());

        FunctionCallUseCase.FunctionCallCallback callback = callbackCaptor.getValue();

        // Simulate streaming chunks
        callback.onStreamContent("Hello");
        callback.onStreamContent(" world");
        callback.onStreamContent("!");

        List<Message> messages = viewModel.getMessages().getValue();
        assertNotNull(messages);
        assertEquals(2, messages.size()); // user + assistant (typing removed)
        Message assistantMsg = messages.get(1);
        assertEquals("Hello world!", assistantMsg.getContent());
    }

    @Test
    public void onComplete_preservesReasoningOnFinalReply() {
        viewModel.setCurrentSession("session-1");
        viewModel.sendText("Hello");

        verify(functionCallUseCase).execute(
            eq("session-1"), nullable(String.class), eq("Hello"), eq("text"), eq(false), callbackCaptor.capture());

        FunctionCallUseCase.FunctionCallCallback callback = callbackCaptor.getValue();
        callback.onReasoningContent("thinking details");

        Message finalMsg = new Message(
            "final-1", "session-1", "assistant", "text",
            "Final response", null, System.currentTimeMillis()
        );
        callback.onComplete(finalMsg);

        List<Message> messages = viewModel.getMessages().getValue();
        assertNotNull(messages);
        assertEquals(2, messages.size());

        Message assistantMsg = messages.get(1);
        assertEquals("Final response", assistantMsg.getContent());
        assertTrue(assistantMsg.isReasoningEnabled());
        assertTrue(assistantMsg.isReasoningFinished());
        assertFalse(assistantMsg.isReasoningExpanded());
        assertEquals("thinking details", assistantMsg.getReasoningContent());
    }

    @Test
    public void onToolPlan_thenReasoningAndFinalReply_preservesReasoningWhenPlaceholderWasRemoved() {
        viewModel.setCurrentSession("session-1");
        viewModel.sendText("change car state");

        verify(functionCallUseCase).execute(
            eq("session-1"), nullable(String.class), eq("change car state"), eq("text"), eq(false), callbackCaptor.capture());

        FunctionCallUseCase.FunctionCallCallback callback = callbackCaptor.getValue();
        callback.onToolPlan(
            Collections.singletonList(new ToolCall("call-1", "vehicle_ac_control", "{}")),
            decisions -> {});
        callback.onReasoningContent("需要先执行车控工具，再组织回复。");

        Message finalMsg = new Message(
            "final-1", "session-1", "assistant", "text",
            "空调已经调好了", null, System.currentTimeMillis()
        );
        callback.onComplete(finalMsg);

        List<Message> messages = viewModel.getMessages().getValue();
        assertNotNull(messages);
        assertEquals(3, messages.size());

        Message assistantMsg = messages.get(2);
        assertEquals("空调已经调好了", assistantMsg.getContent());
        assertTrue(assistantMsg.isReasoningEnabled());
        assertTrue(assistantMsg.isReasoningFinished());
        assertEquals("需要先执行车控工具，再组织回复。", assistantMsg.getReasoningContent());
    }

    @Test
    public void onComplete_replacesPlaceholderWithFinalMessage() {
        viewModel.setCurrentSession("session-1");
        viewModel.sendText("Hi");

        verify(functionCallUseCase).execute(
            eq("session-1"), nullable(String.class), eq("Hi"), eq("text"), eq(false), callbackCaptor.capture());

        // Create placeholder first
        callbackCaptor.getValue().onStreamContent("temp");

        Message finalMsg = new Message(
            viewModel.getMessages().getValue().get(1).getId(),
            "session-1", "assistant", "text",
            "Final response", null, System.currentTimeMillis()
        );

        callbackCaptor.getValue().onComplete(finalMsg);

        List<Message> messages = viewModel.getMessages().getValue();
        assertNotNull(messages);
        assertEquals(2, messages.size());
        assertEquals("Final response", messages.get(1).getContent());
        assertFalse(messages.get(1).isStreaming());
        assertFalse(viewModel.getIsLoading().getValue());
    }

    @Test
    public void onComplete_withNavigationState_savesAssistantBeforeNaviConfirmCard() {
        when(vehicleState.hasNavi()).thenReturn(true);
        when(vehicleState.hasCoordinates()).thenReturn(true);
        when(vehicleState.getDestination()).thenReturn("机场");
        when(vehicleState.getDistance()).thenReturn("30km");
        when(vehicleState.getEta()).thenReturn("35min");
        when(vehicleState.getLatitude()).thenReturn(31.2);
        when(vehicleState.getLongitude()).thenReturn(121.5);
        when(vehicleState.getBattery()).thenReturn(8);
        when(vehicleState.getRange()).thenReturn(25);
        when(vehicleState.getNavigationChangeVersion()).thenReturn(0, 1);

        viewModel.setCurrentSession("session-1");
        viewModel.sendText("导航去机场");

        verify(functionCallUseCase).execute(
            eq("session-1"), nullable(String.class), eq("导航去机场"), eq("text"), eq(false), callbackCaptor.capture());

        callbackCaptor.getValue().onStreamContent("已规划");
        Message finalMsg = new Message(
            viewModel.getMessages().getValue().get(1).getId(),
            "session-1", "assistant", "text",
            "已规划", null, System.currentTimeMillis()
        );

        callbackCaptor.getValue().onComplete(finalMsg);

        verify(chatRepository, times(3)).saveMessageSync(messageCaptor.capture());
        List<Message> savedMessages = messageCaptor.getAllValues();
        assertEquals("user", savedMessages.get(0).getRole());
        assertEquals("assistant", savedMessages.get(1).getRole());
        assertEquals("text", savedMessages.get(1).getContentType());
        assertEquals("assistant", savedMessages.get(2).getRole());
        assertEquals("navi_confirm", savedMessages.get(2).getContentType());
        assertTrue(savedMessages.get(1).getCreatedAt() < savedMessages.get(2).getCreatedAt());
    }

    @Test
    public void onComplete_withStaleNavigationState_doesNotSaveNaviConfirmCard() {
        when(vehicleState.hasNavi()).thenReturn(true);
        when(vehicleState.hasCoordinates()).thenReturn(true);
        when(vehicleState.getDestination()).thenReturn("机场");
        when(vehicleState.getLatitude()).thenReturn(31.2);
        when(vehicleState.getLongitude()).thenReturn(121.5);
        when(vehicleState.getNavigationChangeVersion()).thenReturn(1, 1);

        viewModel.setCurrentSession("session-1");
        viewModel.sendText("你好");

        verify(functionCallUseCase).execute(
            eq("session-1"), nullable(String.class), eq("你好"), eq("text"), eq(false), callbackCaptor.capture());

        callbackCaptor.getValue().onStreamContent("你好");
        Message finalMsg = new Message(
            viewModel.getMessages().getValue().get(1).getId(),
            "session-1", "assistant", "text",
            "你好", null, System.currentTimeMillis()
        );

        callbackCaptor.getValue().onComplete(finalMsg);

        verify(chatRepository, times(2)).saveMessageSync(messageCaptor.capture());
        List<Message> savedMessages = messageCaptor.getAllValues();
        assertEquals("user", savedMessages.get(0).getRole());
        assertEquals("assistant", savedMessages.get(1).getRole());
        assertEquals("text", savedMessages.get(1).getContentType());
    }

    @Test
    public void onError_updatesErrorState() {
        viewModel.setCurrentSession("session-1");
        viewModel.sendText("Hi");

        verify(functionCallUseCase).execute(
            eq("session-1"), nullable(String.class), eq("Hi"), eq("text"), eq(false), callbackCaptor.capture());

        callbackCaptor.getValue().onError("Network error");

        assertEquals("Network error", viewModel.getError().getValue());
        assertFalse(viewModel.getIsLoading().getValue());
        assertEquals(1, viewModel.getMessages().getValue().size()); // only user remains
    }

    @Test
    public void clearError_resetsErrorState() {
        viewModel.setCurrentSession("session-1");
        viewModel.sendText("Hi");

        verify(functionCallUseCase).execute(
            eq("session-1"), nullable(String.class), eq("Hi"), eq("text"), eq(false), callbackCaptor.capture());

        callbackCaptor.getValue().onError("Error");
        assertNotNull(viewModel.getError().getValue());
        assertEquals(1, viewModel.getMessages().getValue().size());

        viewModel.clearError();
        assertNull(viewModel.getError().getValue());
    }

    @Test
    public void setWebSearchEnabled_affectsStreamingRequest() {
        viewModel.setCurrentSession("session-1");
        viewModel.setWebSearchEnabled(false);
        viewModel.sendText("No search");

        verify(functionCallUseCase).execute(
            eq("session-1"), nullable(String.class), eq("No search"), eq("text"), eq(false), any());
    }

    @Test
    public void multipleSendText_callsIgnoredWhileLoading() {
        viewModel.setCurrentSession("session-1");
        viewModel.sendText("First");
        viewModel.sendText("Second"); // Should be ignored while loading

        verify(functionCallUseCase, times(1))
            .execute(anyString(), any(), anyString(), anyString(), anyBoolean(), any());
    }

    @Test
    public void typingIndicatorRemovedOnFirstDelta() {
        viewModel.setCurrentSession("session-1");
        viewModel.sendText("Test");

        verify(functionCallUseCase).execute(
            eq("session-1"), nullable(String.class), eq("Test"), eq("text"), eq(false), callbackCaptor.capture());

        // Before delta: user + typing
        assertEquals(2, viewModel.getMessages().getValue().size());
        assertEquals("typing", viewModel.getMessages().getValue().get(1).getContentType());

        // First delta
        callbackCaptor.getValue().onStreamContent("X");

        // After delta: user + assistant placeholder (no typing)
        List<Message> messages = viewModel.getMessages().getValue();
        assertEquals(2, messages.size());
        assertEquals("text", messages.get(1).getContentType());
    }

    @Test
    public void typingIndicatorRemovedOnError() {
        viewModel.setCurrentSession("session-1");
        viewModel.sendText("Test");

        verify(functionCallUseCase).execute(
            eq("session-1"), nullable(String.class), eq("Test"), eq("text"), eq(false), callbackCaptor.capture());

        assertEquals(2, viewModel.getMessages().getValue().size());

        callbackCaptor.getValue().onError("Network error");

        List<Message> messages = viewModel.getMessages().getValue();
        assertEquals(1, messages.size()); // only user message remains
        assertEquals("user", messages.get(0).getRole());
    }
}
