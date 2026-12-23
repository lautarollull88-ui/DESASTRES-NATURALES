package com.naturaldisasters.mixin;

import com.naturaldisasters.client.ClientDisasters;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Sacudida de cámara: solo visual, no mueve al jugador. */
@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow private float yRot;
    @Shadow private float xRot;
    @Shadow protected abstract void setRotation(float yRot, float xRot);

    @Inject(method = "setup", at = @At("TAIL"))
    private void naturaldisasters$shake(BlockGetter level, Entity entity, boolean detached, boolean mirrored,
                                        float partialTick, CallbackInfo ci) {
        float s = ClientDisasters.shake();
        if (s < 0.01F) return;
        double t = (entity.tickCount + partialTick) * 2.3;
        setRotation(yRot + (float) (Math.sin(t * 1.7) * s * 0.6), xRot + (float) (Math.cos(t * 2.3) * s * 0.6));
    }
}
