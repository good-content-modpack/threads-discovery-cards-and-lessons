package com.goodcontent.threads;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class LoadingBriefStoreTest {
    @TempDir Path root;

    @Test void malformedFieldsDoNotEraseOtherSeenLessons() {
        var json = JsonParser.parseString("""
            {"seen":["sharp_edge",null,"hud",1,{},["not_an_id"],"not a valid id"],"last":{"bad":1}}
            """).getAsJsonObject();
        var decoded = LoadingBriefStore.decode(json);
        assertEquals(Set.of("sharp_edge", "hud"), decoded.seen());
        assertEquals("", decoded.last());
        json.addProperty("seen", "not an array");
        json.addProperty("last", "hud");
        assertEquals(new LoadingBriefRotation.State(Set.of(), "hud"), LoadingBriefStore.decode(json));
    }

    @Test void failedReplacementLeavesPreviousBytesAndNoPartialFile() throws Exception {
        Path file = root.resolve("history.json");
        var first = new LoadingBriefRotation.State(Set.of("hud"), "hud");
        var second = new LoadingBriefRotation.State(Set.of("hud", "sharp_edge"), "sharp_edge");
        LoadingBriefStore.write(file, first, LoadingBriefStore::atomicReplace);
        byte[] before = Files.readAllBytes(file);
        assertThrows(IOException.class, () -> LoadingBriefStore.write(file, second, (temp, target) -> {
            assertEquals(second, LoadingBriefStore.decode(JsonParser.parseString(Files.readString(temp)).getAsJsonObject()));
            throw new IOException("interrupted replacement");
        }));
        assertArrayEquals(before, Files.readAllBytes(file));
        try (var files = Files.list(root)) { assertEquals(1L, files.count()); }
        LoadingBriefStore.write(file, second, LoadingBriefStore::atomicReplace);
        assertEquals(second, LoadingBriefStore.decode(JsonParser.parseString(Files.readString(file)).getAsJsonObject()));
    }
}
