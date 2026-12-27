package com.goodcontent.threads;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class ThreadOpenDeckCacheTest {
    @Test void firstOpenIsImmediateAndRepeatsWithinTheWindowDoNotRebuild() {
        var cache = new ThreadOpenDeckCache<Integer>();
        var builds = new AtomicInteger();
        Object first = new Object(), second = new Object();
        assertEquals(1, cache.get(first, 10, builds::incrementAndGet));
        for (int i = 0; i < 50; i++) assertEquals(1, cache.get(first, 12, builds::incrementAndGet));
        assertEquals(2, cache.get(second, 12, builds::incrementAndGet));
        assertEquals(3, cache.get(first, 14, builds::incrementAndGet));
        cache.forget(first);
        assertEquals(4, cache.get(first, 14, builds::incrementAndGet));
    }

    @Test void passiveRefreshReplacesTheCachedDeckSoAnOpenCannotUndoAnAcknowledgement() {
        var cache = new ThreadOpenDeckCache<String>();
        Object player = new Object();
        assertEquals("unread", cache.get(player, 1, () -> "unread"));
        cache.remember(player, 2, "read");
        assertEquals("read", cache.get(player, 3, () -> fail("The refreshed deck was not reused")));
    }

    @Test void removedEmiCueHasNoClientListenerOrServerActionButKeepsRecipeNavigation() throws Exception {
        Path source = Path.of("src/main/java/com/goodcontent/threads");
        assertFalse(Files.exists(source.resolve("EmiInspectionClient.java")));
        String network = Files.readString(source.resolve("ThreadNetwork.java"));
        assertFalse(network.contains("emi_recipe_closed"));
        assertFalse(ThreadNetwork.Action.isReaderAction("emi"));
        assertTrue(Files.readString(source.resolve("ThreadDoorways.java")).contains("EmiDoorway.open("));
        assertTrue(Files.exists(source.resolve("ThreadRecipeItems.java")));
    }
}
