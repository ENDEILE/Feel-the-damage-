package dev.endeile.feelthedamage.client.handler;

import dev.endeile.feelthedamage.FeelTheDamageMod;
import dev.endeile.feelthedamage.config.DamageVibrationResult;
import dev.endeile.feelthedamage.config.ModConfig;
import dev.endeile.feelthedamage.handler.DamageChatMessages;
import dev.endeile.feelthedamage.handler.DamageSourceClassifier;
import dev.endeile.feelthedamage.network.DamageNotifier;
import dev.endeile.feelthedamage.network.DamagePayload;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.damagesource.DamageSource;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ClientDamageEventHandler {
	private static final float BIG_HIT_DAMAGE = 6.0f;
	private static final Map<UUID, Long> LAST_NOTIFY_MS = new ConcurrentHashMap<>();
	private static final Map<UUID, Float> LAST_DAMAGE_AMOUNT = new ConcurrentHashMap<>();

	private static float previousHealth = Float.NaN;
	private static float previousAbsorption = Float.NaN;
	private static boolean deathHandledForCurrentLife = false;

	private ClientDamageEventHandler() {
	}

	public static void register(DamageNotifier notifier) {
		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
			resetTracking();
			notifier.warmUpConnection();
		});

		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> resetTracking());

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			LocalPlayer player = client.player;
			if (player == null || client.isPaused()) {
				return;
			}

			ModConfig config = FeelTheDamageMod.getConfig();
			if (!config.hasPhoneConfigured()) {
				resetTracking();
				return;
			}

			float health = player.getHealth();
			float absorption = player.getAbsorptionAmount();

			if (Float.isNaN(previousHealth)) {
				previousHealth = health;
				previousAbsorption = absorption;
				deathHandledForCurrentLife = health <= 0.0f;
				return;
			}

			if (health > 0.0f) {
				deathHandledForCurrentLife = false;
			}

			float previousTotal = previousHealth + previousAbsorption;
			float currentTotal = health + absorption;

			if (previousHealth > 0.0f && health <= 0.0f && !deathHandledForCurrentLife) {
				handleDeath(player, previousTotal, notifier);
				deathHandledForCurrentLife = true;
			} else if (currentTotal < previousTotal) {
				float damageTaken = previousTotal - currentTotal;
				if (damageTaken > 0) {
					handleDamage(player, damageTaken, notifier);
				}
			}

			previousHealth = health;
			previousAbsorption = absorption;
		});
	}

	private static void handleDamage(LocalPlayer player, float damageTaken, DamageNotifier notifier) {
		ModConfig config = FeelTheDamageMod.getConfig();
		if (!config.enabled()) {
			return;
		}
		if (!config.damageVibrationEnabled()) {
			return;
		}
		if (damageTaken < config.minDamageThreshold()) {
			return;
		}

		DamageSource source = player.getLastDamageSource();
		DamageSourceClassifier.Classification classification = source != null
				? DamageSourceClassifier.classify(source)
				: new DamageSourceClassifier.Classification("other", "minecraft:unknown");

		if (!config.isDamageTypeEnabled(classification.sourceType())) {
			return;
		}

		long now = System.currentTimeMillis();
		UUID playerId = player.getUUID();
		Long lastNotify = LAST_NOTIFY_MS.get(playerId);
		Float lastDamage = LAST_DAMAGE_AMOUNT.get(playerId);
		if (lastNotify != null && now - lastNotify < config.cooldownMs()) {
			boolean bigHit = damageTaken >= BIG_HIT_DAMAGE;
			boolean escalated = lastDamage != null && damageTaken >= lastDamage * 1.35f;
			if (!bigHit && !escalated) {
				return;
			}
		}
		LAST_NOTIFY_MS.put(playerId, now);
		LAST_DAMAGE_AMOUNT.put(playerId, damageTaken);

		DamageVibrationResult vibration = config.computeDamageVibration(damageTaken);
		DamagePayload payload = new DamagePayload(
				player.getGameProfile().name(),
				damageTaken,
				damageTaken,
				false,
				classification.sourceType(),
				classification.sourceId(),
				vibration.durationMs(),
				vibration.amplitude(),
				DamagePayload.KIND_DAMAGE,
				now
		);
		notifier.send(payload);
		DamageChatMessages.notifyDamage(payload);
	}

	private static void handleDeath(LocalPlayer player, float lastKnownTotalHealth, DamageNotifier notifier) {
		ModConfig config = FeelTheDamageMod.getConfig();
		DamageVibrationResult vibration = config.computeDeathVibration();
		long now = System.currentTimeMillis();

		DamagePayload payload = new DamagePayload(
				player.getGameProfile().name(),
				lastKnownTotalHealth,
				lastKnownTotalHealth,
				false,
				"death",
				"minecraft:death",
				vibration.durationMs(),
				vibration.amplitude(),
				DamagePayload.KIND_DEATH,
				now
		);
		notifier.send(payload);
		DamageChatMessages.notifyDeath(payload);
	}

	private static void resetTracking() {
		previousHealth = Float.NaN;
		previousAbsorption = Float.NaN;
		deathHandledForCurrentLife = false;
		LAST_NOTIFY_MS.clear();
		LAST_DAMAGE_AMOUNT.clear();
	}
}
