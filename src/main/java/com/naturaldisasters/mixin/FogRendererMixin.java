package com.naturaldisasters.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.naturaldisasters.client.ClientDisasters;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Reduce la visibilidad en tormentas de arena, ventiscas y humo. */
@Mixin(FogRenderer.class)
public abstract class FogRendererMixin {
    @Inject(method = "setupFog", at = @At("TAIL"))
    private static void naturaldisasters$fog(Camera camera, FogRenderer.FogMode mode, float farPlane,
                                             boolean thickFog, float partialTick, CallbackInfo ci) {
        float f = Math.min(1.0F, ClientDisasters.fog());
        if (f < 0.02F) return;
        float end = farPlane + (10.0F - farPlane) * (float) Math.sqrt(f);
        int c = ClientDisasters.fogColor();
        RenderSystem.setShaderFogStart(mode == FogRenderer.FogMode.FOG_SKY ? 0.0F : end * 0.15F);
        RenderSystem.setShaderFogEnd(end);
        RenderSystem.setShaderFogColor((c >> 16 & 255) / 255.0F, (c >> 8 & 255) / 255.0F, (c & 255) / 255.0F);
    }
}
