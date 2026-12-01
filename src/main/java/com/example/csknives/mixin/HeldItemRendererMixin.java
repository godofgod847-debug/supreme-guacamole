package com.example.csknives.mixin;

import com.example.csknives.CsKnivesClient;
import com.example.csknives.KnifeStyle;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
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

    private static float smooth(float x) {
        x = MathHelper.clamp(x, 0f, 1f);
        return x * x * (3f - 2f * x);
    }

    /** Rotate around the point where the hand holds the knife (view space), not around the camera. */
    private static void rotateAboutHand(MatrixStack m, float side, float rx, float ry, float rz) {
        float px = 0.56f * side, py = -0.45f, pz = -0.75f;
        m.translate(px, py, pz);
        m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(ry));
        m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(rx));
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(rz));
        m.translate(-px, -py, -pz);
    }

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

        boolean butterfly = CsKnivesClient.style == KnifeStyle.BUTTERFLY;
        float side = player.getMainArm() == Arm.RIGHT ? 1f : -1f;

        // DRAW: knife comes up from below with a quick flip
        if (CsKnivesClient.drawTicks < 14) {
            float t = (CsKnivesClient.drawTicks + tickProgress) / 14f;
            float e = 1f - (float) Math.pow(1f - MathHelper.clamp(t, 0f, 1f), 3);
            m.translate(0f, -0.5f * (1f - e), 0f);
            rotateAboutHand(m, side, -(butterfly ? 360f : 540f) * (1f - e), 0f, 20f * (1f - e));
        }

        // SWING: short slash toward the target
        if (swing > 0f) {
            float s = MathHelper.sin(swing * (float) Math.PI);
            float s2 = MathHelper.sin(MathHelper.sqrt(swing) * (float) Math.PI);
            m.translate(-0.12f * s2 * side, 0.06f * s, -0.25f * s);
            rotateAboutHand(m, side, -35f * s, 28f * s2 * side, -20f * s * side);
        }

        // INSPECT
        if (CsKnivesClient.inspectTicks >= 0) {
            float t = CsKnivesClient.inspectTicks + tickProgress;
            float in = MathHelper.clamp(t / CsKnivesClient.INTRO, 0f, 1f)
                     - MathHelper.clamp((t - CsKnivesClient.LOOP_END) / (CsKnivesClient.LENGTH - CsKnivesClient.LOOP_END), 0f, 1f);
            in = smooth(in);
            float s = MathHelper.clamp((t - CsKnivesClient.INTRO) / (CsKnivesClient.LOOP_END - CsKnivesClient.INTRO), 0f, 1f);
            float tau = (float) (Math.PI * 2.0);

            // bring the knife toward the centre of the screen
            m.translate(-0.30f * side * in, 0.14f * in, 0.12f * in);

            if (butterfly) {
                // present side-on, flick one flip, pause, flick a second, small wrist roll
                float flips = 360f * smooth(s / 0.42f) + 360f * smooth((s - 0.5f) / 0.42f);
                float roll = 14f * MathHelper.sin(tau * 2f * s) * in;
                rotateAboutHand(m, side, flips, 28f * in * side, roll - 8f * in);
            } else {
                // karambit: fast spin around the finger ring, speed pulses like a real flick
                float se = s + 0.05f * MathHelper.sin(2f * tau * s);
                float spin = 1080f * se;
                float wobbleY = 22f * MathHelper.sin(tau * s) * in;
                float wobbleZ = 10f * MathHelper.sin(2f * tau * s) * in;
                rotateAboutHand(m, side, spin, 20f * in * side + wobbleY, wobbleZ - 6f * in);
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
