package dev.endeile.feelthedamage.handler;

import dev.endeile.feelthedamage.config.ModConfig;
import dev.endeile.feelthedamage.network.DamageNotifier;
import dev.endeile.feelthedamage.network.DamagePayload;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class DamageEventHandler {
	private static final Map<UUID, Long> LAST_NOTIFY_MS = new ConcurrentHashMap<>();

	private DamageEventHandler() {
	}

	public static void register(ModConfig config, DamageNotifier notifier) {
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamage, damageTaken, blocked) -> {
			if (!(entity instanceof ServerPlayer player)) {
				return;
			}
			if (blocked || damageTaken <= 0) {
				return;
			}
			if (!isLocalIntegratedPlayer(player)) {
				return;
			}
			if (damageTaken < config.minDamageThreshold()) {
				return;
			}

			DamageSourceClassifier.Classification classification = DamageSourceClassifier.classify(source);
			if (!config.isDamageTypeEnabled(classification.sourceType())) {
				return;
			}

			long now = System.currentTimeMillis();
			Long lastNotify = LAST_NOTIFY_MS.get(player.getUUID());
			if (lastNotify != null && now - lastNotify < config.cooldownMs()) {
				return;
			}
			LAST_NOTIFY_MS.put(player.getUUID(), now);

			DamagePayload payload = new DamagePayload(
					player.getGameProfile().name(),
					damageTaken,
					baseDamage,
					blocked,
					classification.sourceType(),
					classification.sourceId(),
					config.computeDurationMs(damageTaken),
					now
			);
			DamageChatMessages.notifyDamage(player, payload);
			notifier.send(player, payload);
		});
	}

	private static boolean isLocalIntegratedPlayer(ServerPlayer player) {
		MinecraftServer server = player.level().getServer();
		if (server == null || server.isDedicatedServer()) {
			return false;
		}
		if (server.isSingleplayer()) {
			return true;
		}

		PlayerList playerList = server.getPlayerList();
		if (server.getSingleplayerProfile() == null) {
			return false;
		}

		ServerPlayer host = playerList.getPlayer(server.getSingleplayerProfile().id());
		return host != null && host.getUUID().equals(player.getUUID());
	}
}
