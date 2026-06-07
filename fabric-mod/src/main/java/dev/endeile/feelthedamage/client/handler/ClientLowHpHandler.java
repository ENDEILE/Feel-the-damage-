package dev.endeile.feelthedamage.client.handler;

import dev.endeile.feelthedamage.FeelTheDamageMod;
import dev.endeile.feelthedamage.config.DamageVibrationResult;
import dev.endeile.feelthedamage.config.ModConfig;
import dev.endeile.feelthedamage.network.DamageNotifier;
import dev.endeile.feelthedamage.network.DamagePayload;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.player.LocalPlayer;

public final class ClientLowHpHandler {
	private static long lastPulseMs = 0L;

	private ClientLowHpHandler() {
	}

	public static void register(DamageNotifier notifier) {
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> lastPulseMs = 0L);

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			LocalPlayer player = client.player;
			if (player == null || client.isPaused()) {
				return;
			}

			ModConfig config = FeelTheDamageMod.getConfig();
			if (!config.enabled() || !config.lowHpVibrationEnabled() || !config.hasPhoneConfigured()) {
				lastPulseMs = 0L;
				return;
			}

			float health = player.getHealth();
			if (health <= 0) {
				lastPulseMs = 0L;
				return;
			}

			float threshold = config.lowHpThresholdPoints();
			if (health > threshold) {
				lastPulseMs = 0L;
				return;
			}

			long now = System.currentTimeMillis();
			long intervalMs = config.computeLowHpIntervalMs(health, threshold);
			if (lastPulseMs != 0L && now - lastPulseMs < intervalMs) {
				return;
			}
			lastPulseMs = now;

			DamageVibrationResult vibration = config.computeLowHpVibration(health, threshold);
			DamagePayload payload = new DamagePayload(
					player.getGameProfile().name(),
					0,
					0,
					false,
					"low_hp",
					"minecraft:low_hp",
					vibration.durationMs(),
					vibration.amplitude(),
					DamagePayload.KIND_LOW_HP,
					now
			);
			notifier.send(payload);
		});
	}
}
