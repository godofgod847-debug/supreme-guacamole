package com.example.csknives;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class CsKnivesClient implements ClientModInitializer {
    public static final String MOD_ID = "csknives";
    public static KeyBinding INSPECT, CYCLE;
    public static KnifeStyle style = KnifeStyle.BUTTERFLY;

    public static int inspectTicks = -1;
    public static final int INTRO = 10, LOOP_END = 40, LENGTH = 50;
    public static int drawTicks = 99;
    private static boolean wasHolding = false;

    public static boolean isSword(ItemStack s) { return s.isIn(ItemTags.SWORDS); }

    public static boolean isSkinned(ItemStack s) {
        return s.get(DataComponentTypes.ITEM_MODEL) != null
                && s.get(DataComponentTypes.ITEM_MODEL).getNamespace().equals(MOD_ID);
    }

    /** Returns a client-side copy of the sword that renders with the knife model for its tier. */
    public static ItemStack skin(ItemStack sword) {
        if (style == KnifeStyle.OFF || !isSword(sword)) return sword;
        String path = Registries.ITEM.getId(sword.getItem()).getPath();
        String tier = "iron";
        for (String t : new String[]{"wooden", "stone", "copper", "iron", "golden", "diamond", "netherite"})
            if (path.startsWith(t)) tier = t;
        ItemStack copy = sword.copy();
        copy.set(DataComponentTypes.ITEM_MODEL, Identifier.of(MOD_ID, style.id + "_" + tier));
        return copy;
    }

    @Override
    public void onInitializeClient() {
        KeyBinding.Category cat = KeyBinding.Category.create(Identifier.of(MOD_ID, "main"));
        INSPECT = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.csknives.inspect",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_F, cat));
        CYCLE = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.csknives.cycle",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, cat));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) return;
            boolean holding = style != KnifeStyle.OFF && isSword(client.player.getMainHandStack());
            if (holding && !wasHolding) { drawTicks = 0; inspectTicks = -1; }
            wasHolding = holding;
            if (holding && drawTicks < 99) drawTicks++;

            while (CYCLE.wasPressed()) {
                style = style.next();
                inspectTicks = -1;
                client.player.sendMessage(Text.literal("Knife style: " + style.id), true);
            }
            while (INSPECT.wasPressed()) if (holding && inspectTicks < 0) inspectTicks = 0;

            if (inspectTicks >= 0) {
                inspectTicks++;
                if (!holding) inspectTicks = -1;
                else if (inspectTicks >= LOOP_END && inspectTicks < LENGTH && INSPECT.isPressed()) inspectTicks = INTRO; // hold = keep spinning
                else if (inspectTicks > LENGTH) inspectTicks = -1;
            }
        });
    }
}
