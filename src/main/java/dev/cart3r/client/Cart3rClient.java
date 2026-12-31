package dev.cart3r.client;

import dev.cart3r.client.build.SchematicBuilder;
import dev.cart3r.client.ui.Cart3rScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public final class Cart3rClient implements ClientModInitializer {
    public static final String MOD_ID = "cart3r_client";
    public static final SchematicBuilder BUILDER = new SchematicBuilder();
    private static KeyBinding openKey;
    private static KeyBinding toggleBuildKey;

    @Override
    public void onInitializeClient() {
        openKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.cart3r.open", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT,
                "category.cart3r"
        ));
        toggleBuildKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.cart3r.toggle_builder", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_B,
                "category.cart3r"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openKey.wasPressed()) client.setScreen(new Cart3rScreen());
            while (toggleBuildKey.wasPressed()) {
                if (BUILDER.isRunning()) BUILDER.pause();
                else BUILDER.start();
            }
            BUILDER.tick(client);
        });
    }
}
