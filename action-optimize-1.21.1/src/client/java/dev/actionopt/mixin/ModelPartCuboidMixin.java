package dev.actionopt.mixin;

import dev.actionopt.anim.ActionOptCuboidCapture;
import net.minecraft.client.model.ModelPart;
import net.minecraft.util.math.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Set;

@Mixin(ModelPart.Cuboid.class)
public abstract class ModelPartCuboidMixin {
    @Inject(method = "<init>(IIFFFFFFFFFZFFLjava/util/Set;)V", at = @At("RETURN"))
    private void actionopt$capture(int u, int v, float x, float y, float z, float sx, float sy, float sz,
                                   float ex, float ey, float ez, boolean mirror, float texW, float texH,
                                   Set<Direction> dirs, CallbackInfo ci) {
        ActionOptCuboidCapture.capture((ModelPart.Cuboid) (Object) this, u, v, x, y, z, sx, sy, sz,
                ex, ey, ez, mirror, texW, texH, dirs);
    }
}
