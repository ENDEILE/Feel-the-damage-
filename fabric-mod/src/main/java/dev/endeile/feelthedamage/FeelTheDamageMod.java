package dev.endeile.feelthedamage;

import dev.endeile.feelthedamage.config.ModConfig;
import dev.endeile.feelthedamage.network.DamageNotifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class FeelTheDamageMod {
	public static final String MOD_ID = "feel-the-damage";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static ModConfig config = ModConfig.defaults();
	private static DamageNotifier damageNotifier;

	private FeelTheDamageMod() {
	}

	public static void initializeClient() {
		config = ModConfig.load();
		damageNotifier = new DamageNotifier();
		LOGGER.info(
				"Feel The Damage client initialized (phone: {}:{}, enabled={})",
				config.phoneHost().isBlank() ? "not set" : config.phoneHost(),
				config.phonePort(),
				config.enabled()
		);
	}

	public static void updateConfig(ModConfig newConfig) {
		config = newConfig;
		config.save();
		LOGGER.info(
				"Config updated (phone: {}:{}, enabled={})",
				config.phoneHost().isBlank() ? "not set" : config.phoneHost(),
				config.phonePort(),
				config.enabled()
		);
	}

	public static ModConfig getConfig() {
		return config;
	}

	public static DamageNotifier getDamageNotifier() {
		return damageNotifier;
	}
}
