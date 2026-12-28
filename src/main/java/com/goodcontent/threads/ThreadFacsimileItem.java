package com.goodcontent.threads;

import com.goodcontent.threads.compat.goodcontent.WorldLifecycleThreads;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraftforge.fml.ModList;
import org.jetbrains.annotations.Nullable;
import java.io.IOException;
import java.util.List;

public final class ThreadFacsimileItem extends Item {
    private static final String THREAD="Thread",COLLECTOR="Collector",COLLECTOR_ID="CollectorId",LINEAGE="Lineage";
    ThreadFacsimileItem(Properties properties){super(properties);}
    public static ItemStack create(String id,ServerPlayer player){
        var stack=new ItemStack(ThreadRegistry.FACSIMILE.get());var tag=stack.getOrCreateTag();tag.putString(THREAD,id);tag.putString(COLLECTOR,player.getGameProfile().getName());tag.putUUID(COLLECTOR_ID,player.getUUID());
        if(!ModList.get().isLoaded("lineage")){tag.putString(LINEAGE,"world");return stack;}
        try{tag.putString(LINEAGE,WorldLifecycleThreads.lineageId(player.server));}catch(IOException ignored){tag.putString(LINEAGE,"world");}
        return stack;
    }
    public static String threadId(ItemStack stack){return stack.hasTag()?stack.getTag().getString(THREAD):"";}
    @Override public Component getName(ItemStack stack){var d=ThreadDefinitions.INSTANCE.get(threadId(stack));return d==null?super.getName(stack):Component.literal(d.title()+" — Card Copy");}
    @Override public void appendHoverText(ItemStack stack,@Nullable Level level,List<Component> tooltip,TooltipFlag flag){
        appendProvenance(stack.getTag(), tooltip);
    }
    static void appendProvenance(@Nullable net.minecraft.nbt.CompoundTag tag, List<Component> tooltip){
        if(tag!=null){
            String collector=tag.getString(COLLECTOR), lineage=tag.getString(LINEAGE);
            if(!collector.isBlank())tooltip.add(Component.literal("Collected by "+collector).withStyle(ChatFormatting.GRAY));
            if(!lineage.isBlank())tooltip.add(Component.literal("Lineage "+lineage).withStyle(ChatFormatting.DARK_GRAY));
        }
        tooltip.add(Component.literal("Legacy display copy. Does not unlock cards or give rewards.").withStyle(ChatFormatting.ITALIC,ChatFormatting.DARK_GRAY));
    }
}
