package com.goodcontent.threads.compat.goodcontent;

import com.goodcontent.pillagerscouts.api.CampaignStatusApi;
import net.minecraft.server.level.ServerPlayer;

import java.util.Locale;

/** Typed Pillager Campaigns access isolated behind the loaded-mod guard in ThreadEvents. */
public final class PillagerCampaignThreads {
    private PillagerCampaignThreads() {}

    @net.minecraftforge.eventbus.api.SubscribeEvent
    public static void materialized(com.goodcontent.pillagerscouts.api.CampaignMaterializedEvent event) {
        if (event.getMembers() > 0) com.goodcontent.threads.ThreadSignals.emit(event.getPlayer(), "campaign_attack", "materialized", event.getInvasionId());
    }

    public static String state(ServerPlayer player) {
        return CampaignStatusApi.state(player).name().toLowerCase(Locale.ROOT);
    }
}
