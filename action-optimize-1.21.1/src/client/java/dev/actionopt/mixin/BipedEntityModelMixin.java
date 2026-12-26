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
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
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
    private void actionopt$captureRoot(ModelPart root, Function<Identifier, RenderLayer> layerFactory, CallbackInfo ci) {
        this.actionoptRoot = root;
    }

    @Override
    public ModelPart actionopt$getRootPart() {
        return this.actionoptRoot;
    }

    @Inject(method = "setAngles(Lnet/minecraft/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void actionopt$thirdPerson(LivingEntity livingEntity, float limbAngle, float limbDistance,
                                       float animationProgress, float headYaw, float headPitch, CallbackInfo ci) {
        if (!(livingEntity instanceof PlayerEntity player)) return;
        BipedEntityModel<?> self = (BipedEntityModel<?>) (Object) this;
        if (!(self instanceof PlayerEntityModel<?> playerModel)) return;

        ActionConfig cfg = ActionConfig.get();
        ModelPart root = this.actionoptRoot;
        ModelPart pelvis = self.body.hasChild(LimbBender.PELVIS_CHILD) ? self.body.getChild(LimbBender.PELVIS_CHILD) : null;
        if (!cfg.enabled || !cfg.thirdPerson) {
            LimbBender.clear(playerModel);
            Telemetry.recordThirdPerson(new ThirdPersonPose(), headYaw, self.body.yaw, self.body.roll, pelvis, self.body.pivotY);
            return;
        }

        PoseInput in = new PoseInput();
        in.limbAngle = limbAngle;
        in.limbDistance = limbDistance;
        in.animationProgress = animationProgress;
        in.handSwingProgress = self.handSwingProgress;
        in.sprinting = player.isSprinting();
        in.sneaking = player.isInSneakingPose() || player.isSneaking();
        in.gliding = player.isFallFlying();
        in.swimming = player.isInSwimmingPose();
        in.vehicle = player.hasVehicle();
        in.usingItem = player.isUsingItem()
                || (self.rightArmPose != BipedEntityModel.ArmPose.EMPTY && self.rightArmPose != BipedEntityModel.ArmPose.ITEM)
                || (self.leftArmPose != BipedEntityModel.ArmPose.EMPTY && self.leftArmPose != BipedEntityModel.ArmPose.ITEM);
        in.armsBusy = in.usingItem;
        in.grounded = player.isOnGround();
        in.fall = player.fallDistance;
        in.rise = player.getVelocity().y > 0.08 ? 1.0f : 0.0f;
        in.swingActive = self.handSwingProgress > 0.01f;
        if (player instanceof ClientPlayerEntity cp && cp.input != null) {
            in.strafe = cp.input.movementSideways;
            in.forward = cp.input.movementForward;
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
        Telemetry.recordThirdPerson(pose, headYaw, self.body.yaw, self.body.roll, pelvis, self.body.pivotY);
    }
}
