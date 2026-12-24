package com.goodcontent.threads;

import com.goodcontent.threads.compat.ArsNouveauThreads;
import com.goodcontent.threads.compat.Ae2Threads;
import com.goodcontent.threads.compat.BloodMagicThreads;
import com.goodcontent.threads.compat.CreatingSpaceThreads;
import com.goodcontent.threads.compat.DynamicTreeThreads;
import com.goodcontent.threads.compat.GoetyThreads;
import com.goodcontent.threads.compat.PneumaticThreads;
import com.goodcontent.threads.compat.PowerGridThreads;
import com.goodcontent.threads.compat.RelicsThreads;
import com.goodcontent.threads.compat.SereneSeasonsThreads;
import com.goodcontent.threads.compat.TConstructThreads;
import com.goodcontent.threads.compat.WeatherTwoThreads;
import com.goodcontent.threads.compat.goodcontent.DimensionDrinkThreads;
import com.goodcontent.threads.compat.goodcontent.ArcaneChunkLoaderThreads;
import com.goodcontent.threads.compat.goodcontent.EconomyThreads;
import com.goodcontent.threads.compat.goodcontent.HeatSyncThreads;
import com.goodcontent.threads.compat.goodcontent.RpgStatsThreads;
import com.goodcontent.threads.compat.goodcontent.RealisticOresThreads;
import com.goodcontent.threads.compat.goodcontent.WaterSurvivalThreads;
import com.goodcontent.threads.compat.goodcontent.WorldLifecycleThreads;
import com.goodcontent.threads.compat.goodcontent.BetterContentFixesThreads;
import com.goodcontent.threads.compat.goodcontent.PlayerTraceThreads;
import com.goodcontent.threads.compat.goodcontent.SystemicSalienceThreads;
import com.goodcontent.threads.compat.goodcontent.DownedRevivalThreads;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.ModList;

/** Optional provider adapters; gameplay authority stays with each provider. */
final class ProviderHooks {
    private ProviderHooks() {}

