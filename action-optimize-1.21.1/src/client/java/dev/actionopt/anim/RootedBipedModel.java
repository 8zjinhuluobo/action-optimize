package dev.actionopt.anim;

import net.minecraft.client.model.ModelPart;

/** Implemented by the 1.21.1 BipedEntityModel mixin to expose the model root part. */
public interface RootedBipedModel {
    ModelPart actionopt$getRootPart();
}
