package com.jessetech.xwmscanner.client;

import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

/** Stable identity used to keep survey files from different worlds/servers apart. */
public final class ClientSession {
    private ClientSession() {
    }

    public static String key(Minecraft minecraft) {
        MinecraftServer integrated = minecraft.getSingleplayerServer();
        if (integrated != null) {
            return "singleplayer:" + integrated.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize();
        }
        if (minecraft.getCurrentServer() != null) {
            return "multiplayer:" + minecraft.getCurrentServer().ip.trim().toLowerCase(Locale.ROOT);
        }
        return null;
    }
}
