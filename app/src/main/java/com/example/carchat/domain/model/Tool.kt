package com.example.carchat.domain.model

data class Tool(
    var name: String,
    var description: String,
    var parametersSchema: String,
    var sensitivity: Sensitivity,
    var defaultMode: Mode,
) {
    enum class Sensitivity { LOW, HIGH }
    enum class Mode { SILENT, VISIBLE }
}
