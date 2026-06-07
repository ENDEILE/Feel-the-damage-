package dev.endeile.feelthedamage.client.ui;

import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.Component;

public final class FloatSliderWidget extends AbstractSliderButton {
	private final float min;
	private final float max;
	private final float step;
	private final Component label;
	private final Runnable onApply;

	public FloatSliderWidget(
			int x,
			int y,
			int width,
			float min,
			float max,
			float step,
			float value,
			Component label,
			Runnable onApply
	) {
		super(x, y, width, 20, Component.empty(), toRatio(min, max, value));
		this.min = min;
		this.max = max;
		this.step = step;
		this.label = label;
		this.onApply = onApply;
		updateMessage();
	}

	public float getFloatValue() {
		float raw = min + (max - min) * (float) this.value;
		if (step <= 0) {
			return raw;
		}
		return Math.round(raw / step) * step;
	}

	@Override
	protected void updateMessage() {
		setMessage(label.copy().append(": " + formatValue(getFloatValue())));
	}

	@Override
	protected void applyValue() {
		onApply.run();
	}

	private String formatValue(float value) {
		if (step < 1.0f) {
			return String.format("%.1f", value);
		}
		return String.valueOf(Math.round(value));
	}

	private static double toRatio(float min, float max, float value) {
		if (max <= min) {
			return 0;
		}
		return (value - min) / (max - min);
	}
}
