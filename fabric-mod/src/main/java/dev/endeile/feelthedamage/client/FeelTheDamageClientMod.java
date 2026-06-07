package dev.endeile.feelthedamage.client;

import dev.endeile.feelthedamage.FeelTheDamageMod;
import dev.endeile.feelthedamage.client.handler.ClientDamageEventHandler;
import dev.endeile.feelthedamage.client.handler.ClientLowHpHandler;
import dev.endeile.feelthedamage.client.ui.FeelTheDamageConfigScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class FeelTheDamageClientMod implements ClientModInitializer {
	public static final KeyMapping.Category KEY_CATEGORY = KeyMapping.Category.register(
			Identifier.fromNamespaceAndPath(FeelTheDamageMod.MOD_ID, "main")
	);
	public static KeyMapping openSettingsKey;

	@Override
	public void onInitializeClient() {
		FeelTheDamageMod.initializeClient();
		ClientDamageEventHandler.register(FeelTheDamageMod.getDamageNotifier());
		ClientLowHpHandler.register(FeelTheDamageMod.getDamageNotifier());

		openSettingsKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.feel-the-damage.open_settings",
				GLFW.GLFW_KEY_F7,
				KEY_CATEGORY
		));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (openSettingsKey.consumeClick()) {
				if (client.screen == null) {
					client.setScreen(new FeelTheDamageConfigScreen(null));
				}
			}
		});
	}
}
