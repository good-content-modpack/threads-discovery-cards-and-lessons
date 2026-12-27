package com.goodcontent.threads;

import static com.goodcontent.hudnotifications.BetterUiTheme.*;

import com.goodcontent.threads.LearningSurfaces;
import com.goodcontent.threads.mixin.LevelLoadingScreenAccessor;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.FormattedCharSequence;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import com.goodcontent.hudnotifications.NoticeTheme;
import com.goodcontent.hudnotifications.PersistentNotices;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.lwjgl.glfw.GLFW;

import java.util.List;

@Mod.EventBusSubscriber(modid = LearningSurfaces.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ThreadClient {
    static final int ART_TEXTURE_WIDTH = 256;
    static final int ART_TEXTURE_HEIGHT = 384;
    public static final KeyMapping OPEN = new KeyMapping("key.threads.open_reader", InputConstants.Type.KEYSYM,
        GLFW.GLFW_KEY_M, "key.categories.threads");
    private static UnreadThreadList unread = new UnreadThreadList(List.of(), 0);
    private static final ThreadOpenRequest OPEN_REQUEST = new ThreadOpenRequest();

    private ThreadClient() {}

    /** Uses the live KeyMapping so remaps are reflected in every reader prompt. */
    static Component readerBinding() { return OPEN.getTranslatedKeyMessage(); }

    static long beginOpen(Minecraft mc) { return OPEN_REQUEST.begin(mc.screen, mc.player, mc.getConnection(), System.nanoTime()); }

    private static void observeOpen(Minecraft mc) {
        OPEN_REQUEST.observe(mc.screen, mc.player, mc.getConnection(), System.nanoTime());
    }

    public static void receive(ThreadNetwork.Sync sync, net.minecraft.network.Connection connection) {
        var mc = Minecraft.getInstance();
        if (mc.getConnection() == null || mc.getConnection().getConnection() != connection) return;
        var cards = sync.cards();
        unread = UnreadThreadList.select(cards, PersistentNotices.LIMIT);
        if (OPEN_REQUEST.consume(sync.openToken(), mc.screen, mc.player, mc.getConnection(), System.nanoTime()))
            mc.setScreen(new ThreadDeckScreen(cards));
        else if (mc.screen instanceof ThreadDeckScreen deck) deck.updateCards(cards);
        else if (mc.screen instanceof LearningLibraryScreen library) library.updateCards(cards);
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        observeOpen(Minecraft.getInstance());
        if (OPEN.consumeClick()) ThreadNetwork.request("open", "");
        while (OPEN.consumeClick()) {}
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        OPEN_REQUEST.clear();
        unread = new UnreadThreadList(List.of(), 0);
    }

    @SubscribeEvent
    public static void screen(ScreenEvent.Init.Post event) {
        var mc = Minecraft.getInstance();
        if (event.getScreen() == mc.screen) observeOpen(mc);
        if (event.getScreen() instanceof PauseScreen) {
            int x = event.getScreen().width - 80;
            int y = 8;
            event.addListener(Button.builder(Component.literal("Threads"), button -> ThreadNetwork.request("open", ""))
                .bounds(x, y, 72, 20).build());
            return;
        }
    }

    @SubscribeEvent
    public static void contributeUnread(PersistentNotices event) {
        if (unread.empty()) return;
        var side = PersistentNotices.Side.RIGHT;
        event.heading(side, new PersistentNotices.Row(Component.literal("Threads"), readerBinding(), NoticeTheme.THREADS),
                unread.olderCount(), "hud.threads.older");
        for (var card : unread.visible()) {
            var definition = ThreadArt.BY_ID.get(card.id());
            String shortName = definition == null ? card.title() : definition.shortTitle();
            event.put(side, "threads:" + card.id(),
                    new PersistentNotices.Row(Component.literal(shortName), Component.empty(), NoticeTheme.THREADS));
        }
    }

    private static int mix(int value) {
        value ^= value >>> 16;
        value *= 0x7FEB352D;
        value ^= value >>> 15;
        value *= 0x846CA68B;
        return value ^ (value >>> 16);
    }

    static void renderSealedPlate(GuiGraphics graphics,int x,int y,int width,int height,int suitColor,int aspectColor,int seed,boolean selected) {
        graphics.fill(x-2,y-2,x+width+2,y+height+2,((selected?0xCC:0x78)<<24)|suitColor);
        graphics.fill(x, y, x + width, y + height, BACKGROUND);
        int traceAlpha = selected ? 0xB0 : 0x78;
        for (int i = 0; i < 5; i++) {
            int mixed = mix(seed + i * 71);
            int tx = x + 2 + Math.floorMod(mixed, Math.max(1, width - 4));
            int ty = y + 2 + i * Math.max(1, (height - 5) / 5);
            graphics.fill(tx, ty, Math.min(x + width - 1, tx + 2), ty + 1, withAlpha(aspectColor, traceAlpha));
        }
    }

    static void renderArt(GuiGraphics graphics, String art, int x, int y, int width, int height) {
        var id = ResourceLocation.tryParse(art);
        if (id != null) graphics.blit(id, x, y, width, height, 0.0f, 0.0f,
            ART_TEXTURE_WIDTH, ART_TEXTURE_HEIGHT, ART_TEXTURE_WIDTH, ART_TEXTURE_HEIGHT);
    }

    static void renderArt(GuiGraphics graphics, String art, int x, int y, int width, int height, float alpha) {
        graphics.flush();
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, alpha);
        renderArt(graphics, art, x, y, width, height);
        graphics.flush();
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
    }

    static String layer(String art, String layer) {
        return art.endsWith(".png") ? art.substring(0, art.length() - 4) + "_" + layer + ".png" : art + "_" + layer;
    }

    @Mod.EventBusSubscriber(modid = LearningSurfaces.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class ModEvents {
        @SubscribeEvent
        public static void keys(RegisterKeyMappingsEvent event) {
            event.register(OPEN);
        }

        @SubscribeEvent
        public static void setup(FMLClientSetupEvent event) {
            event.enqueueWork(() -> ItemProperties.register(ThreadRegistry.FACSIMILE.get(),
                new ResourceLocation(LearningSurfaces.MOD_ID, "thread_index"),
                (stack, level, entity, seed) -> ThreadArt.itemIndex(ThreadFacsimileItem.threadId(stack))));
        }
    }
}
