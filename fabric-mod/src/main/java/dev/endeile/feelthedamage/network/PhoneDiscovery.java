package dev.endeile.feelthedamage.network;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import dev.endeile.feelthedamage.FeelTheDamageMod;
import dev.endeile.feelthedamage.config.ModConfig;

import java.io.InputStream;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;

public final class PhoneDiscovery {
	private static final Gson GSON = new Gson();
	private static final int CONNECT_TIMEOUT_MS = 800;
	private static final int READ_TIMEOUT_MS = 1200;
	private static final int MAX_CONCURRENT_PROBES = 48;
	private static final int UDP_DISCOVERY_PORT = 8788;
	private static final long UDP_LISTEN_MS = 2500L;
	private static final String APP_ID = "feel-the-damage";
	private static final String TYPE_DISCOVER = "discover";
	private static final String TYPE_ANNOUNCE = "announce";

	private PhoneDiscovery() {
	}

	public record DiscoveryResult(String host, int port, long latencyMs) {
	}

	public static CompletableFuture<List<DiscoveryResult>> search(int port) {
		return CompletableFuture.supplyAsync(() -> {
			Map<String, DiscoveryResult> results = new LinkedHashMap<>();

			discoverViaUdp(port).ifPresent(result -> results.put(result.host(), result));
			if (!results.isEmpty()) {
				FeelTheDamageMod.LOGGER.info("Phone found via UDP discovery: {}", results.values().iterator().next().host());
				return sortedResults(results);
			}

			List<String> candidates = LocalNetworkUtils.candidateHosts();
			if (candidates.isEmpty()) {
				FeelTheDamageMod.LOGGER.warn("No local IPv4 subnets found for phone discovery");
				return List.of();
			}

			FeelTheDamageMod.LOGGER.info("UDP discovery empty, scanning HTTP on port {} ({} host(s))", port, candidates.size());

			Semaphore semaphore = new Semaphore(MAX_CONCURRENT_PROBES);
			try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
				List<CompletableFuture<Optional<DiscoveryResult>>> probes = candidates.stream()
						.map(host -> CompletableFuture.supplyAsync(() -> {
							try {
								semaphore.acquire();
								return probeHttp(host, port);
							} catch (InterruptedException exception) {
								Thread.currentThread().interrupt();
								return Optional.<DiscoveryResult>empty();
							} finally {
								semaphore.release();
							}
						}, executor))
						.toList();

				for (CompletableFuture<Optional<DiscoveryResult>> probe : probes) {
					probe.join().ifPresent(result -> results.putIfAbsent(result.host(), result));
				}
			}

			if (results.isEmpty()) {
				FeelTheDamageMod.LOGGER.warn("Phone discovery finished with no matches on port {}", port);
			} else {
				FeelTheDamageMod.LOGGER.info("Phone discovery found {} device(s), best={}", results.size(), sortedResults(results).getFirst().host());
			}
			return sortedResults(results);
		});
	}

	private static Optional<DiscoveryResult> discoverViaUdp(int port) {
		long startedAt = System.nanoTime();

		try (DatagramSocket socket = new DatagramSocket()) {
			socket.setBroadcast(true);
			socket.setSoTimeout(250);

			String requestJson = GSON.toJson(Map.of(
					"type", TYPE_DISCOVER,
					"app", APP_ID,
					"port", port
			));
			byte[] requestBytes = requestJson.getBytes(StandardCharsets.UTF_8);

			broadcastDiscover(socket, requestBytes, "255.255.255.255");
			for (String broadcastAddress : LocalNetworkUtils.broadcastAddresses()) {
				broadcastDiscover(socket, requestBytes, broadcastAddress);
			}

			long deadline = System.currentTimeMillis() + UDP_LISTEN_MS;
			byte[] buffer = new byte[512];

			while (System.currentTimeMillis() < deadline) {
				try {
					DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
					socket.receive(packet);
					String body = new String(packet.getData(), 0, packet.getLength(), StandardCharsets.UTF_8);
					Optional<DiscoveryResult> parsed = parseAnnounce(body, packet.getAddress().getHostAddress(), port, startedAt);
					if (parsed.isPresent()) {
						return parsed;
					}
				} catch (SocketTimeoutException ignored) {
					broadcastDiscover(socket, requestBytes, "255.255.255.255");
				}
			}
		} catch (Exception exception) {
			FeelTheDamageMod.LOGGER.warn("UDP phone discovery failed", exception);
		}

		return Optional.empty();
	}

	private static void broadcastDiscover(DatagramSocket socket, byte[] requestBytes, String address) {
		try {
			DatagramPacket packet = new DatagramPacket(
					requestBytes,
					requestBytes.length,
					InetAddress.getByName(address),
					UDP_DISCOVERY_PORT
			);
			socket.send(packet);
		} catch (Exception exception) {
			FeelTheDamageMod.LOGGER.debug("Failed to send discovery broadcast to {}", address);
		}
	}

	private static Optional<DiscoveryResult> parseAnnounce(String body, String senderHost, int expectedPort, long startedAt) {
		try {
			AnnounceMessage message = GSON.fromJson(body, AnnounceMessage.class);
			if (message == null || !TYPE_ANNOUNCE.equalsIgnoreCase(message.type) || !APP_ID.equals(message.app)) {
				return Optional.empty();
			}

			int resolvedPort = message.port > 0 ? message.port : expectedPort;
			String host = message.host != null && ModConfig.isValidPhoneHost(message.host)
					? message.host
					: senderHost;

			if (!ModConfig.isValidPhoneHost(host)) {
				return Optional.empty();
			}

			long latencyMs = Math.max(1L, (System.nanoTime() - startedAt) / 1_000_000L);
			return Optional.of(new DiscoveryResult(host, resolvedPort, latencyMs));
		} catch (JsonSyntaxException exception) {
			return Optional.empty();
		}
	}

	private static List<DiscoveryResult> sortedResults(Map<String, DiscoveryResult> results) {
		List<DiscoveryResult> sorted = new ArrayList<>(results.values());
		sorted.sort(Comparator.comparingLong(DiscoveryResult::latencyMs));
		return List.copyOf(sorted);
	}

	private static Optional<DiscoveryResult> probeHttp(String host, int port) {
		long startedAt = System.nanoTime();
		HttpURLConnection connection = null;

		try {
			URI uri = URI.create("http://" + host + ":" + port + "/health");
			connection = (HttpURLConnection) uri.toURL().openConnection();
			connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
			connection.setReadTimeout(READ_TIMEOUT_MS);
			connection.setRequestMethod("GET");
			connection.setUseCaches(false);

			if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) {
				return Optional.empty();
			}

			String body;
			try (InputStream inputStream = connection.getInputStream()) {
				body = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
			}

			if (!isFeelTheDamageHealth(body)) {
				return Optional.empty();
			}

			long latencyMs = Math.max(1L, (System.nanoTime() - startedAt) / 1_000_000L);
			return Optional.of(new DiscoveryResult(host, port, latencyMs));
		} catch (JsonSyntaxException | IllegalArgumentException | java.io.IOException exception) {
			return Optional.empty();
		} finally {
			if (connection != null) {
				connection.disconnect();
			}
		}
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
			if (normalized.contains(APP_ID) || !normalized.contains("\"app\"")) {
				return true;
			}
		}

		HealthResponse health = GSON.fromJson(body, HealthResponse.class);
		if (health == null || health.status == null || !"ok".equalsIgnoreCase(health.status)) {
			return false;
		}

		return health.app == null || health.app.isBlank() || APP_ID.equals(health.app);
	}

	private static final class AnnounceMessage {
		private String type;
		private String app;
		private int port;
		private String host;
	}

	private static final class HealthResponse {
		private String status;
		private String app;
	}
}
