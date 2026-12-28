package com.goodcontent.threads.mixin;

import com.goodcontent.threads.OperationOwners;
import com.goodcontent.threads.compat.BloodMagicThreads;
import net.minecraft.server.level.ServerLevel;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wayoftime.bloodmagic.common.tile.TileAltar;

@Pseudo
@Mixin(targets = "wayoftime.bloodmagic.altar.BloodAltar", remap = false)
public abstract class BloodAltarRecipeMixin {
    @Shadow private TileAltar tileAltar;

    // This branch has already written the crafted event's output back to slot zero.
    // The other updateAltar branches can change the input's NBT without crafting.
    @Inject(method = "updateAltar", remap = false, require = 1, allow = 1,
            slice = @Slice(from = @At(value = "INVOKE", target = "Lwayoftime/bloodmagic/api/event/BloodMagicCraftedEvent$Altar;getOutput()Lnet/minecraft/world/item/ItemStack;")),
            at = @At(value = "FIELD", target = "Lwayoftime/bloodmagic/altar/BloodAltar;cooldownAfterCrafting:I", opcode = Opcodes.PUTFIELD, shift = At.Shift.AFTER))
    private void threads$crafted(CallbackInfo ci) {
        if (tileAltar.getLevel() instanceof ServerLevel && OperationOwners.owner(tileAltar) != null && !tileAltar.getItem(0).isEmpty())
            BloodMagicThreads.crafted(tileAltar);
    }
}
