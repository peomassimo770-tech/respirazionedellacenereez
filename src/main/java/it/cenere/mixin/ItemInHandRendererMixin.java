package it.cenere.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.cenere.Anim;
import it.cenere.CenereMod;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {
    @Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
    private void cenere$colpo(AbstractClientPlayer player, float partial, float pitch, InteractionHand hand,
                              float swing, ItemStack stack, float equip, PoseStack pose, MultiBufferSource buffer,
                              int light, CallbackInfo ci) {
        if (hand != InteractionHand.MAIN_HAND || !stack.is(CenereMod.KATANA)) return;
        float[] a = Anim.primaPersona(player, partial);
        if (a == null) return;
        boolean left = player.getMainArm() == HumanoidArm.LEFT;
        float m = left ? -1 : 1;
        pose.pushPose();
        pose.translate(m * (0.56f + a[0]), -0.52f + a[1], -0.72f + a[2]);
        pose.mulPose(Axis.ZP.rotationDegrees(m * a[5]));
        pose.mulPose(Axis.YP.rotationDegrees(m * a[4]));
        pose.mulPose(Axis.XP.rotationDegrees(a[3]));
        ((ItemInHandRenderer) (Object) this).renderItem(player, stack,
                left ? ItemDisplayContext.FIRST_PERSON_LEFT_HAND : ItemDisplayContext.FIRST_PERSON_RIGHT_HAND,
                left, pose, buffer, light);
        pose.popPose();
        ci.cancel();
    }
}
