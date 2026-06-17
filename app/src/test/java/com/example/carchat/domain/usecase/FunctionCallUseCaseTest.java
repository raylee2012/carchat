package com.example.carchat.domain.usecase;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.example.carchat.data.local.ToolRegistry;
import com.example.carchat.data.local.ReplyStylePromptBuilder;
import com.example.carchat.data.remote.ArkApiService;
import com.example.carchat.data.remote.dto.ChatRequest;
import com.example.carchat.data.remote.dto.ChatResponse;
import com.example.carchat.domain.model.Message;
import com.example.carchat.domain.model.Tool;
import com.example.carchat.domain.model.ToolResult;
import com.example.carchat.domain.model.VehicleState;
import com.google.gson.JsonArray;

import org.junit.Before;
import org.junit.After;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Collections;
import java.util.concurrent.atomic.AtomicInteger;

public class FunctionCallUseCaseTest {

    @Mock
    private ArkApiService apiService;
    @Mock
    private ToolRegistry toolRegistry;
    @Mock
    private VehicleState vehicleState;
    @Mock
    private FunctionCallUseCase.FunctionCallCallback callback;

    private FunctionCallUseCase useCase;
    private MockedStatic<android.util.Log> logMock;

    @Before
    public void setup() throws Exception {
        MockitoAnnotations.openMocks(this);
        logMock = mockStatic(android.util.Log.class);
        logMock.when(() -> android.util.Log.d(anyString(), anyString())).thenReturn(0);
        logMock.when(() -> android.util.Log.w(anyString(), anyString())).thenReturn(0);
        logMock.when(() -> android.util.Log.e(anyString(), anyString())).thenReturn(0);
        when(toolRegistry.toApiSchema()).thenReturn(new JsonArray());
        when(toolRegistry.getTool("vehicle_ac_control")).thenReturn(new ToolDefinition(
            "vehicle_ac_control",
            "control ac",
            "{\"type\":\"object\",\"properties\":{}}",
            Tool.Sensitivity.LOW,
            Tool.Mode.SILENT,
            null,
            null,
            args -> new ToolResult("call-1", "vehicle_ac_control",
                ToolResult.Status.SUCCESS, "已打开空调")
        ));
        when(toolRegistry.getTool("video_search")).thenReturn(new ToolDefinition(
            "video_search",
            "search video",
            "{\"type\":\"object\",\"properties\":{\"keyword\":{\"type\":\"string\"}}}",
            Tool.Sensitivity.LOW,
            Tool.Mode.SILENT,
            null,
            null,
            args -> new ToolResult("call-video", "video_search",
                ToolResult.Status.SUCCESS, "已准备视频搜索")
        ));
        useCase = new FunctionCallUseCase(apiService, toolRegistry, vehicleState, Runnable::run);
    }

    @After
    public void tearDown() {
        if (logMock != null) {
            logMock.close();
        }
    }

    @Test
    public void onStreamContentStartsWithBracket_entersVideoSearchBufferMode() {
        /* 首个 delta 以 '[' 开头应进入缓冲模式，匹配后触发 onVideoSearch */
        doAnswer(invocation -> {
            ArkApiService.StreamCallback streamCallback = invocation.getArgument(1);
            streamCallback.onStreamContent("[");
            streamCallback.onStreamContent("VIDEO_SEARCH:暖风不制热]");
            streamCallback.onComplete();
            return null;
        }).when(apiService).streamChat(any(ChatRequest.class), any(ArkApiService.StreamCallback.class));

        useCase.execute("session-1", null, "我的车子怎么不制热啊", "text", false, callback);

        /* 应触发 onVideoSearch，不应触发 onStreamContent */
        verify(callback, never()).onStreamContent(anyString());
        verify(callback).onVideoSearch("汽车暖风不制热");
        /* 应调用 cancelCurrentStream 取消后续流 */
        verify(apiService, atLeastOnce()).cancelCurrentStream();
    }

    @Test
    public void onVideoSearch_vehicleContext_addsVehicleQualifierWhenKeywordIsGeneric() {
        doAnswer(invocation -> {
            ArkApiService.StreamCallback streamCallback = invocation.getArgument(1);
            streamCallback.onStreamContent("[VIDEO_SEARCH:空调不能制冷排查]");
            streamCallback.onComplete();
            return null;
        }).when(apiService).streamChat(any(ChatRequest.class), any(ArkApiService.StreamCallback.class));

        useCase.execute("session-1", null, "我车子怎么不制冷", "text", false, callback);

        verify(callback).onVideoSearch("汽车空调不能制冷排查");
    }

