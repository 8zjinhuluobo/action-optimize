package dev.actionopt.mixin;

import dev.actionopt.anim.LimbBender;
import dev.actionopt.anim.ModelPoseApplier;
import dev.actionopt.anim.PoseInput;
import dev.actionopt.anim.RootedBipedModel;
import dev.actionopt.anim.Telemetry;
import dev.actionopt.anim.ThirdPersonPose;
import dev.actionopt.config.ActionConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Function;

@Mixin(BipedEntityModel.class)
public abstract class BipedEntityModelMixin implements RootedBipedModel {
    @Unique
    private ModelPart actionoptRoot;

    @Inject(method = "<init>(Lnet/minecraft/client/model/ModelPart;Ljava/util/function/Function;)V", at = @At("RETURN"))
    private void actionopt$captureRoot(ModelPart modelPart, Function<Identifier, RenderLayer> function, CallbackInfo ci) {
        this.actionoptRoot = modelPart;
    }

    @Override
    public ModelPart actionopt$getRootPart() {
        return this.actionoptRoot;
    }

    @Inject(method = "setAngles(Lnet/minecraft/client/render/entity/state/BipedEntityRenderState;)V", at = @At("TAIL"))
    private void actionopt$thirdPerson(BipedEntityRenderState state, CallbackInfo ci) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null || client.player == null) return;
        if (!(state instanceof PlayerEntityRenderState playerState)) return;
        Entity entity = client.world.getEntityById(playerState.id);
        if (!(entity instanceof PlayerEntity player)) return;
        BipedEntityModel<?> self = (BipedEntityModel<?>) (Object) this;
        if (!(self instanceof PlayerEntityModel playerModel)) return;

        ActionConfig cfg = ActionConfig.get();
        ModelPart root = this.actionoptRoot;
        ModelPart pelvis = self.body.hasChild(LimbBender.PELVIS_CHILD) ? self.body.getChild(LimbBender.PELVIS_CHILD) : null;
        if (!cfg.enabled || !cfg.thirdPerson) {
            LimbBender.clear(playerModel);
            Telemetry.recordThirdPerson(new ThirdPersonPose(), state.relativeHeadYaw, self.body.yaw, self.body.roll, pelvis, self.body.originY);
            return;
        }

        PoseInput in = new PoseInput();
        in.limbAngle = state.limbSwingAnimationProgress;
        in.limbDistance = MathHelper.clamp(state.limbSwingAmplitude / Math.max(0.01f, state.limbAmplitudeInverse), 0.0f, 1.0f);
        in.animationProgress = state.age;
        in.handSwingProgress = state.handSwingProgress;
        in.sprinting = player.isSprinting();
        in.sneaking = state.isInSneakingPose || player.isSneaking();
        in.gliding = state.isGliding;
        in.swimming = state.isSwimming;
        in.vehicle = state.hasVehicle;
        in.usingItem = state.isUsingItem
                || (state.rightArmPose != BipedEntityModel.ArmPose.EMPTY && state.rightArmPose != BipedEntityModel.ArmPose.ITEM)
                || (state.leftArmPose != BipedEntityModel.ArmPose.EMPTY && state.leftArmPose != BipedEntityModel.ArmPose.ITEM);
        in.armsBusy = in.usingItem;
        in.grounded = player.isOnGround();
        in.fall = (float) player.fallDistance;
        in.rise = player.getVelocity().y > 0.08 ? 1.0f : 0.0f;
        in.swingActive = state.handSwingProgress > 0.01f;
        if (player == client.player && player instanceof ClientPlayerEntity cp && cp.input != null) {
            net.minecraft.util.math.Vec2f mv = cp.input.getMovementInput();
            in.strafe = mv.x;
            in.forward = mv.y;
        } else {
            in.strafe = 0.0f;
            in.forward = player.isSprinting() ? 1.0f : 0.0f;
        }

        ThirdPersonPose pose = ThirdPersonPose.compute(in, cfg);
        if (pose.limbArticulation) {
            // Epic-Fight-style stride: tame vanilla's huge hip/shoulder swings so the thighs stay under the pelvis.
            float legScale = in.sprinting ? 0.52f : (in.limbDistance > 0.05f ? 0.78f : 1.0f);
            self.rightLeg.pitch *= legScale;
            self.leftLeg.pitch *= legScale;
            if (in.limbDistance > 0.05f) {
                float armScale = in.sprinting ? 0.56f : 0.80f;
                self.rightArm.pitch *= armScale;
                self.leftArm.pitch *= armScale;
            }
        }
        ModelPoseApplier.apply(self, pose);
        LimbBender.apply(playerModel, pose, root);
        if (self.body.hasChild(LimbBender.PELVIS_CHILD)) {
            pelvis = self.body.getChild(LimbBender.PELVIS_CHILD);
        }
        Telemetry.recordThirdPerson(pose, state.relativeHeadYaw, self.body.yaw, self.body.roll, pelvis, self.body.originY);
    }
}
