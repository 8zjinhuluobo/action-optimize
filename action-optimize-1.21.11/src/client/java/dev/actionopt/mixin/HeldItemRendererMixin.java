package dev.actionopt.mixin;

import dev.actionopt.anim.FirstPersonFx;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public abstract class HeldItemRendererMixin {
    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"))
    private void actionopt$fpBegin(AbstractClientPlayerEntity player, float tickProgress, float pitch, Hand hand,
                                   float swingProgress, ItemStack item, float equipProgress, MatrixStack matrices,
                                   OrderedRenderCommandQueue queue, int light, CallbackInfo ci) {
        if (player.isUsingSpyglass()) return;
        matrices.push();
        if (player instanceof ClientPlayerEntity clientPlayer) {
            FirstPersonFx.apply(matrices, clientPlayer, hand, swingProgress, equipProgress, tickProgress);
        }
    }

    @Inject(method = "renderFirstPersonItem", at = @At("RETURN"))
    private void actionopt$fpEnd(AbstractClientPlayerEntity player, float tickProgress, float pitch, Hand hand,
                                 float swingProgress, ItemStack item, float equipProgress, MatrixStack matrices,
                                 OrderedRenderCommandQueue queue, int light, CallbackInfo ci) {
        if (player.isUsingSpyglass()) return;
        matrices.pop();
    }
}
