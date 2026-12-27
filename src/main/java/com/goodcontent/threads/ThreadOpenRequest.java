package com.goodcontent.threads;

/** A reader response may open only the still-current, user-requested screen context. */
final class ThreadOpenRequest {
    static final long TIMEOUT_NANOS = 3_000_000_000L;
    private record Pending(long token, Object screen, Object player, Object connection, long started) {}
    private Pending pending;
    private long next;

    long begin(Object screen, Object player, Object connection, long now) {
        observe(screen, player, connection, now);
        if (pending != null || player == null || connection == null) return 0;
        if (++next <= 0) next = 1;
        pending = new Pending(next, screen, player, connection, now);
        return next;
    }

    void observe(Object screen, Object player, Object connection, long now) {
        if (pending != null && (pending.screen != screen || pending.player != player || pending.connection != connection
                || now - pending.started >= TIMEOUT_NANOS)) clear();
    }

    boolean consume(long token, Object screen, Object player, Object connection, long now) {
        observe(screen, player, connection, now);
        if (pending == null || pending.token != token) return false;
        clear();
        return true;
    }

    void clear() { pending = null; }
}
