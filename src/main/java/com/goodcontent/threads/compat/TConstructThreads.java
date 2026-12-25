package com.goodcontent.threads.compat;
import com.goodcontent.threads.OperationOwners;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import slimeknights.tconstruct.library.tools.part.IToolPart;
public final class TConstructThreads {
    private TConstructThreads() {}
    // Match field replacement inputs, not repair kits or casts.
    public static boolean isToolPart(ItemStack stack) {
        return stack.getItem() instanceof IToolPart;
    }
    /** Ownership comes from constructing the controller, never inspecting alloyable tanks. */
    public static void alloyed(BlockEntity smeltery) {
        OperationOwners.completed(smeltery, "alloy_cast", "tconstruct", "Component fluids became an alloy");
    }
}
