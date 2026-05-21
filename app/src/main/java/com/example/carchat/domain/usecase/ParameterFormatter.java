package com.example.carchat.domain.usecase;

import com.google.gson.JsonObject;

public interface ParameterFormatter {
    String format(JsonObject args);
}
