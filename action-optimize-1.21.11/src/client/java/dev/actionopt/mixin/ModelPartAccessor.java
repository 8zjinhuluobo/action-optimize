package dev.actionopt.mixin;

import net.minecraft.client.model.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;
import java.util.Map;

@Mixin(ModelPart.class)
public interface ModelPartAccessor {
    @Accessor("cuboids")
    List<ModelPart.Cuboid> actionopt$getCuboids();

    @Mutable
    @Accessor("cuboids")
    void actionopt$setCuboids(List<ModelPart.Cuboid> cuboids);

    @Accessor("children")
    Map<String, ModelPart> actionopt$getChildren();

    @Mutable
    @Accessor("children")
    void actionopt$setChildren(Map<String, ModelPart> children);
}
