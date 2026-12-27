package com.goodcontent.threads;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashSet;
import org.slf4j.Logger;
import com.mojang.logging.LogUtils;

final class LoadingBriefStore {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Gson GSON = new Gson();
    private LoadingBriefStore() {}

    static LoadingBriefRotation.State load() {
        try {
            Path path = path();
            if (!Files.isRegularFile(path)) return new LoadingBriefRotation.State(java.util.Set.of(), "");
            var json = GSON.fromJson(Files.readString(path, StandardCharsets.UTF_8), JsonObject.class);
            return decode(json);
        } catch (Exception failure) {
            LOGGER.warn("Could not read the local loading-brief history", failure);
            return new LoadingBriefRotation.State(java.util.Set.of(), "");
        }
    }

    static LoadingBriefRotation.State decode(JsonObject json) {
        var seen = new LinkedHashSet<String>();
        if (json != null && json.get("seen") instanceof com.google.gson.JsonArray array) {
            for (var value : array) {
                String id = lessonId(value);
                if (!id.isEmpty()) seen.add(id);
            }
        }
        return new LoadingBriefRotation.State(seen, json == null ? "" : lessonId(json.get("last")));
    }

    private static String lessonId(com.google.gson.JsonElement value) {
        if (!(value instanceof com.google.gson.JsonPrimitive primitive) || !primitive.isString()) return "";
        String id = primitive.getAsString();
        return id.matches("[a-z0-9_]{3,48}") ? id : "";
    }

    static void save(LoadingBriefRotation.State state) {
        try { write(path(), state, LoadingBriefStore::atomicReplace); }
        catch (IOException | RuntimeException failure) { LOGGER.warn("Could not save the local loading-brief history", failure); }
    }

    @FunctionalInterface interface FileReplacement { void move(Path written, Path target) throws IOException; }

    static void write(Path path, LoadingBriefRotation.State state, FileReplacement replace) throws IOException {
        var json = new JsonObject();
        json.addProperty("schema", 2);
        var seen = new com.google.gson.JsonArray();
        state.seen().stream().sorted().forEach(seen::add);
        json.add("seen", seen);
        json.addProperty("last", state.last());
        Path pending = Files.createTempFile(path.toAbsolutePath().getParent(), "threads-lessons-", ".tmp");
        try {
            Files.writeString(pending, GSON.toJson(json), StandardCharsets.UTF_8);
            replace.move(pending, path);
        } finally { Files.deleteIfExists(pending); }
    }

    static void atomicReplace(Path written, Path target) throws IOException {
        Files.move(written, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
    }

    private static Path path() {
        return FMLPaths.CONFIGDIR.get().resolve("threads-discovery-cards-and-lessons-learning.json");
    }
}
