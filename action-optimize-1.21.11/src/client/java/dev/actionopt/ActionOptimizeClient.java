package dev.actionopt;

import dev.actionopt.anim.FirstPersonFx;
import dev.actionopt.autotest.AutoTest;
import dev.actionopt.config.ActionConfig;
import dev.actionopt.gui.ActionConfigScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.util.Identifier;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public final class ActionOptimizeClient implements ClientModInitializer {
    public static KeyBinding configKey;

    @Override
    public void onInitializeClient() {
        ActionConfig.get();
        configKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.actionopt.config", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, KeyBinding.Category.create(Identifier.of("actionopt", "config"))));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (configKey.wasPressed()) {
                client.setScreen(new ActionConfigScreen());
            }
            FirstPersonFx.tick(client);
            if (Boolean.getBoolean("actionopt.autotest")) {
                AutoTest.tick(client);
            }
        });
    }
}
