package dev.endeile.feelthedamage.network;

import com.google.gson.Gson;
import dev.endeile.feelthedamage.FeelTheDamageMod;
import dev.endeile.feelthedamage.config.ModConfig;
import dev.endeile.feelthedamage.handler.DamageChatMessages;
import net.minecraft.server.level.ServerPlayer;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;

public class DamageNotifier {
	private static final Gson GSON = new Gson();
	private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(2);

	private final ModConfig config;
	private final HttpClient httpClient;
	private final AtomicLong consecutiveFailures = new AtomicLong();

	public DamageNotifier(ModConfig config) {
		this.config = config;
		this.httpClient = HttpClient.newBuilder()
				.connectTimeout(REQUEST_TIMEOUT)
				.build();
	}

	public void send(ServerPlayer player, DamagePayload payload) {
		if (!config.enabled()) {
			DamageChatMessages.notifyDisabled(player);
			return;
		}

		String json = GSON.toJson(payload);
		URI uri = URI.create("http://" + config.phoneHost() + ":" + config.phonePort() + "/damage");

		HttpRequest request = HttpRequest.newBuilder(uri)
				.timeout(REQUEST_TIMEOUT)
				.header("Content-Type", "application/json")
				.POST(HttpRequest.BodyPublishers.ofString(json))
				.build();

		httpClient.sendAsync(request, HttpResponse.BodyHandlers.discarding())
				.whenComplete((response, throwable) -> {
					if (throwable != null) {
						long failures = consecutiveFailures.incrementAndGet();
						if (config.debugLogging() || failures == 1 || failures % 20 == 0) {
							FeelTheDamageMod.LOGGER.warn(
									"Failed to notify phone ({} failures): {}",
									failures,
									throwable.getMessage()
							);
							DamageChatMessages.notifyPhoneUnreachable(player, throwable.getMessage());
						}
						return;
					}

					consecutiveFailures.set(0);
					int statusCode = response.statusCode();
					if (config.debugLogging()) {
						FeelTheDamageMod.LOGGER.info(
								"Damage sent to phone (status {}): {} dmg, {}ms",
								statusCode,
								payload.damage(),
								payload.durationMs()
						);
						DamageChatMessages.notifySent(player, statusCode);
					} else if (statusCode >= 400) {
						FeelTheDamageMod.LOGGER.warn("Phone returned HTTP {}", statusCode);
						DamageChatMessages.notifyPhoneUnreachable(player, "HTTP " + statusCode);
					}
				});
	}
}
