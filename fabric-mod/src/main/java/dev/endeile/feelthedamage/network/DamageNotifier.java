package dev.endeile.feelthedamage.network;

import com.google.gson.Gson;
import dev.endeile.feelthedamage.FeelTheDamageMod;
import dev.endeile.feelthedamage.config.ModConfig;
import dev.endeile.feelthedamage.handler.DamageChatMessages;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicLong;

public class DamageNotifier {
	private static final Gson GSON = new Gson();
	private static final Duration REQUEST_TIMEOUT = Duration.ofMillis(800);
	private static final Duration CONNECT_TIMEOUT = Duration.ofMillis(400);

	private final HttpClient httpClient;
	private final AtomicLong consecutiveFailures = new AtomicLong();

	public DamageNotifier() {
		this.httpClient = HttpClient.newBuilder()
				.connectTimeout(CONNECT_TIMEOUT)
				.version(HttpClient.Version.HTTP_1_1)
				.build();
	}

	public record ConnectionCheckResult(boolean success, int statusCode, String error) {
	}

	private static boolean isFeelTheDamageHealth(String body) {
		if (body == null || body.isBlank()) {
			return false;
		}

		if ("{}".equals(body.trim())) {
			return true;
		}

		String normalized = body.toLowerCase();
		if (normalized.contains("\"status\":\"ok\"") || normalized.contains("\"status\": \"ok\"")) {
			if (normalized.contains("feel-the-damage") || !normalized.contains("\"app\"")) {
				return true;
			}
		}

		return false;
	}

	public CompletableFuture<ConnectionCheckResult> checkConnection(String host, int port) {
		URI uri = URI.create("http://" + host + ":" + port + "/health");
		HttpRequest request = HttpRequest.newBuilder(uri)
				.timeout(REQUEST_TIMEOUT)
				.GET()
				.build();

		return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
				.thenApply(response -> {
					int statusCode = response.statusCode();
					if (statusCode < 200 || statusCode >= 300) {
						return new ConnectionCheckResult(false, statusCode, "HTTP " + statusCode);
					}
					if (!isFeelTheDamageHealth(response.body())) {
						return new ConnectionCheckResult(false, statusCode, "Not a Feel The Damage phone app");
					}
					return new ConnectionCheckResult(true, statusCode, null);
				})
				.exceptionally(throwable -> new ConnectionCheckResult(false, 0, throwable.getMessage()));
	}

	public void warmUpConnection() {
		ModConfig config = FeelTheDamageMod.getConfig();
		if (!config.enabled() || !config.hasPhoneConfigured()) {
			return;
		}

		URI uri = URI.create("http://" + config.phoneHost() + ":" + config.phonePort() + "/health");
		HttpRequest request = HttpRequest.newBuilder(uri)
				.timeout(REQUEST_TIMEOUT)
				.GET()
				.build();

		httpClient.sendAsync(request, HttpResponse.BodyHandlers.discarding())
				.whenComplete((response, throwable) -> {
					if (throwable == null && config.debugLogging()) {
						FeelTheDamageMod.LOGGER.info("Phone connection warmed up (HTTP {})", response.statusCode());
					}
				});
	}

	public void sendTest(DamagePayload payload) {
		ModConfig config = FeelTheDamageMod.getConfig();
		if (!config.hasPhoneConfigured()) {
			return;
		}

		try {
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
							FeelTheDamageMod.LOGGER.warn("Test vibration failed: {}", throwable.getMessage());
							DamageChatMessages.notifyTestFailed(throwable.getMessage());
							return;
						}
						int statusCode = response.statusCode();
						if (statusCode >= 400) {
							DamageChatMessages.notifyTestFailed("HTTP " + statusCode);
							return;
						}
						DamageChatMessages.notifyTestSent();
					});
		} catch (Exception exception) {
			FeelTheDamageMod.LOGGER.error("Failed to dispatch test vibration", exception);
		}
	}

	public void send(DamagePayload payload) {
		ModConfig config = FeelTheDamageMod.getConfig();
		if (!config.enabled()) {
			DamageChatMessages.notifyDisabled();
			return;
		}
		if (!config.hasPhoneConfigured()) {
			return;
		}

		try {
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
								DamageChatMessages.notifyPhoneUnreachable(throwable.getMessage());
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
							DamageChatMessages.notifySent(statusCode);
						} else if (statusCode >= 400) {
							FeelTheDamageMod.LOGGER.warn("Phone returned HTTP {}", statusCode);
							DamageChatMessages.notifyPhoneUnreachable("HTTP " + statusCode);
						}
					});
		} catch (Exception exception) {
			FeelTheDamageMod.LOGGER.error("Failed to dispatch damage notification", exception);
			DamageChatMessages.notifyPhoneUnreachable(exception.getMessage());
		}
	}
}
