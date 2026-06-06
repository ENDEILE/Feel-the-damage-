package dev.endeile.feelthedamage.handler;

import net.minecraft.core.Holder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;

public final class DamageSourceClassifier {
	private DamageSourceClassifier() {
	}

	public record Classification(String sourceType, String sourceId) {
	}

	public static Classification classify(DamageSource source) {
		Holder<DamageType> damageType = source.typeHolder();
		String sourceId = "minecraft:" + source.getMsgId();
		String sourceType = resolveType(damageType);
		return new Classification(sourceType, sourceId);
	}

	private static String resolveType(Holder<DamageType> damageType) {
		if (damageType.is(DamageTypes.FALL)
				|| damageType.is(DamageTypes.STALAGMITE)
				|| damageType.is(DamageTypes.FALLING_BLOCK)
				|| damageType.is(DamageTypes.FALLING_ANVIL)
				|| damageType.is(DamageTypes.FALLING_STALACTITE)) {
			return "fall";
		}
		if (damageType.is(DamageTypes.IN_FIRE)
				|| damageType.is(DamageTypes.ON_FIRE)
				|| damageType.is(DamageTypes.LAVA)
				|| damageType.is(DamageTypes.HOT_FLOOR)
				|| damageType.is(DamageTypes.CAMPFIRE)) {
			return "fire";
		}
		if (damageType.is(DamageTypes.ARROW)
				|| damageType.is(DamageTypes.TRIDENT)
				|| damageType.is(DamageTypes.FIREWORKS)
				|| damageType.is(DamageTypes.THROWN)
				|| damageType.is(DamageTypes.MOB_PROJECTILE)
				|| damageType.is(DamageTypes.OUTSIDE_BORDER)) {
			return "projectile";
		}
		if (damageType.is(DamageTypes.MAGIC)
				|| damageType.is(DamageTypes.INDIRECT_MAGIC)
				|| damageType.is(DamageTypes.THORNS)
				|| damageType.is(DamageTypes.DRAGON_BREATH)
				|| damageType.is(DamageTypes.SONIC_BOOM)
				|| damageType.is(DamageTypes.WIND_CHARGE)) {
			return "magic";
		}
		if (damageType.is(DamageTypes.PLAYER_ATTACK)) {
			return "player";
		}
		if (damageType.is(DamageTypes.MOB_ATTACK)
				|| damageType.is(DamageTypes.MOB_ATTACK_NO_AGGRO)
				|| damageType.is(DamageTypes.CACTUS)
				|| damageType.is(DamageTypes.SWEET_BERRY_BUSH)
				|| damageType.is(DamageTypes.CRAMMING)
				|| damageType.is(DamageTypes.GENERIC)) {
			return "mob";
		}
		return "other";
	}
}
