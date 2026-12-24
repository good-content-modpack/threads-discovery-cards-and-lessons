package com.goodcontent.threads.compat.goodcontent;
import com.goodcontent.transmissionlosses.api.TransmissionOverloadEvent;
import com.goodcontent.threads.OperationOwners;
import com.goodcontent.threads.ThreadSignals;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import java.util.*;
public final class TransmissionLossThreads {
    private TransmissionLossThreads() {}
    @SubscribeEvent public static void overloaded(TransmissionOverloadEvent event) {
        Set<UUID> credited = new HashSet<>();
        for (var source : event.getNetwork().sources.keySet()) {
            UUID owner = OperationOwners.owner(source);
            if (owner == null || !credited.add(owner) || !(source.getLevel() instanceof ServerLevel level)) continue;
            ThreadSignals.emit(level.getServer(), owner, "transmission", "overloaded", UUID.randomUUID().toString(),
                "Load " + event.getBaseStress() + " + transmission " + event.getLoss() + " exceeds capacity " + event.getCapacity());
        }
    }
}
