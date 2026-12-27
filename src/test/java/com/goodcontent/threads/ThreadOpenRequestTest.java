package com.goodcontent.threads;

import org.junit.jupiter.api.Test;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

class ThreadOpenRequestTest {
    private final Object player = new Object(), connection = new Object();
    private final Object pause = new Object(), chest = new Object();

    @Test void delayedReplyCannotReplaceAnotherScreenOrReopenAfterReturningToTheSamePause() {
        var pending = new ThreadOpenRequest();
        long token = pending.begin(pause, player, connection, 1);
        pending.observe(chest, player, connection, 2);
        assertFalse(pending.consume(token, pause, player, connection, 3));
        token = pending.begin(pause, player, connection, 4);
        assertFalse(pending.consume(token, chest, player, connection, 5));
    }

    @Test void oldReplyCannotConsumeANewRequestAndAMatchIsOneShot() {
        var pending = new ThreadOpenRequest();
        long old = pending.begin(pause, player, connection, 1);
        assertEquals(0, pending.begin(pause, player, connection, 2), "Repeat input must not supersede a pending token");
        long next = pending.begin(null, player, connection, 2);
        assertFalse(pending.consume(0, null, player, connection, 3));
        assertFalse(pending.consume(old, null, player, connection, 3));
        assertTrue(pending.consume(next, null, player, connection, 3));
        assertFalse(pending.consume(next, null, player, connection, 4));
    }

    @Test void expirationAndConnectionChangesRetireTheRequest() {
        var pending = new ThreadOpenRequest();
        long started = Long.MAX_VALUE - 5;
        long token = pending.begin(pause, player, connection, started);
        assertFalse(pending.consume(token, pause, player, connection, started + ThreadOpenRequest.TIMEOUT_NANOS));
        token = pending.begin(pause, player, connection, 3);
        assertFalse(pending.consume(token, pause, player, new Object(), 4));
        assertEquals(0, pending.begin(pause, player, null, 5));
        for (String malformed : new String[]{"", "0", "-1", "+1", "01", "9223372036854775808"})
            assertEquals(0, ThreadNetwork.Action.openToken(malformed));
        assertEquals(Long.MAX_VALUE, ThreadNetwork.Action.openToken(Long.toString(Long.MAX_VALUE)));
    }

    @Test void liveLessonsRetainTheDeckAndVisibleWidgetActivationPrecedesCardShortcuts() throws Exception {
        Path source = Path.of("src/main/java/com/goodcontent/threads");
        String deck = Files.readString(source.resolve("ThreadDeckScreen.java"));
        int key = deck.indexOf("boolean keyPressed(");
        int widget = deck.indexOf("getFocused() instanceof Button focused && focused.visible && focused.active", key);
        int reader = deck.indexOf("if(!detail&&activate)", key);
        assertTrue(key >= 0 && widget > key && reader > widget);
        assertTrue(deck.contains("new LearningLibraryScreen(this)"));
        assertTrue(deck.contains("if(detail && minecraft.screen==this) markCurrentRead();"));
        String library = Files.readString(source.resolve("LearningLibraryScreen.java"));
        assertTrue(library.contains("deck == null ? new ThreadDeckScreen(cards) : deck"));
        assertTrue(library.contains("if (deck != null) deck.updateCards(replacement);"));
        assertTrue(Files.readString(source.resolve("ThreadClient.java")).contains("instanceof LearningLibraryScreen library) library.updateCards(cards)"));
    }
}
