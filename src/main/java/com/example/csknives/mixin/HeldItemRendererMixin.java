package com.example.csknives.mixin;

import com.example.csknives.CsKnivesClient;
import com.example.csknives.KnifeStyle;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public class HeldItemRendererMixin {

    /** Swap the sword for the knife-skinned copy. */
    @ModifyVariable(method = "renderFirstPersonItem", at = @At("HEAD"), argsOnly = true)
    private ItemStack csknives$skin(ItemStack stack) {
        return CsKnivesClient.skin(stack);
    }

    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"))
    private void csknives$begin(AbstractClientPlayerEntity player, float tickProgress, float pitch, Hand hand,
                                float swing, ItemStack stack, float equip, MatrixStack m,
                                OrderedRenderCommandQueue queue, int light, CallbackInfo ci) {
        m.push();
        if (hand != Hand.MAIN_HAND) return;
        if (CsKnivesClient.style == KnifeStyle.OFF) return;
        if (!CsKnivesClient.isSword(stack) && !CsKnivesClient.isSkinned(stack)) return;

        // DRAW
        if (CsKnivesClient.drawTicks < 12) {
            float t = (CsKnivesClient.drawTicks + tickProgress) / 12f;
            float e = 1f - (1f - t) * (1f - t);
            m.translate(0f, -0.6f * (1f - e), 0.1f * (1f - e));
            m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-70f * (1f - e)));
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(25f * (1f - e)));
        }

        // SLASH
        if (swing > 0f) {
            float s = MathHelper.sin(swing * (float) Math.PI);
            float s2 = MathHelper.sin(MathHelper.sqrt(swing) * (float) Math.PI);
            m.translate(-0.25f * s2, 0.1f * s, -0.35f * s);
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-55f * s));
            m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(40f * s2));
            m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-30f * s));
        }

        // INSPECT
        if (CsKnivesClient.inspectTicks >= 0) {
            float t = CsKnivesClient.inspectTicks + tickProgress;
            float in = MathHelper.clamp(t / CsKnivesClient.INTRO, 0f, 1f)
                     - MathHelper.clamp((t - CsKnivesClient.LOOP_END) / (CsKnivesClient.LENGTH - CsKnivesClient.LOOP_END), 0f, 1f);
            float spin = MathHelper.clamp((t - CsKnivesClient.INTRO) / (CsKnivesClient.LOOP_END - CsKnivesClient.INTRO), 0f, 1f);

            m.translate(-0.22f * in, 0.12f * in, 0.18f * in);

            if (CsKnivesClient.style == KnifeStyle.BUTTERFLY) {
                // two full flips toward the camera with a small sideways twirl in between
                m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-25f * in));
                m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-720f * spin));
                m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(40f * in * MathHelper.sin(spin * (float) Math.PI * 4f)));
                m.translate(0f, 0.05f * in * MathHelper.sin(spin * (float) Math.PI * 4f), 0f);
            } else {
                // karambit: fast spin around the finger ring (roll), three turns, slight tilt
                m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-30f * in));
                m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(25f * in));
                m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-1080f * spin));
            }
        }
    }

    @Inject(method = "renderFirstPersonItem", at = @At("RETURN"))
    private void csknives$end(AbstractClientPlayerEntity player, float tickProgress, float pitch, Hand hand,
                              float swing, ItemStack stack, float equip, MatrixStack m,
                              OrderedRenderCommandQueue queue, int light, CallbackInfo ci) {
        m.pop();
    }
}