    @Test
    public void onVideoSearch_vehicleContext_keepsKeywordWithVehicleQualifier() {
        doAnswer(invocation -> {
            ArkApiService.StreamCallback streamCallback = invocation.getArgument(1);
            streamCallback.onStreamContent("[VIDEO_SEARCH:汽车空调不制冷排查]");
            streamCallback.onComplete();
            return null;
        }).when(apiService).streamChat(any(ChatRequest.class), any(ArkApiService.StreamCallback.class));

        useCase.execute("session-1", null, "我车子怎么不制冷", "text", false, callback);

        verify(callback).onVideoSearch("汽车空调不制冷排查");
    }

    @Test
    public void onVideoSearch_nonVehicleContext_keepsGenericKeyword() {
        doAnswer(invocation -> {
            ArkApiService.StreamCallback streamCallback = invocation.getArgument(1);
            streamCallback.onStreamContent("[VIDEO_SEARCH:空调不能制冷排查]");
            streamCallback.onComplete();
            return null;
        }).when(apiService).streamChat(any(ChatRequest.class), any(ArkApiService.StreamCallback.class));

        useCase.execute("session-1", null, "家里空调怎么不制冷", "text", false, callback);

        verify(callback).onVideoSearch("空调不能制冷排查");
    }

    @Test
    public void onStreamContentNotStartingWithBracket_normalStream() {
        /* delta 不以 '[' 开头应正常流式渲染 */
        doAnswer(invocation -> {
            ArkApiService.StreamCallback streamCallback = invocation.getArgument(1);
            streamCallback.onStreamContent("这");
            streamCallback.onStreamContent("是");
            streamCallback.onStreamContent("正常回答");
            streamCallback.onComplete();
            return null;
        }).when(apiService).streamChat(any(ChatRequest.class), any(ArkApiService.StreamCallback.class));

        useCase.execute("session-1", null, "今天天气怎么样", "text", false, callback);

        verify(callback, times(3)).onStreamContent(anyString());
        verify(callback, never()).onVideoSearch(anyString());
    }

    @Test
    public void onStreamContent_emptyKeyword_fallbackToText() {
        /* 空关键词 [VIDEO_SEARCH:] 应回退为普通文本 */
        doAnswer(invocation -> {
            ArkApiService.StreamCallback streamCallback = invocation.getArgument(1);
            streamCallback.onStreamContent("[VIDEO_SEARCH:]");
            streamCallback.onComplete();
            return null;
        }).when(apiService).streamChat(any(ChatRequest.class), any(ArkApiService.StreamCallback.class));

        useCase.execute("session-1", null, "搜索视频", "text", false, callback);

        /* 空关键词不触发 onVideoSearch */
        verify(callback, never()).onVideoSearch(anyString());
    }

    @Test
    public void onStreamContent_caseInsensitive_marker() {
        /* 标记应不区分大小写 */
        doAnswer(invocation -> {
            ArkApiService.StreamCallback streamCallback = invocation.getArgument(1);
            streamCallback.onStreamContent("[video_search:爆胎]");
            streamCallback.onComplete();
            return null;
        }).when(apiService).streamChat(any(ChatRequest.class), any(ArkApiService.StreamCallback.class));

        useCase.execute("session-1", null, "爆胎了", "text", false, callback);

        verify(callback).onVideoSearch("爆胎");
    }

    @Test
    public void onStreamContent_maxKeywordLength_truncated() {
        /* 超过 30 字的关键词应被截断 */
        String longKeyword = "这是一段非常长的视频搜索关键词已经超过三十个字的限制";
        doAnswer(invocation -> {
            ArkApiService.StreamCallback streamCallback = invocation.getArgument(1);
            streamCallback.onStreamContent("[VIDEO_SEARCH:" + longKeyword + "]");
            streamCallback.onComplete();
            return null;
        }).when(apiService).streamChat(any(ChatRequest.class), any(ArkApiService.StreamCallback.class));

        useCase.execute("session-1", null, "大问题", "text", false, callback);

        ArgumentCaptor<String> keywordCaptor = ArgumentCaptor.forClass(String.class);
        verify(callback).onVideoSearch(keywordCaptor.capture());
        String captured = keywordCaptor.getValue();
        assertTrue("关键词长度应不超过30", captured.length() <= 30);
    }