    static void register() {
        if (ModList.get().isLoaded("depth_scaled_cave_encounters")) MinecraftForge.EVENT_BUS.register(com.goodcontent.threads.compat.goodcontent.DepthDirectorThreads.class);
        if (ModList.get().isLoaded("seed_nurseries")) MinecraftForge.EVENT_BUS.register(com.goodcontent.threads.compat.goodcontent.CultivarThreads.class);
        if (ModList.get().isLoaded("part_affixes")) MinecraftForge.EVENT_BUS.register(com.goodcontent.threads.compat.goodcontent.RuinousFluxThreads.class);
        if (ModList.get().isLoaded("lineage")) MinecraftForge.EVENT_BUS.register(com.goodcontent.threads.compat.goodcontent.SchematicSubstitutionThreads.class);
        if (ModList.get().isLoaded("oc2r_machine_controls")) MinecraftForge.EVENT_BUS.register(com.goodcontent.threads.compat.goodcontent.ComputerOperationThreads.class);
        if (ModList.get().isLoaded("oc2r_wireless")) MinecraftForge.EVENT_BUS.register(com.goodcontent.threads.compat.goodcontent.WirelessReceiptThreads.class);
        if (ModList.get().isLoaded("transmission_losses")) MinecraftForge.EVENT_BUS.register(com.goodcontent.threads.compat.goodcontent.TransmissionLossThreads.class);
        if (ModList.get().isLoaded("speed_based_train_fuel")) MinecraftForge.EVENT_BUS.register(com.goodcontent.threads.compat.goodcontent.TrainFuelThreads.class);
        if (ModList.get().isLoaded("rail_beetle")) MinecraftForge.EVENT_BUS.register(com.goodcontent.threads.compat.goodcontent.RailBeetleThreads.class);
        if (ModList.get().isLoaded("pillager_scouts")) MinecraftForge.EVENT_BUS.register(com.goodcontent.threads.compat.goodcontent.PillagerCampaignThreads.class);
        MinecraftForge.EVENT_BUS.register(PackActionThreads.class);
        if (ModList.get().isLoaded("ae2")) {
            MinecraftForge.EVENT_BUS.register(Ae2Threads.class);
        }
        if (ModList.get().isLoaded("powered_chunk_loaders")) {
            MinecraftForge.EVENT_BUS.register(ArcaneChunkLoaderThreads.class);
        }
        if (ModList.get().isLoaded("spirit_shard_trading")) {
            MinecraftForge.EVENT_BUS.register(EconomyThreads.class);
        }
        if (ModList.get().isLoaded("heat_pipes")) {
            MinecraftForge.EVENT_BUS.register(HeatSyncThreads.class);
        }
        if (ModList.get().isLoaded("water_collection")) {
            MinecraftForge.EVENT_BUS.register(WaterSurvivalThreads.class);
        }
        if (ModList.get().isLoaded("lineage")) {
            MinecraftForge.EVENT_BUS.register(WorldLifecycleThreads.class);
        }
        if (ModList.get().isLoaded("cross_mod_fixes")) {
            MinecraftForge.EVENT_BUS.register(BetterContentFixesThreads.class);
        }
        if (ModList.get().isLoaded("footprints_and_death_echoes")) {
            MinecraftForge.EVENT_BUS.register(PlayerTraceThreads.class);
        }
        if (ModList.get().isLoaded("nutrition_and_metabolism")) {
            MinecraftForge.EVENT_BUS.register(SystemicSalienceThreads.class);
            MinecraftForge.EVENT_BUS.register(com.goodcontent.threads.compat.goodcontent.MetabolicDiscoveryThreads.class);
        }
        if (ModList.get().isLoaded("deaths_door")) {
            MinecraftForge.EVENT_BUS.register(DownedRevivalThreads.class);
        }
        if (ModList.get().isLoaded("timed_expeditions")) {
            MinecraftForge.EVENT_BUS.register(DimensionDrinkThreads.class);
        }
        if (ModList.get().isLoaded("per_life_rpg_stats")) {
            MinecraftForge.EVENT_BUS.register(RpgStatsThreads.class);
        }
        if (ModList.get().isLoaded("ore_deposits")) {
            MinecraftForge.EVENT_BUS.register(RealisticOresThreads.class);
        }
        if (ModList.get().isLoaded("dynamictrees")) {
            MinecraftForge.EVENT_BUS.register(DynamicTreeThreads.class);
        }
        if (ModList.get().isLoaded("sereneseasons")) {
            MinecraftForge.EVENT_BUS.register(SereneSeasonsThreads.class);
        }
        if (ModList.get().isLoaded("weather2")) {
            MinecraftForge.EVENT_BUS.register(WeatherTwoThreads.class);
        }
        if (ModList.get().isLoaded("pneumaticcraft")) {
            MinecraftForge.EVENT_BUS.register(PneumaticThreads.class);
        }
        if (ModList.get().isLoaded("powergrid")) {
            MinecraftForge.EVENT_BUS.register(PowerGridThreads.class);
        }
        if (ModList.get().isLoaded("creatingspace")) {
            MinecraftForge.EVENT_BUS.register(CreatingSpaceThreads.class);
        }
        if (ModList.get().isLoaded("ars_nouveau")) {
            MinecraftForge.EVENT_BUS.register(ArsNouveauThreads.class);
        }
        if (ModList.get().isLoaded("bloodmagic")) {
            MinecraftForge.EVENT_BUS.register(BloodMagicThreads.class);
        }
        if (ModList.get().isLoaded("goety")) {
            MinecraftForge.EVENT_BUS.register(GoetyThreads.class);
        }
        if (ModList.get().isLoaded("tconstruct")) {
            MinecraftForge.EVENT_BUS.register(TConstructThreads.class);
        }
        if (ModList.get().isLoaded("relics")) {
            MinecraftForge.EVENT_BUS.register(RelicsThreads.class);
        }
    }
}
