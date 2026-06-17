package com.example.carchat.ui.common

class AsrInputGate {
    private var acceptsResults = false

    fun startSession() {
        acceptsResults = true
    }

    fun cancelSession() {
        acceptsResults = false
    }

    fun acceptResult(result: String?): String? {
        if (!acceptsResults) return null
        return result
    }
}
