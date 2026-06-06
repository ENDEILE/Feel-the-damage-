package dev.endeile.feelthedamage;

import dev.endeile.feelthedamage.config.ModConfig;
import dev.endeile.feelthedamage.handler.DamageEventHandler;
import dev.endeile.feelthedamage.network.DamageNotifier;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FeelTheDamageMod implements ModInitializer {
	public static final String MOD_ID = "feel-the-damage";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static ModConfig config;
	private static DamageNotifier damageNotifier;

	@Override
	public void onInitialize() {
		config = ModConfig.load();
		damageNotifier = new DamageNotifier(config);
		DamageEventHandler.register(config, damageNotifier);
		LOGGER.info("Feel The Damage initialized (phone: {}:{})", config.phoneHost(), config.phonePort());
	}

	public static ModConfig getConfig() {
		return config;
	}

	public static DamageNotifier getDamageNotifier() {
		return damageNotifier;
	}
}
