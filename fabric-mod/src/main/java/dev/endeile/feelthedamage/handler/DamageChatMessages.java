package dev.endeile.feelthedamage.handler;

import dev.endeile.feelthedamage.network.DamagePayload;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class DamageChatMessages {
	private static final Component PREFIX = Component.literal("[Feel The Damage] ")
			.withStyle(ChatFormatting.GOLD);

	private DamageChatMessages() {
	}

	public static void notifyDamage(ServerPlayer player, DamagePayload payload) {
		player.sendSystemMessage(
				PREFIX.copy()
						.append(Component.literal(String.format("%.1f", payload.damage()))
								.withStyle(ChatFormatting.RED))
						.append(Component.literal(" HP ")
								.withStyle(ChatFormatting.GRAY))
						.append(Component.literal("(" + payload.sourceType() + ")")
								.withStyle(ChatFormatting.YELLOW))
						.append(Component.literal(" · " + payload.durationMs() + "ms")
								.withStyle(ChatFormatting.GRAY))
		);
	}

	public static void notifySent(ServerPlayer player, int statusCode) {
		runOnServerThread(player, () -> player.sendSystemMessage(
				PREFIX.copy()
						.append(Component.literal("sent to phone")
								.withStyle(ChatFormatting.GREEN))
						.append(Component.literal(" (HTTP " + statusCode + ")")
								.withStyle(ChatFormatting.DARK_GRAY))
		));
	}

	public static void notifyPhoneUnreachable(ServerPlayer player, String reason) {
		runOnServerThread(player, () -> player.sendSystemMessage(
				PREFIX.copy()
						.append(Component.literal("phone unreachable")
								.withStyle(ChatFormatting.YELLOW))
						.append(Component.literal(" · " + reason)
								.withStyle(ChatFormatting.GRAY))
		));
	}

	public static void notifyDisabled(ServerPlayer player) {
		player.sendSystemMessage(
				PREFIX.copy()
						.append(Component.literal("mod disabled in config")
								.withStyle(ChatFormatting.DARK_GRAY))
		);
	}

	private static void runOnServerThread(ServerPlayer player, Runnable action) {
		MinecraftServer server = player.level().getServer();
		if (server != null) {
			server.execute(action);
		}
	}
}
