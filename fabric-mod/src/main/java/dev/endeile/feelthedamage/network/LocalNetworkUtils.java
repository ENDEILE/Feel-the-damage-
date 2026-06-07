package dev.endeile.feelthedamage.network;

import dev.endeile.feelthedamage.FeelTheDamageMod;

import java.net.Inet4Address;
import java.net.InterfaceAddress;
import java.net.NetworkInterface;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class LocalNetworkUtils {
	private static final int MAX_HOSTS_PER_SUBNET = 512;
	private static final int DEFAULT_PREFIX_LENGTH = 24;

	private LocalNetworkUtils() {
	}

	public record SubnetScan(String localAddress, int hostCount) {
	}

	public static List<String> candidateHosts() {
		Set<String> networkKeys = new LinkedHashSet<>();
		Set<String> hosts = new LinkedHashSet<>();
		List<SubnetScan> scans = new ArrayList<>();

		try {
			Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
			while (interfaces.hasMoreElements()) {
				NetworkInterface networkInterface = interfaces.nextElement();
				if (!networkInterface.isUp() || networkInterface.isLoopback()) {
					continue;
				}

				String interfaceName = networkInterface.getDisplayName().toLowerCase();
				if (networkInterface.isVirtual() && !interfaceName.contains("wi-fi") && !interfaceName.contains("wlan")) {
					continue;
				}

				for (InterfaceAddress address : networkInterface.getInterfaceAddresses()) {
					if (!(address.getAddress() instanceof Inet4Address inetAddress)) {
						continue;
					}
					if (inetAddress.isLoopbackAddress() || inetAddress.isLinkLocalAddress()) {
						continue;
					}

					String hostAddress = inetAddress.getHostAddress();
					if (hostAddress == null || hostAddress.startsWith("169.254.")) {
						continue;
					}

					int prefixLength = address.getNetworkPrefixLength();
					if (prefixLength <= 0 || prefixLength > 32) {
						prefixLength = DEFAULT_PREFIX_LENGTH;
					}

					String networkKey = networkKey(hostAddress, prefixLength);
					if (!networkKeys.add(networkKey)) {
						continue;
					}

					List<String> subnetHosts = subnetHosts(hostAddress, prefixLength);
					scans.add(new SubnetScan(hostAddress, subnetHosts.size()));
					hosts.addAll(subnetHosts);
				}
			}
		} catch (Exception exception) {
			FeelTheDamageMod.LOGGER.warn("Failed to enumerate local network interfaces", exception);
		}

		if (!scans.isEmpty()) {
			FeelTheDamageMod.LOGGER.info(
					"Phone discovery will scan {} unique host(s) across {} subnet(s)",
					hosts.size(),
					scans.size()
			);
			for (SubnetScan scan : scans) {
				FeelTheDamageMod.LOGGER.info("  subnet via {} ({} host(s))", scan.localAddress(), scan.hostCount());
			}
		}

		if (hosts.isEmpty()) {
			return List.of();
		}

		return prioritizeNearLocalAddress(new ArrayList<>(hosts), scans);
	}

	public static List<String> broadcastAddresses() {
		Set<String> broadcasts = new LinkedHashSet<>();

		try {
			Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
			while (interfaces.hasMoreElements()) {
				NetworkInterface networkInterface = interfaces.nextElement();
				if (!networkInterface.isUp() || networkInterface.isLoopback()) {
					continue;
				}

				for (InterfaceAddress address : networkInterface.getInterfaceAddresses()) {
					if (address.getBroadcast() == null) {
						continue;
					}
					String broadcast = address.getBroadcast().getHostAddress();
					if (broadcast != null && !broadcast.isBlank()) {
						broadcasts.add(broadcast);
					}
				}
			}
		} catch (Exception exception) {
			FeelTheDamageMod.LOGGER.warn("Failed to enumerate broadcast addresses", exception);
		}

		return new ArrayList<>(broadcasts);
	}

	private static List<String> prioritizeNearLocalAddress(List<String> hosts, List<SubnetScan> scans) {
		if (scans.isEmpty()) {
			return hosts;
		}

		int localLastOctet = lastOctet(scans.getFirst().localAddress());
		hosts.sort(Comparator.comparingInt(host -> Math.abs(lastOctet(host) - localLastOctet)));
		return hosts;
	}

	private static List<String> subnetHosts(String localIp, int prefixLength) {
		String[] parts = localIp.split("\\.");
		if (parts.length != 4) {
			return List.of();
		}

		int ip = toInt(parts);
		int mask = prefixLength == 0 ? 0 : (-1 << (32 - prefixLength));
		int network = ip & mask;
		int broadcast = network | ~mask;

		List<String> hosts = new ArrayList<>();
		for (int candidate = network + 1; candidate < broadcast && hosts.size() < MAX_HOSTS_PER_SUBNET; candidate++) {
			hosts.add(fromInt(candidate));
		}
		return hosts;
	}

	private static String networkKey(String localIp, int prefixLength) {
		String[] parts = localIp.split("\\.");
		if (parts.length != 4) {
			return localIp + "/" + prefixLength;
		}

		int ip = toInt(parts);
		int mask = prefixLength == 0 ? 0 : (-1 << (32 - prefixLength));
		return (ip & mask) + "/" + prefixLength;
	}

	private static int toInt(String[] parts) {
		return (Integer.parseInt(parts[0]) << 24)
				| (Integer.parseInt(parts[1]) << 16)
				| (Integer.parseInt(parts[2]) << 8)
				| Integer.parseInt(parts[3]);
	}

	private static String fromInt(int ip) {
		return ((ip >>> 24) & 0xFF) + "."
				+ ((ip >>> 16) & 0xFF) + "."
				+ ((ip >>> 8) & 0xFF) + "."
				+ (ip & 0xFF);
	}

	private static int lastOctet(String ip) {
		int separator = ip.lastIndexOf('.');
		if (separator < 0) {
			return 0;
		}
		try {
			return Integer.parseInt(ip.substring(separator + 1));
		} catch (NumberFormatException exception) {
			return 0;
		}
	}
}
