package com.goodcontent.threads;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;

final class LessonJson {
    private LessonJson() {}

    static String string(JsonObject object, String field) { return stringValue(object.get(field), field); }
    static String optionalString(JsonObject object, String field) { return object.has(field) ? string(object, field) : ""; }

    static List<String> strings(JsonObject object, String field, boolean optional) {
        var value = object.get(field);
        if (value == null && optional) return List.of();
        if (value == null || !value.isJsonArray()) throw new IllegalArgumentException(field + " must be an array of strings");
        var result = new ArrayList<String>();
        for (var entry : value.getAsJsonArray()) result.add(stringValue(entry, field + "[" + result.size() + "]"));
        return result;
    }

    private static String stringValue(JsonElement value, String field) {
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString())
            throw new IllegalArgumentException(field + " must be a JSON string");
        return value.getAsString();
    }
}
