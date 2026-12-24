package com.goodcontent.threads.compat.goodcontent;

import com.goodcontent.footprintsanddeathechoes.api.event.TraceEpisodeEvent;
import com.goodcontent.threads.ThreadSignals;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Committed trace work remains independent of the retired return discovery. */
public final class PlayerTraceThreads {
    private PlayerTraceThreads() {}
    @SubscribeEvent public static void traceProgressed(TraceEpisodeEvent event) {
        if (event.getKind() == TraceEpisodeEvent.Kind.COMMITTED)
            ThreadSignals.emit(event.getPlayer(), "trace_commit", "footprint", event.getEpisodeId());
    }
}
