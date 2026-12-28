package com.goodcontent.threads;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import java.util.Set;
import java.util.UUID;

/** Ownership is persisted on the native device. Observation and menu access never transfer it. */
public final class OperationOwners {
    private static final String OWNER = "LearningSurfacesOperator";
    // These concrete devices have completion hooks here or in the pinned machine-control adapter.
    // Class names avoid loading optional provider classes during unrelated vanilla placement.
    private static final Set<String> TRACKED = Set.of(
            "com.simibubi.create.content.kinetics.crank.HandCrankBlockEntity",
            "com.simibubi.create.content.kinetics.deployer.DeployerBlockEntity",
            "com.simibubi.create.content.fluids.spout.SpoutBlockEntity",
            "com.simibubi.create.content.kinetics.transmission.sequencer.SequencedGearshiftBlockEntity",
            "com.simibubi.create.content.kinetics.speedController.SpeedControllerBlockEntity",
            "com.simibubi.create.content.contraptions.chassis.StickerBlockEntity",
            "com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity",
            "org.patryk3211.powergrid.kinetics.motor.ElectricMotorBlockEntity",
            "org.patryk3211.powergrid.kinetics.motor.ConstantSpeedMotorBlockEntity",
            "slimeknights.tconstruct.smeltery.block.entity.controller.SmelteryBlockEntity",
            "slimeknights.tconstruct.smeltery.block.entity.controller.AlloyerBlockEntity",
            "wayoftime.bloodmagic.common.tile.TileAltar",
            "com.oierbravo.createsifter.content.contraptions.components.sifter.SifterBlockEntity",
            "me.desht.pneumaticcraft.common.block.entity.PressureChamberValveBlockEntity",
            "com.sammy.malum.common.block.curiosities.spirit_altar.SpiritAltarBlockEntity");
    private OperationOwners() {}
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void placed(BlockEvent.EntityPlaceEvent event) {
        if (event.isCanceled() || !(event.getEntity() instanceof ServerPlayer player)) return;
        if (event instanceof BlockEvent.EntityMultiPlaceEvent multi) {
            for (var snapshot : multi.getReplacedBlockSnapshots()) assignPlacement(event, snapshot, player);
        } else assignPlacement(event, event.getBlockSnapshot(), player);
    }
    private static void assignPlacement(BlockEvent.EntityPlaceEvent event, net.minecraftforge.common.util.BlockSnapshot snapshot, ServerPlayer player) {
        var device = event.getLevel().getBlockEntity(snapshot.getPos());
        if (device != null && device.getBlockState().getBlock() != snapshot.getReplacedBlock().getBlock()
                && automaticallyTracked(device.getClass().getName())) configure(device, player.getUUID());
    }
    static boolean automaticallyTracked(String type) { return TRACKED.contains(type); }
    public static void configure(BlockEntity device, UUID player) {
        if (device == null || player == null || !(device.getLevel() instanceof ServerLevel)) return;
        if (player.equals(owner(device))) return;
        device.getPersistentData().putUUID(OWNER, player);
        device.setChanged();
    }
    public static UUID owner(BlockEntity device) {
        return device != null && device.getPersistentData().hasUUID(OWNER) ? device.getPersistentData().getUUID(OWNER) : null;
    }
    public static void completed(BlockEntity device, String type, String value, String context) {
        completed(device, device, type, value, context);
    }
    public static void completed(BlockEntity device, BlockEntity outcome, String type, String value, String context) {
        boolean hasRoute = ThreadSignals.tracksType(type), observesWork = hasWorkObserver();
        if (!hasRoute && !observesWork) return;
        UUID owner = owner(device);
        if (owner == null || !(device.getLevel() instanceof ServerLevel level) || outcome.getLevel() != level) return;
        String operation = UUID.randomUUID().toString();
        if (hasRoute) ThreadSignals.emit(level.getServer(), owner, type, value, operation, context);
        if (observesWork)
            com.goodcontent.threads.compat.goodcontent.ArcaneChunkLoaderThreads.workCompleted(level, outcome.getBlockPos(), owner, operation, context);
    }

    public static boolean needsCompletion(String type) { return ThreadSignals.tracksType(type) || hasWorkObserver(); }

    public static boolean hasWorkObserver() {
        return net.minecraftforge.fml.ModList.get().isLoaded("powered_chunk_loaders");
    }

    /** Keep the independent provider witness without constructing unused discovery evidence. */
    public static void workCompleted(BlockEntity device, String context) { workCompleted(device, device, context); }
    public static void workCompleted(BlockEntity device, BlockEntity outcome, String context) {
        if (!hasWorkObserver()) return;
        UUID owner = owner(device);
        if (owner != null && device.getLevel() instanceof ServerLevel level && outcome.getLevel() == level)
            com.goodcontent.threads.compat.goodcontent.ArcaneChunkLoaderThreads.workCompleted(
                    level, outcome.getBlockPos(), owner, UUID.randomUUID().toString(), context);
    }
}
