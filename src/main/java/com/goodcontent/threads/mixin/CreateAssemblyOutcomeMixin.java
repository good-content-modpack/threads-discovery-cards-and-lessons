package com.goodcontent.threads.mixin;
import com.goodcontent.threads.OperationOwners;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import com.simibubi.create.content.kinetics.deployer.DeployerBlockEntity;
import java.util.stream.Stream;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.util.*;
@Pseudo
@Mixin(targets = "com.simibubi.create.content.kinetics.deployer.BeltDeployerCallbacks", remap = false)
public abstract class CreateAssemblyOutcomeMixin {
    @Unique private static final ThreadLocal<Boolean> threads$precision = ThreadLocal.withInitial(() -> false);
    // Manufacturing decorates applyRecipeOn with fitted settings. Observe its returned list
    // immediately before Create maps it to belt stacks instead of redirecting the same call.
    @Redirect(method = "activate", at = @At(value = "INVOKE", ordinal = 0,
        target = "Ljava/util/List;stream()Ljava/util/stream/Stream;"), remap = false, require = 1, allow = 1)
    private static Stream<ItemStack> threads$result(List<ItemStack> outputs, TransportedItemStack transported,
            TransportedItemStackHandlerBehaviour handler, DeployerBlockEntity deployer, Recipe<?> recipe) {
        ItemStack input = transported.stack;
        threads$precision.set(input.hasTag() && input.getTag().contains("SequencedAssembly") && outputs.stream().anyMatch(s -> !s.isEmpty()
            && net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(s.getItem()).toString().equals("create:precision_mechanism")));
        return outputs.stream();
    }
    @Inject(method = "activate", at = @At("TAIL"), remap = false)
    private static void threads$finished(TransportedItemStack input, TransportedItemStackHandlerBehaviour handler, DeployerBlockEntity deployer, Recipe<?> recipe, CallbackInfo ci) {
        if (threads$precision.get()) OperationOwners.completed(deployer, "precision_complete", "create:precision_mechanism", "The complete sequence produced a Precision Mechanism");
        threads$precision.remove();
    }
}
