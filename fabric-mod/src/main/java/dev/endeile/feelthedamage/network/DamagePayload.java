package dev.endeile.feelthedamage.network;

public record DamagePayload(
		String player,
		float damage,
		float baseDamage,
		boolean blocked,
		String sourceType,
		String sourceId,
		int durationMs,
		long timestamp
) {
}
