package dev.endeile.feelthedamage.client.ui;

import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.Component;

public final class IntSliderWidget extends AbstractSliderButton {
	private final int min;
	private final int max;
	private Component label;
	private final Runnable onApply;

	public IntSliderWidget(int x, int y, int width, int min, int max, int value, Component label, Runnable onApply) {
		super(x, y, width, 20, Component.empty(), toRatio(min, max, value));
		this.min = min;
		this.max = max;
		this.label = label;
		this.onApply = onApply;
		updateMessage();
	}

	public int getIntValue() {
		return Math.round(min + (float) (max - min) * (float) this.value);
	}

	public void setIntValue(int value) {
		this.value = toRatio(min, max, value);
		updateMessage();
	}

	public void setLabel(Component label) {
		this.label = label;
		updateMessage();
	}

	@Override
	protected void updateMessage() {
		setMessage(label.copy().append(": " + getIntValue()));
	}

	@Override
	protected void applyValue() {
		onApply.run();
	}

	private static double toRatio(int min, int max, int value) {
		if (max <= min) {
			return 0;
		}
		return (value - min) / (double) (max - min);
	}
}
