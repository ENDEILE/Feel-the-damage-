package dev.endeile.feelthedamage.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.annotations.SerializedName;
import dev.endeile.feelthedamage.FeelTheDamageMod;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

public record ModConfig(
		boolean enabled,
		String phoneHost,
		int phonePort,
		float minDamageThreshold,
		int cooldownMs,
		Map<String, Boolean> damageTypes,
		boolean debugLogging,
		boolean showDamageInChat,
		boolean damageVibrationEnabled,
		boolean scaleVibrationByDamage,
		int damageVibrationStrength,
		int damageVibrationDurationMs,
		boolean lowHpVibrationEnabled,
		float lowHpThresholdHearts,
		String lowHpStyle,
		float lowHpPeriodicRate,
		int lowHpVibrationStrength,
		@SerializedName("scaleDurationByDamage") Boolean legacyScaleDurationByDamage,
		@SerializedName("baseDurationMs") Integer legacyBaseDurationMs,
		@SerializedName("msPerDamagePoint") Float legacyMsPerDamagePoint
) {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Pattern IPV4_PATTERN = Pattern.compile("^(\\d{1,3}\\.){3}\\d{1,3}$");
	private static final Pattern HOSTNAME_PATTERN = Pattern.compile("^[a-zA-Z0-9.-]+$");
	private static final Path CONFIG_PATH = FabricLoader.getInstance()
			.getConfigDir()
			.resolve("feel-the-damage.json");

	public static ModConfig defaults() {
		return new ModConfig(
				true,
				"",
				8787,
				0.5f,
				300,
				defaultDamageTypes(),
				false,
				true,
				true,
				true,
				70,
				350,
				false,
				3.5f,
				LowHpStyle.PERIODIC.id(),
				3.0f,
				60,
				null,
				null,
				null
		);
	}

	private static Map<String, Boolean> defaultDamageTypes() {
		Map<String, Boolean> types = new LinkedHashMap<>();
		types.put("mob", true);
		types.put("player", true);
		types.put("fall", true);
		types.put("fire", true);
		types.put("projectile", true);
		types.put("magic", true);
		types.put("other", true);
		return types;
	}

	public static ModConfig load() {
		if (!Files.exists(CONFIG_PATH)) {
			ModConfig defaults = defaults();
			defaults.save();
			return defaults;
		}

		try {
			String content = Files.readString(CONFIG_PATH);
			ModConfig loaded = GSON.fromJson(content, ModConfig.class);
			if (loaded == null) {
				return defaults();
			}

			ModConfig result = loaded.withDefaultsFilled();
			boolean migrated = false;

			if (!content.contains("\"showDamageInChat\"")) {
				result = result.withShowDamageInChat(true);
				migrated = true;
			}
			if (!content.contains("\"damageVibrationEnabled\"")) {
				result = result.withDamageVibrationEnabled(true);
				migrated = true;
			}
			if (!content.contains("\"scaleVibrationByDamage\"")
					&& !content.contains("\"scaleDurationByDamage\"")) {
				result = result.withScaleVibrationByDamage(true);
				migrated = true;
			}

			if (migrated) {
				result.save();
			}
			return result;
		} catch (IOException exception) {
			FeelTheDamageMod.LOGGER.error("Failed to read config", exception);
			return defaults();
		}
	}

	public void save() {
		try {
			Files.createDirectories(CONFIG_PATH.getParent());
			try (Writer writer = Files.newBufferedWriter(CONFIG_PATH)) {
				GSON.toJson(this.withoutLegacyFields(), writer);
			}
		} catch (IOException exception) {
			FeelTheDamageMod.LOGGER.error("Failed to write config", exception);
		}
	}

	private ModConfig withoutLegacyFields() {
		return new ModConfig(
				enabled,
				phoneHost,
				phonePort,
				minDamageThreshold,
				cooldownMs,
				damageTypes,
				debugLogging,
				showDamageInChat,
				damageVibrationEnabled,
				scaleVibrationByDamage,
				damageVibrationStrength,
				damageVibrationDurationMs,
				lowHpVibrationEnabled,
				lowHpThresholdHearts,
				lowHpStyle,
				lowHpPeriodicRate,
				lowHpVibrationStrength,
				null,
				null,
				null
		);
	}

	public ModConfig withDefaultsFilled() {
		ModConfig defaults = defaults();
		Map<String, Boolean> mergedTypes = new LinkedHashMap<>(defaults.damageTypes());
		if (damageTypes != null) {
			mergedTypes.putAll(damageTypes);
		}

		boolean scale = scaleVibrationByDamage || Boolean.TRUE.equals(legacyScaleDurationByDamage);
		int duration = damageVibrationDurationMs > 0
				? damageVibrationDurationMs
				: (legacyBaseDurationMs != null && legacyBaseDurationMs > 0
						? legacyBaseDurationMs
						: defaults.damageVibrationDurationMs());

		return new ModConfig(
				enabled,
				phoneHost != null ? phoneHost : defaults.phoneHost(),
				phonePort > 0 ? phonePort : defaults.phonePort(),
				minDamageThreshold >= 0 ? minDamageThreshold : defaults.minDamageThreshold(),
				cooldownMs >= 0 ? cooldownMs : defaults.cooldownMs(),
				mergedTypes,
				debugLogging,
				showDamageInChat,
				damageVibrationEnabled,
				scale,
				clampStrength(damageVibrationStrength > 0 ? damageVibrationStrength : defaults.damageVibrationStrength()),
				clampDuration(duration),
				lowHpVibrationEnabled,
				clampLowHpThreshold(lowHpThresholdHearts > 0 ? lowHpThresholdHearts : defaults.lowHpThresholdHearts()),
				lowHpStyle != null ? lowHpStyle : defaults.lowHpStyle(),
				clampPeriodicRate(lowHpPeriodicRate > 0 ? lowHpPeriodicRate : defaults.lowHpPeriodicRate()),
				clampStrength(lowHpVibrationStrength > 0 ? lowHpVibrationStrength : defaults.lowHpVibrationStrength()),
				null,
				null,
				null
		);
	}

	public ModConfig withPhoneHost(String host) {
		return rebuild(host, phonePort, enabled, minDamageThreshold, cooldownMs, debugLogging, showDamageInChat,
				damageVibrationEnabled, scaleVibrationByDamage, damageVibrationStrength, damageVibrationDurationMs,
				lowHpVibrationEnabled, lowHpThresholdHearts, lowHpStyle, lowHpPeriodicRate, lowHpVibrationStrength);
	}

	public ModConfig withPhonePort(int port) {
		return rebuild(phoneHost, port, enabled, minDamageThreshold, cooldownMs, debugLogging, showDamageInChat,
				damageVibrationEnabled, scaleVibrationByDamage, damageVibrationStrength, damageVibrationDurationMs,
				lowHpVibrationEnabled, lowHpThresholdHearts, lowHpStyle, lowHpPeriodicRate, lowHpVibrationStrength);
	}

	public ModConfig withEnabled(boolean value) {
		return rebuild(phoneHost, phonePort, value, minDamageThreshold, cooldownMs, debugLogging, showDamageInChat,
				damageVibrationEnabled, scaleVibrationByDamage, damageVibrationStrength, damageVibrationDurationMs,
				lowHpVibrationEnabled, lowHpThresholdHearts, lowHpStyle, lowHpPeriodicRate, lowHpVibrationStrength);
	}

	public ModConfig withMinDamageThreshold(float value) {
		return rebuild(phoneHost, phonePort, enabled, value, cooldownMs, debugLogging, showDamageInChat,
				damageVibrationEnabled, scaleVibrationByDamage, damageVibrationStrength, damageVibrationDurationMs,
				lowHpVibrationEnabled, lowHpThresholdHearts, lowHpStyle, lowHpPeriodicRate, lowHpVibrationStrength);
	}

	public ModConfig withCooldownMs(int value) {
		return rebuild(phoneHost, phonePort, enabled, minDamageThreshold, value, debugLogging, showDamageInChat,
				damageVibrationEnabled, scaleVibrationByDamage, damageVibrationStrength, damageVibrationDurationMs,
				lowHpVibrationEnabled, lowHpThresholdHearts, lowHpStyle, lowHpPeriodicRate, lowHpVibrationStrength);
	}

	public ModConfig withDebugLogging(boolean value) {
		return rebuild(phoneHost, phonePort, enabled, minDamageThreshold, cooldownMs, value, showDamageInChat,
				damageVibrationEnabled, scaleVibrationByDamage, damageVibrationStrength, damageVibrationDurationMs,
				lowHpVibrationEnabled, lowHpThresholdHearts, lowHpStyle, lowHpPeriodicRate, lowHpVibrationStrength);
	}

	public ModConfig withShowDamageInChat(boolean value) {
		return rebuild(phoneHost, phonePort, enabled, minDamageThreshold, cooldownMs, debugLogging, value,
				damageVibrationEnabled, scaleVibrationByDamage, damageVibrationStrength, damageVibrationDurationMs,
				lowHpVibrationEnabled, lowHpThresholdHearts, lowHpStyle, lowHpPeriodicRate, lowHpVibrationStrength);
	}

	public ModConfig withDamageVibrationEnabled(boolean value) {
		return rebuild(phoneHost, phonePort, enabled, minDamageThreshold, cooldownMs, debugLogging, showDamageInChat,
				value, scaleVibrationByDamage, damageVibrationStrength, damageVibrationDurationMs, lowHpVibrationEnabled,
				lowHpThresholdHearts, lowHpStyle, lowHpPeriodicRate, lowHpVibrationStrength);
	}

	public ModConfig withScaleVibrationByDamage(boolean value) {
		return rebuild(phoneHost, phonePort, enabled, minDamageThreshold, cooldownMs, debugLogging, showDamageInChat,
				damageVibrationEnabled, value, damageVibrationStrength, damageVibrationDurationMs, lowHpVibrationEnabled,
				lowHpThresholdHearts, lowHpStyle, lowHpPeriodicRate, lowHpVibrationStrength);
	}

	public ModConfig withDamageVibrationStrength(int value) {
		return rebuild(phoneHost, phonePort, enabled, minDamageThreshold, cooldownMs, debugLogging, showDamageInChat,
				damageVibrationEnabled, scaleVibrationByDamage, clampStrength(value), damageVibrationDurationMs,
				lowHpVibrationEnabled, lowHpThresholdHearts, lowHpStyle, lowHpPeriodicRate, lowHpVibrationStrength);
	}

	public ModConfig withDamageVibrationDurationMs(int value) {
		return rebuild(phoneHost, phonePort, enabled, minDamageThreshold, cooldownMs, debugLogging, showDamageInChat,
				damageVibrationEnabled, scaleVibrationByDamage, damageVibrationStrength, clampDuration(value),
				lowHpVibrationEnabled, lowHpThresholdHearts, lowHpStyle, lowHpPeriodicRate, lowHpVibrationStrength);
	}

	public ModConfig withLowHpVibrationEnabled(boolean value) {
		return rebuild(phoneHost, phonePort, enabled, minDamageThreshold, cooldownMs, debugLogging, showDamageInChat,
				damageVibrationEnabled, scaleVibrationByDamage, damageVibrationStrength, damageVibrationDurationMs, value,
				lowHpThresholdHearts, lowHpStyle, lowHpPeriodicRate, lowHpVibrationStrength);
	}

	public ModConfig withLowHpThresholdHearts(float value) {
		return rebuild(phoneHost, phonePort, enabled, minDamageThreshold, cooldownMs, debugLogging, showDamageInChat,
				damageVibrationEnabled, scaleVibrationByDamage, damageVibrationStrength, damageVibrationDurationMs,
				lowHpVibrationEnabled, clampLowHpThreshold(value), lowHpStyle, lowHpPeriodicRate, lowHpVibrationStrength);
	}

	public ModConfig withLowHpStyle(String value) {
		return rebuild(phoneHost, phonePort, enabled, minDamageThreshold, cooldownMs, debugLogging, showDamageInChat,
				damageVibrationEnabled, scaleVibrationByDamage, damageVibrationStrength, damageVibrationDurationMs,
				lowHpVibrationEnabled, lowHpThresholdHearts, LowHpStyle.fromId(value).id(), lowHpPeriodicRate,
				lowHpVibrationStrength);
	}

	public ModConfig withLowHpPeriodicRate(float value) {
		return rebuild(phoneHost, phonePort, enabled, minDamageThreshold, cooldownMs, debugLogging, showDamageInChat,
				damageVibrationEnabled, scaleVibrationByDamage, damageVibrationStrength, damageVibrationDurationMs,
				lowHpVibrationEnabled, lowHpThresholdHearts, lowHpStyle, clampPeriodicRate(value), lowHpVibrationStrength);
	}

	public ModConfig withLowHpVibrationStrength(int value) {
		return rebuild(phoneHost, phonePort, enabled, minDamageThreshold, cooldownMs, debugLogging, showDamageInChat,
				damageVibrationEnabled, scaleVibrationByDamage, damageVibrationStrength, damageVibrationDurationMs,
				lowHpVibrationEnabled, lowHpThresholdHearts, lowHpStyle, lowHpPeriodicRate, clampStrength(value));
	}

	private ModConfig rebuild(
			String phoneHost,
			int phonePort,
			boolean enabled,
			float minDamageThreshold,
			int cooldownMs,
			boolean debugLogging,
			boolean showDamageInChat,
			boolean damageVibrationEnabled,
			boolean scaleVibrationByDamage,
			int damageVibrationStrength,
			int damageVibrationDurationMs,
			boolean lowHpVibrationEnabled,
			float lowHpThresholdHearts,
			String lowHpStyle,
			float lowHpPeriodicRate,
			int lowHpVibrationStrength
	) {
		return new ModConfig(
				enabled,
				phoneHost,
				phonePort,
				minDamageThreshold,
				cooldownMs,
				damageTypes,
				debugLogging,
				showDamageInChat,
				damageVibrationEnabled,
				scaleVibrationByDamage,
				damageVibrationStrength,
				damageVibrationDurationMs,
				lowHpVibrationEnabled,
				lowHpThresholdHearts,
				lowHpStyle,
				lowHpPeriodicRate,
				lowHpVibrationStrength,
				null,
				null,
				null
		);
	}

	public static boolean isValidPhoneHost(String host) {
		if (host == null || host.isBlank()) {
			return false;
		}

		if (IPV4_PATTERN.matcher(host).matches()) {
			for (String part : host.split("\\.")) {
				int value = Integer.parseInt(part);
				if (value < 0 || value > 255) {
					return false;
				}
			}
			return true;
		}

		return HOSTNAME_PATTERN.matcher(host).matches();
	}

	public boolean hasPhoneConfigured() {
		return isValidPhoneHost(phoneHost);
	}

	public boolean isDamageTypeEnabled(String type) {
		return damageTypes.getOrDefault(type, true);
	}

	public LowHpStyle lowHpStyleEnum() {
		return LowHpStyle.fromId(lowHpStyle);
	}

	public DamageVibrationResult computeDamageVibration(float damageTaken) {
		int baseAmplitude = strengthToAmplitude(damageVibrationStrength);
		if (!scaleVibrationByDamage) {
			return new DamageVibrationResult(damageVibrationDurationMs, baseAmplitude);
		}

		float damageHearts = damageTaken / 2.0f;
		float strengthFactor = Math.min(1.0f, damageHearts / 2.5f);
		float durationFactor = Math.min(1.0f, strengthFactor + damageHearts * 0.15f);

		int minDuration = 50;
		int maxDuration = damageVibrationDurationMs;
		int minAmplitude = 80;
		int maxAmplitude = Math.min(255, baseAmplitude + 50);

		int duration = Math.round(lerp(minDuration, maxDuration, durationFactor));
		int amplitude = Math.round(lerp(minAmplitude, maxAmplitude, strengthFactor));
		return new DamageVibrationResult(clampDuration(duration), Math.min(255, Math.max(70, amplitude)));
	}

	public DamageVibrationResult computeDeathVibration() {
		return new DamageVibrationResult(2000, 255);
	}

	public DamageVibrationResult computeLowHpVibration(float healthPoints, float thresholdPoints) {
		int baseAmplitude = strengthToAmplitude(lowHpVibrationStrength);
		float urgency = lowHpUrgency(healthPoints, thresholdPoints);

		return switch (lowHpStyleEnum()) {
			case CONSTANT -> new DamageVibrationResult(1800, baseAmplitude);
			case PERIODIC -> new DamageVibrationResult(90, baseAmplitude);
			case DYNAMIC -> {
				int amplitude = Math.round(lerp(baseAmplitude * 0.6f, baseAmplitude, urgency));
				int duration = Math.round(lerp(70, 160, urgency));
				yield new DamageVibrationResult(duration, Math.max(40, amplitude));
			}
		};
	}

	public long computeLowHpIntervalMs(float healthPoints, float thresholdPoints) {
		return switch (lowHpStyleEnum()) {
			case CONSTANT -> 1500L;
			case PERIODIC -> Math.max(100L, Math.round(1000.0 / lowHpPeriodicRate));
			case DYNAMIC -> {
				float urgency = lowHpUrgency(healthPoints, thresholdPoints);
				float rate = lowHpPeriodicRate * (1.0f + urgency * 3.0f);
				yield Math.max(80L, Math.round(1000.0 / rate));
			}
		};
	}

	public float lowHpThresholdPoints() {
		return lowHpThresholdHearts * 2.0f;
	}

	public static float lowHpUrgency(float healthPoints, float thresholdPoints) {
		if (thresholdPoints <= 0) {
			return 1.0f;
		}
		if (healthPoints >= thresholdPoints) {
			return 0.0f;
		}
		return 1.0f - (healthPoints / thresholdPoints);
	}

	public static int strengthToAmplitude(int strength) {
		return 40 + (clampStrength(strength) * 215 / 100);
	}

	public static int clampStrength(int value) {
		return Math.max(1, Math.min(100, value));
	}

	public static int clampDuration(int value) {
		return Math.max(50, Math.min(2000, value));
	}

	public static float clampLowHpThreshold(float hearts) {
		return Math.max(0.5f, Math.min(9.5f, Math.round(hearts * 2.0f) / 2.0f));
	}

	public static float clampPeriodicRate(float rate) {
		return Math.max(1.0f, Math.min(10.0f, rate));
	}

	private static float lerp(float start, float end, float factor) {
		return start + (end - start) * factor;
	}

	@Deprecated
	public int computeDurationMs(float damageTaken) {
		return computeDamageVibration(damageTaken).durationMs();
	}
}
