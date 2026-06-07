package dev.endeile.feelthedamage.config;

public enum LowHpStyle {
	CONSTANT("constant"),
	PERIODIC("periodic"),
	DYNAMIC("dynamic");

	private final String id;

	LowHpStyle(String id) {
		this.id = id;
	}

	public String id() {
		return id;
	}

	public static LowHpStyle fromId(String value) {
		if (value == null) {
			return PERIODIC;
		}
		for (LowHpStyle style : values()) {
			if (style.id.equalsIgnoreCase(value)) {
				return style;
			}
		}
		return PERIODIC;
	}

	public LowHpStyle next() {
		return values()[(ordinal() + 1) % values().length];
	}
}
