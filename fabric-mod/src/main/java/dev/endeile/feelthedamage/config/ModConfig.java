package dev.endeile.feelthedamage.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.endeile.feelthedamage.FeelTheDamageMod;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

public record ModConfig(
		boolean enabled,
		String phoneHost,
		int phonePort,
		float minDamageThreshold,
		int cooldownMs,
		boolean scaleDurationByDamage,
		int baseDurationMs,
		float msPerDamagePoint,
		Map<String, Boolean> damageTypes,
		boolean debugLogging
) {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path CONFIG_PATH = FabricLoader.getInstance()
			.getConfigDir()
			.resolve("feel-the-damage.json");

	public static ModConfig defaults() {
		Map<String, Boolean> types = new LinkedHashMap<>();
		types.put("mob", true);
		types.put("player", true);
		types.put("fall", true);
		types.put("fire", true);
		types.put("projectile", true);
		types.put("magic", true);
		types.put("other", true);

		return new ModConfig(
				true,
				"192.168.1.42",
				8787,
				0.5f,
				300,
				true,
				80,
				15.0f,
				types,
				false
		);
	}

	public static ModConfig load() {
		if (!Files.exists(CONFIG_PATH)) {
			ModConfig defaults = defaults();
			defaults.save();
			return defaults;
		}

		try (Reader reader = Files.newBufferedReader(CONFIG_PATH)) {
			ModConfig loaded = GSON.fromJson(reader, ModConfig.class);
			if (loaded == null) {
				FeelTheDamageMod.LOGGER.warn("Config file is empty, using defaults");
				return defaults();
			}
			return loaded.withDefaultsFilled();
		} catch (IOException exception) {
			FeelTheDamageMod.LOGGER.error("Failed to read config, using defaults", exception);
			return defaults();
		}
	}

	public void save() {
		try {
			Files.createDirectories(CONFIG_PATH.getParent());
			try (Writer writer = Files.newBufferedWriter(CONFIG_PATH)) {
				GSON.toJson(this, writer);
			}
		} catch (IOException exception) {
			FeelTheDamageMod.LOGGER.error("Failed to write config", exception);
		}
	}

	public ModConfig withDefaultsFilled() {
		ModConfig defaults = defaults();
		Map<String, Boolean> mergedTypes = new LinkedHashMap<>(defaults.damageTypes());
		if (damageTypes != null) {
			mergedTypes.putAll(damageTypes);
		}

		return new ModConfig(
				enabled,
				phoneHost != null ? phoneHost : defaults.phoneHost(),
				phonePort > 0 ? phonePort : defaults.phonePort(),
				minDamageThreshold >= 0 ? minDamageThreshold : defaults.minDamageThreshold(),
				cooldownMs >= 0 ? cooldownMs : defaults.cooldownMs(),
				scaleDurationByDamage,
				baseDurationMs > 0 ? baseDurationMs : defaults.baseDurationMs(),
				msPerDamagePoint >= 0 ? msPerDamagePoint : defaults.msPerDamagePoint(),
				mergedTypes,
				debugLogging
		);
	}

	public boolean isDamageTypeEnabled(String type) {
		return damageTypes.getOrDefault(type, true);
	}

	public int computeDurationMs(float damageTaken) {
		if (!scaleDurationByDamage) {
			return baseDurationMs;
		}
		return Math.min(2000, Math.round(baseDurationMs + damageTaken * msPerDamagePoint));
	}
}
