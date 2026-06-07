package dev.endeile.feelthedamage.handler;

import dev.endeile.feelthedamage.FeelTheDamageMod;
import dev.endeile.feelthedamage.config.ModConfig;
import dev.endeile.feelthedamage.network.DamagePayload;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public final class DamageChatMessages {
	private static final Component PREFIX = Component.literal("[Feel The Damage] ")
			.withStyle(ChatFormatting.GOLD);

	private DamageChatMessages() {
	}

	public static void notifyDeath(DamagePayload payload) {
		if (!FeelTheDamageMod.getConfig().showDamageInChat()) {
			return;
		}
		send(
				Component.literal("DEATH").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD)
						.append(Component.literal(" · " + payload.durationMs() + "ms").withStyle(ChatFormatting.GRAY))
		);
	}

	public static void notifyDamage(DamagePayload payload) {
		if (!FeelTheDamageMod.getConfig().showDamageInChat()) {
			return;
		}
		send(
				Component.literal(String.format("%.1f", payload.damage()))
						.withStyle(ChatFormatting.RED)
						.append(Component.literal(" HP ").withStyle(ChatFormatting.GRAY))
						.append(Component.literal("(" + payload.sourceType() + ")").withStyle(ChatFormatting.YELLOW))
						.append(Component.literal(" · " + payload.durationMs() + "ms").withStyle(ChatFormatting.GRAY))
		);
	}

	public static void notifySent(int statusCode) {
		send(
				Component.literal("sent to phone").withStyle(ChatFormatting.GREEN)
						.append(Component.literal(" (HTTP " + statusCode + ")").withStyle(ChatFormatting.DARK_GRAY))
		);
	}

	public static void notifyPhoneUnreachable(String reason) {
		send(
				Component.literal("phone unreachable").withStyle(ChatFormatting.YELLOW)
						.append(Component.literal(" · " + reason).withStyle(ChatFormatting.GRAY))
		);
	}

	public static void notifyDisabled() {
		send(Component.literal("mod disabled in settings").withStyle(ChatFormatting.DARK_GRAY));
	}

	public static void notifyPhoneSet(String host, int port) {
		send(
				Component.literal("phone set to ").withStyle(ChatFormatting.GREEN)
						.append(Component.literal(host + ":" + port).withStyle(ChatFormatting.AQUA))
		);
	}

	public static void notifyEnabledSet(boolean enabled) {
		send(
				Component.literal(enabled ? "enabled" : "disabled")
						.withStyle(enabled ? ChatFormatting.GREEN : ChatFormatting.YELLOW)
		);
	}

	public static void notifyStatus(ModConfig config) {
		send(
				Component.literal(config.enabled() ? "enabled" : "disabled")
						.withStyle(config.enabled() ? ChatFormatting.GREEN : ChatFormatting.YELLOW)
						.append(Component.literal(" · phone ").withStyle(ChatFormatting.GRAY))
						.append(Component.literal(
								config.hasPhoneConfigured()
										? config.phoneHost() + ":" + config.phonePort()
										: "not connected"
						).withStyle(ChatFormatting.AQUA))
		);
	}

	public static void notifyTestNoPhone() {
		send(
				Component.literal("connect phone first").withStyle(ChatFormatting.YELLOW)
						.append(Component.literal(" · Search or Connect in Connection settings").withStyle(ChatFormatting.GRAY))
		);
	}

	public static void notifyConnectionFailed(String reason) {
		send(
				Component.literal("connection failed").withStyle(ChatFormatting.YELLOW)
						.append(Component.literal(" · " + reason).withStyle(ChatFormatting.GRAY))
		);
	}

	public static void notifyTestSent() {
		send(Component.literal("test vibration sent").withStyle(ChatFormatting.GREEN));
	}

	public static void notifyTestFailed(String reason) {
		send(
				Component.literal("test vibration failed").withStyle(ChatFormatting.YELLOW)
						.append(Component.literal(" · " + reason).withStyle(ChatFormatting.GRAY))
		);
	}

	public static void notifyDiscoveryFailed() {
		send(
				Component.literal("no phone found on LAN").withStyle(ChatFormatting.YELLOW)
						.append(Component.literal(" · Start on phone, same Wi-Fi, or enter IP and press Connect")
								.withStyle(ChatFormatting.GRAY))
		);
	}

	private static void send(Component message) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.gui != null) {
			minecraft.gui.getChat().addMessage(PREFIX.copy().append(message));
		}
	}
}
