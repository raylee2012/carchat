package com.example.carchat.domain.usecase;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.example.carchat.data.local.ToolRegistry;
import com.example.carchat.data.remote.ArkApiService;
import com.example.carchat.data.remote.dto.ChatRequest;
import com.example.carchat.data.remote.dto.ChatResponse;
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
        useCase = new FunctionCallUseCase(apiService, toolRegistry, vehicleState, Runnable::run);
    }

    @After
    public void tearDown() {
        if (logMock != null) {
            logMock.close();
        }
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
}
