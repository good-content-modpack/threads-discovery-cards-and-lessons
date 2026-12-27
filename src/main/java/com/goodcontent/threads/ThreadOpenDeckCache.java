package com.goodcontent.threads;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Supplier;

/** Share an expensive deck build across closely spaced opens without changing acknowledgement tokens. */
final class ThreadOpenDeckCache<T> {
    static final int REUSE_TICKS = 4;
    private record Snapshot<T>(int tick, T deck) {}
    private final Map<Object, Snapshot<T>> recent = new WeakHashMap<>();

    T get(Object player, int tick, Supplier<T> construct) {
        Snapshot<T> previous;
        synchronized (recent) { previous = recent.get(player); }
        if (previous != null) {
            int age = tick - previous.tick();
            if (age >= 0 && age < REUSE_TICKS) return previous.deck();
        }
        T deck = construct.get();
        remember(player, tick, deck);
        return deck;
    }

    void remember(Object player, int tick, T deck) {
        synchronized (recent) { recent.put(player, new Snapshot<>(tick, deck)); }
    }
    void forget(Object player) { synchronized (recent) { recent.remove(player); } }
}
