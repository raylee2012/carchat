package com.example.carchat.domain.model

import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class DomainModelKotlinMigrationTest {

    @Test
    fun sessionSupportsCopyAndDestructuring() {
        val session = Session("s-1", "标题", 100L, 200L)

        val (id, title, createdAt, updatedAt) = session
        assertEquals("s-1", id)
        assertEquals("标题", title)
        assertEquals(100L, createdAt)
        assertEquals(200L, updatedAt)

        val renamed = session.copy(title = "新标题")
        assertEquals("新标题", renamed.title)
    }

    @Test
    fun toolSupportsCopyAndEnums() {
        val tool = Tool(
            "nav",
            "导航",
            "{}",
            Tool.Sensitivity.HIGH,
            Tool.Mode.VISIBLE
        )

        val copy = tool.copy(description = "新导航")
        assertEquals("新导航", copy.description)
        assertEquals(Tool.Sensitivity.HIGH, copy.sensitivity)
        assertEquals(Tool.Mode.VISIBLE, copy.defaultMode)
    }

    @Test
    fun toolCallSupportsCopyAndMutableStatus() {
        val call = ToolCall("call-1", "navigation", "{\"lat\":1}")

        val (id, toolName, argumentsJson, status) = call
        assertEquals("call-1", id)
        assertEquals("navigation", toolName)
        assertEquals("{\"lat\":1}", argumentsJson)
        assertEquals(ToolCall.Status.PENDING, status)

        call.status = ToolCall.Status.EXECUTING
        assertEquals(ToolCall.Status.EXECUTING, call.status)

        val copied = call.copy(status = ToolCall.Status.SUCCESS)
        assertEquals(ToolCall.Status.SUCCESS, copied.status)
    }

    @Test
    fun toolCallDecisionSupportsCopyAndDestructuring() {
        val decision = ToolCallDecision("call-1", ToolCallDecision.Decision.APPROVED)

        val (toolCallId, value) = decision
        assertEquals("call-1", toolCallId)
        assertEquals(ToolCallDecision.Decision.APPROVED, value)

        val copied = decision.copy(decision = ToolCallDecision.Decision.REJECTED)
        assertEquals(ToolCallDecision.Decision.REJECTED, copied.decision)
    }

    @Test
    fun toolResultSupportsCopyAndDestructuring() {
        val result = ToolResult("call-1", "navigation", ToolResult.Status.SUCCESS, "ok")

        val (toolCallId, toolName, status, content) = result
        assertEquals("call-1", toolCallId)
        assertEquals("navigation", toolName)
        assertEquals(ToolResult.Status.SUCCESS, status)
        assertEquals("ok", content)

        val copied = result.copy(content = "done")
        assertEquals("done", copied.content)
    }

    @Test
    fun fileInputSubclassesExposePayloadAndCopy() {
        val uri = Uri.parse("content://sample")

        val image = FileInput.ImageFile(uri, "base64")
        assertSame(uri, image.uri)
        assertEquals("image/*", image.mimeType)
        assertEquals("base64", image.base64)

        val text = FileInput.TxtFile(uri, "hello")
        assertSame(uri, text.uri)
        assertEquals("text/plain", text.mimeType)
        assertEquals("hello", text.text)

        val pdf = FileInput.PdfFile(uri, "pdf")
        assertSame(uri, pdf.uri)
        assertEquals("application/pdf", pdf.mimeType)
        assertEquals("pdf", pdf.text)
    }
}
