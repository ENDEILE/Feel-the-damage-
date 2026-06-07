package dev.endeile.feelthedamage.network;

public record DamagePayload(
		String player,
		float damage,
		float baseDamage,
		boolean blocked,
		String sourceType,
		String sourceId,
		int durationMs,
		int amplitude,
		String vibrationKind,
		long timestamp
) {
	public static final String KIND_DAMAGE = "damage";
	public static final String KIND_LOW_HP = "low_hp";
	public static final String KIND_DEATH = "death";
}
