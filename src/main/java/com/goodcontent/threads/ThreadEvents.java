package com.goodcontent.threads;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;

/** Lifecycle callbacks for the active catalogue, not speculative encounter observers. */
public final class ThreadEvents {
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            if (!ThreadSignals.login(player) || !ModList.get().isLoaded("lineage")) return;
            var state = ThreadPlayerState.get(player);
            if (com.goodcontent.threads.compat.goodcontent.WorldLifecycleThreads.verifySuccessor(player)) {
                ThreadSignals.emit(player, "lineage", "successor", player.getUUID() + ":generation:" + state.generation);
                if (state.discovered.contains("lineage_successor"))
                    com.goodcontent.threads.compat.goodcontent.WorldLifecycleThreads.successorRecorded(player);
            }
        }
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ThreadNetwork.forgetOpenDeck(player);
            ThreadPlayerState.get(player).save(player);
            ThreadPlayerState.forget(player);
        }
    }
}
