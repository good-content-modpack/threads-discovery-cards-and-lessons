package com.goodcontent.threads.compat.goodcontent;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WorldLifecycleThreadsTest {
    @Test void rolledBackWorldCannotReplaceNewerPendingVisit() {
        var first = WorldLifecycleThreads.nextVisit(new CompoundTag(), "lineage", 2);
        var pending = WorldLifecycleThreads.nextVisit(first, "lineage", 3);
        assertTrue(pending.getBoolean("pending"));
        assertNull(WorldLifecycleThreads.nextVisit(pending, "lineage", 2));
        assertEquals(3L, pending.getLong("generation"));
        assertTrue(WorldLifecycleThreads.nextVisit(pending, "lineage", 3).getBoolean("pending"));
        assertFalse(WorldLifecycleThreads.nextVisit(pending, "other_lineage", 2).getBoolean("pending"));
    }
}
