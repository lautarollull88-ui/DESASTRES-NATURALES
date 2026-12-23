package com.naturaldisasters.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.naturaldisasters.client.particle.SpriteParticle;
import com.naturaldisasters.net.Net;
import com.naturaldisasters.registry.ModContent;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.RenderType;
import org.lwjgl.glfw.GLFW;

public class NaturalDisastersClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ParticleFactoryRegistry r = ParticleFactoryRegistry.getInstance();
        // (tamaño, gravedad, vida en ticks, giro)
        r.register(ModContent.SAND, s -> new SpriteParticle.Provider(s, 0.18F, 0.05F, 30, 0.1F));
        r.register(ModContent.DUST, s -> new SpriteParticle.Provider(s, 1.4F, 0.0F, 45, 0.02F));
        r.register(ModContent.DEBRIS, s -> new SpriteParticle.Provider(s, 0.28F, 0.3F, 35, 0.4F));
        r.register(ModContent.FOAM, s -> new SpriteParticle.Provider(s, 0.7F, 0.4F, 25, 0.05F));
        r.register(ModContent.HAIL, s -> new SpriteParticle.Provider(s, 0.16F, 1.2F, 30, 0.2F));
        r.register(ModContent.EMBER, s -> new SpriteParticle.Provider(s, 0.12F, -0.05F, 40, 0.2F));
        r.register(ModContent.SNOW, s -> new SpriteParticle.Provider(s, 0.14F, 0.1F, 35, 0.1F));
        BlockRenderLayerMap.INSTANCE.putBlock(ModContent.SAND_LAYER, RenderType.solid());

        KeyMapping key = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.naturaldisasters.menu",
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_N, "category.naturaldisasters"));

        ClientPlayNetworking.registerGlobalReceiver(Net.Sync.TYPE, (payload, context) ->
                context.client().execute(() -> ClientDisasters.update(payload.states())));
        ClientPlayNetworking.registerGlobalReceiver(Net.OpenMenu.TYPE, (payload, context) ->
                context.client().execute(() -> context.client().setScreen(new DisasterScreen())));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientDisasters.clear());

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (key.consumeClick()) {
                if (client.player != null && client.screen == null) client.setScreen(new DisasterScreen());
            }
            ClientDisasters.tick(client);
        });
        HudRenderCallback.EVENT.register((graphics, delta) -> ClientDisasters.renderOverlay(graphics));
    }
}
