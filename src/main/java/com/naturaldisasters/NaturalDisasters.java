package com.naturaldisasters;

import com.naturaldisasters.command.DisasterCommand;
import com.naturaldisasters.config.ModConfig;
import com.naturaldisasters.core.DisasterManager;
import com.naturaldisasters.net.Net;
import com.naturaldisasters.registry.ModContent;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class NaturalDisasters implements ModInitializer {
    public static final String MOD_ID = "naturaldisasters";
    public static final Logger LOG = LoggerFactory.getLogger(MOD_ID);

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        ModConfig.load();
        ModContent.register();
        Net.registerCommon();
        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) -> DisasterCommand.register(dispatcher));
        ServerTickEvents.END_SERVER_TICK.register(DisasterManager::tick);
        ServerLifecycleEvents.SERVER_STOPPING.register(DisasterManager::shutdown);
    }
}
