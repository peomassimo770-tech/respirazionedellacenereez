package it.cenere.mixin;

import it.cenere.Anim;
import it.cenere.CenereMod;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin {
    @Shadow @Final public ModelPart rightArm;
    @Shadow @Final public ModelPart leftArm;
    @Shadow @Final public ModelPart body;

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void cenere$colpo(LivingEntity e, float limbSwing, float limbAmount, float age, float yaw, float pitch,
                              CallbackInfo ci) {
        if (!e.getMainHandItem().is(CenereMod.KATANA)) return;
        float[] a = Anim.terzaPersona(e, age - e.tickCount);
        if (a == null) return;
        rightArm.xRot = a[0];
        rightArm.yRot = a[1];
        rightArm.zRot = a[2];
        // presa a due mani e busto che accompagna il taglio
        leftArm.xRot = a[0] * 0.9f;
        leftArm.yRot = a[1] + 0.55f;
        leftArm.zRot = 0;
        body.yRot = a[1] * 0.25f;
    }
}
