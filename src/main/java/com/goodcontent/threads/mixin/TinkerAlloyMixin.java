package com.goodcontent.threads.mixin;
import com.goodcontent.threads.compat.TConstructThreads;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import slimeknights.mantle.block.entity.MantleBlockEntity;
import slimeknights.tconstruct.library.recipe.alloying.IAlloyTank;
@Pseudo
@Mixin(targets = "slimeknights.tconstruct.smeltery.block.entity.module.alloying.MultiAlloyingModule", remap = false)
public abstract class TinkerAlloyMixin {
    @Shadow private MantleBlockEntity parent;
    @Shadow @Final private IAlloyTank alloyTank;
    @Unique private java.util.List<net.minecraftforge.fluids.FluidStack> threads$before;
    @Inject(method = "doAlloy", at = @At("HEAD"), remap = false)
    private void threads$before(CallbackInfo ci) {
        threads$before = null;
        if (!(parent.getLevel() instanceof net.minecraft.server.level.ServerLevel)
                || !com.goodcontent.threads.OperationOwners.hasWorkObserver()
                || com.goodcontent.threads.OperationOwners.owner(parent) == null) return;
        threads$before = new java.util.ArrayList<>(alloyTank.getTanks());
        for (int i = 0; i < alloyTank.getTanks(); i++) threads$before.add(alloyTank.getFluidInTank(i).copy());
    }
    @Inject(method = "doAlloy", at = @At("RETURN"), remap = false)
    private void threads$alloyed(CallbackInfo ci) {
        var before = threads$before;
        threads$before = null;
        if (before == null) return;
        if (before.size() != alloyTank.getTanks()) { TConstructThreads.alloyed(parent); return; }
        for (int i = 0; i < before.size(); i++) {
            var after = alloyTank.getFluidInTank(i);
            if (before.get(i).getAmount() != after.getAmount() || !before.get(i).isFluidEqual(after)) {
                TConstructThreads.alloyed(parent); return;
            }
        }
    }
}