    @Test
    public void toolResultRound_instructsModelToSummarizeWithoutMoreTools() {
        AtomicInteger callCount = new AtomicInteger();
        doAnswer(invocation -> {
            int currentCall = callCount.incrementAndGet();
            ArkApiService.StreamCallback streamCallback = invocation.getArgument(1);
            if (currentCall == 1) {
                streamCallback.onResponseId("resp-1");
                streamCallback.onToolCalls(Collections.singletonList(acToolCall()));
                streamCallback.onComplete();
            }
            return null;
        }).when(apiService).streamChat(any(ChatRequest.class), any(ArkApiService.StreamCallback.class));

        useCase.execute("session-1", null, "我好热", "text", false, callback);

        ArgumentCaptor<ChatRequest> requestCaptor = ArgumentCaptor.forClass(ChatRequest.class);
        verify(apiService, times(2)).streamChat(requestCaptor.capture(), any(ArkApiService.StreamCallback.class));

        ChatRequest toolResultRequest = requestCaptor.getAllValues().get(1);
        assertNotNull(toolResultRequest.getInstructions());
        assertTrue(toolResultRequest.getInstructions().contains("不要再调用"));
        assertNotNull(toolResultRequest.getToolsJson());
        assertEquals(0, toolResultRequest.getToolsJson().size());
    }

    @Test
    public void videoSearchToolCall_dispatchesVideoSearchAfterFinalReply() {
        AtomicInteger callCount = new AtomicInteger();
        doAnswer(invocation -> {
            int currentCall = callCount.incrementAndGet();
            ArkApiService.StreamCallback streamCallback = invocation.getArgument(1);
            if (currentCall == 1) {
                streamCallback.onResponseId("resp-1");
                streamCallback.onToolCalls(Collections.singletonList(videoSearchToolCall("空调不制热排查")));
                streamCallback.onComplete();
            } else {
                streamCallback.onStreamContent("已处理车辆指令");
                streamCallback.onComplete();
            }
            return null;
        }).when(apiService).streamChat(any(ChatRequest.class), any(ArkApiService.StreamCallback.class));

        useCase.execute("session-1", null, "导航到黄鹤楼，打开座椅按摩，我的车子怎么不制热", "text", false, callback);

        verify(callback).onComplete(any(Message.class));
        verify(callback).onVideoSearch("汽车空调不制热排查");
    }

    @Test
    public void execute_humorStyle_addsReplyStyleInstructionToRequest() {
        FunctionCallUseCase humorUseCase = new FunctionCallUseCase(
            apiService,
            toolRegistry,
            vehicleState,
            () -> ReplyStylePromptBuilder.STYLE_HUMOR,
            Runnable::run
        );
        doAnswer(invocation -> {
            ArkApiService.StreamCallback streamCallback = invocation.getArgument(1);
            streamCallback.onComplete();
            return null;
        }).when(apiService).streamChat(any(ChatRequest.class), any(ArkApiService.StreamCallback.class));

        humorUseCase.execute("session-1", "resp-old", "讲个车载笑话", "text", false, callback);

        ArgumentCaptor<ChatRequest> requestCaptor = ArgumentCaptor.forClass(ChatRequest.class);
        verify(apiService).streamChat(requestCaptor.capture(), any(ArkApiService.StreamCallback.class));
        assertNotNull(requestCaptor.getValue().getInstructions());
        assertTrue(requestCaptor.getValue().getInstructions().contains("幽默"));
    }

    private ChatResponse.ToolCall acToolCall() {
        ChatResponse.ToolCall toolCall = new ChatResponse.ToolCall();
        toolCall.setId("call-1");
        toolCall.setType("function");
        ChatResponse.ToolCall.Function function = new ChatResponse.ToolCall.Function();
        function.setName("vehicle_ac_control");
        function.setArguments("{\"on\":true,\"temperature\":22,\"mode\":\"cooling\",\"fan_speed\":4}");
        toolCall.setFunction(function);
        return toolCall;
    }

    private ChatResponse.ToolCall videoSearchToolCall(String keyword) {
        ChatResponse.ToolCall toolCall = new ChatResponse.ToolCall();
        toolCall.setId("call-video");
        toolCall.setType("function");
        ChatResponse.ToolCall.Function function = new ChatResponse.ToolCall.Function();
        function.setName("video_search");
        function.setArguments("{\"keyword\":\"" + keyword + "\"}");
        toolCall.setFunction(function);
        return toolCall;
    }
}
