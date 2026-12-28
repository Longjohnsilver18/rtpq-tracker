package de.rtpfinder;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.glfw.GLFW;

public class RtpFinder implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Config.load();
        KeyMapping.Category category = KeyMapping.Category.register(
                ResourceLocation.fromNamespaceAndPath("rtpfinder", "main"));
        // GLFW kennt die US-Belegung: die Semikolon-Taste ist auf deutschen Tastaturen das Ö
        KeyMapping key = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.rtpfinder.menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_SEMICOLON, category));

        ClientReceiveMessageEvents.GAME.register((message, overlay) -> Finder.onChat(message));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (key.consumeClick()) {
                if (mc.player != null && mc.screen == null) mc.setScreen(new MenuScreen());
            }
            Finder.tick(mc);
        });
    }
}
