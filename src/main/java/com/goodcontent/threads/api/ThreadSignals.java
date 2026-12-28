package com.goodcontent.threads.api;

import net.minecraft.server.level.ServerPlayer;

/** Stable optional integration surface for completed native actions. */
public final class ThreadSignals {
    private ThreadSignals() {}

    /** @deprecated No credit is granted without a stable completed-operation token.
     * Use {@link #emit(ServerPlayer, String, String, String)} and keep the token unchanged on retries.
     */
    @Deprecated
    public static void emit(ServerPlayer player, String type, String value) {
        com.goodcontent.threads.ThreadSignals.emit(player, type, value);
    }

    /** Emits native evidence belonging to one bounded gameplay episode. */
    public static void emit(ServerPlayer player, String type, String value, String correlationToken) {
        com.goodcontent.threads.ThreadSignals.emit(player, type, value, correlationToken);
    }

    public static void emit(ServerPlayer player,String type,String value,String correlation,String context){com.goodcontent.threads.ThreadSignals.emit(player,type,value,correlation,context);}
    public static void emit(net.minecraft.server.MinecraftServer server,java.util.UUID player,String type,String value,String correlation,String context){com.goodcontent.threads.ThreadSignals.emit(server,player,type,value,correlation,context);}
}
