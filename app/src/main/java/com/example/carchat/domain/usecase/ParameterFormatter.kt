package com.example.carchat.domain.usecase

import com.google.gson.JsonObject

fun interface ParameterFormatter {
    fun format(args: JsonObject): String
}
