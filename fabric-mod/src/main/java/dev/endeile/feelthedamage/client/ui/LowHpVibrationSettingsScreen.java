package dev.endeile.feelthedamage.client.ui;



import dev.endeile.feelthedamage.config.LowHpStyle;

import dev.endeile.feelthedamage.config.ModConfig;

import dev.endeile.feelthedamage.network.DamagePayload;

import net.minecraft.client.gui.GuiGraphics;

import net.minecraft.client.gui.components.Button;

import net.minecraft.client.gui.components.Checkbox;

import net.minecraft.client.gui.screens.Screen;

import net.minecraft.network.chat.Component;



public class LowHpVibrationSettingsScreen extends ConfigSectionScreen {

	private Checkbox enabledCheckbox;

	private FloatSliderWidget thresholdSlider;

	private Button styleButton;

	private IntSliderWidget strengthSlider;

	private FloatSliderWidget rateSlider;



	private LowHpStyle selectedStyle;



	public LowHpVibrationSettingsScreen(Screen parent, ModConfig config) {

		super(parent, Component.translatable("screen.feel-the-damage.menu.low_hp_vibration"), config);

		this.selectedStyle = config.lowHpStyleEnum();

	}



	@Override

	protected void init() {

		int left = panelLeft();

		int y = 36;



		enabledCheckbox = Checkbox.builder(Component.translatable("screen.feel-the-damage.low_hp.enabled"), this.font)

				.pos(left, y)

				.selected(workingConfig.lowHpVibrationEnabled())

				.onValueChange((checkbox, selected) -> workingConfig = workingConfig.withLowHpVibrationEnabled(selected))

				.build();

		addRenderableWidget(enabledCheckbox);

		y += 36;



		thresholdSlider = new FloatSliderWidget(

				left,

				y,

				PANEL_WIDTH,

				0.5f,

				9.5f,

				0.5f,

				workingConfig.lowHpThresholdHearts(),

				Component.translatable("screen.feel-the-damage.low_hp.threshold"),

				() -> workingConfig = workingConfig.withLowHpThresholdHearts(thresholdSlider.getFloatValue())

		);

		addRenderableWidget(thresholdSlider);

		y += 28;



		styleButton = Button.builder(

				Component.translatable("screen.feel-the-damage.low_hp.style")

						.copy()

						.append(": ")

						.append(styleLabel(selectedStyle)),

				button -> {

					selectedStyle = selectedStyle.next();

					workingConfig = workingConfig.withLowHpStyle(selectedStyle.id());

					styleButton.setMessage(Component.translatable("screen.feel-the-damage.low_hp.style")

							.copy()

							.append(": ")

							.append(styleLabel(selectedStyle)));

					updateDependentControls();

				}).bounds(left, y, PANEL_WIDTH, 20).build();

		addRenderableWidget(styleButton);

		y += 28;



		rateSlider = new FloatSliderWidget(

				left,

				y,

				PANEL_WIDTH,

				1.0f,

				10.0f,

				0.5f,

				workingConfig.lowHpPeriodicRate(),

				Component.translatable("screen.feel-the-damage.low_hp.rate"),

				() -> workingConfig = workingConfig.withLowHpPeriodicRate(rateSlider.getFloatValue())

		);

		addRenderableWidget(rateSlider);

		y += 28;



		strengthSlider = new IntSliderWidget(

				left,

				y,

				PANEL_WIDTH,

				1,

				100,

				workingConfig.lowHpVibrationStrength(),

				Component.translatable("screen.feel-the-damage.low_hp.strength"),

				() -> workingConfig = workingConfig.withLowHpVibrationStrength(strengthSlider.getIntValue())

		);

		addRenderableWidget(strengthSlider);

		y += 32;



		addRenderableWidget(testVibrationButton(left, y, this::sendLowHpTest));

		updateDependentControls();

		addRenderableWidget(backButton(this.height - 32));

	}



	private void sendLowHpTest() {

		ModConfig preview = workingConfig

				.withLowHpThresholdHearts(thresholdSlider.getFloatValue())

				.withLowHpStyle(selectedStyle.id())

				.withLowHpPeriodicRate(rateSlider.getFloatValue())

				.withLowHpVibrationStrength(strengthSlider.getIntValue());



		float thresholdPoints = preview.lowHpThresholdPoints();

		float testHealth = Math.max(1.0f, thresholdPoints * 0.5f);

		var vibration = preview.computeLowHpVibration(testHealth, thresholdPoints);

		sendTestVibration(new DamagePayload(

				"Test",

				0,

				0,

				false,

				"low_hp",

				"minecraft:low_hp",

				vibration.durationMs(),

				vibration.amplitude(),

				DamagePayload.KIND_LOW_HP,

				System.currentTimeMillis()

		));

	}



	@Override

	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {

		super.render(graphics, mouseX, mouseY, partialTick);

		Component hint = switch (selectedStyle) {

			case CONSTANT -> Component.translatable("screen.feel-the-damage.low_hp.hint.constant");

			case PERIODIC -> Component.translatable("screen.feel-the-damage.low_hp.hint.periodic");

			case DYNAMIC -> Component.translatable("screen.feel-the-damage.low_hp.hint.dynamic");

		};

		graphics.drawWordWrap(this.font, hint, panelLeft(), this.height - 72, PANEL_WIDTH, 0xFF888888);

	}



	@Override

	protected void applyChanges() {

		workingConfig = workingConfig.withLowHpThresholdHearts(thresholdSlider.getFloatValue())

				.withLowHpStyle(selectedStyle.id());

		if (rateSlider.active) {

			workingConfig = workingConfig.withLowHpPeriodicRate(rateSlider.getFloatValue());

		}

		if (strengthSlider.active) {

			workingConfig = workingConfig.withLowHpVibrationStrength(strengthSlider.getIntValue());

		}

	}



	private void updateDependentControls() {

		boolean showRate = selectedStyle == LowHpStyle.PERIODIC || selectedStyle == LowHpStyle.DYNAMIC;

		rateSlider.visible = showRate;

		rateSlider.active = showRate;



		boolean manualStrength = selectedStyle != LowHpStyle.DYNAMIC;

		strengthSlider.visible = manualStrength;

		strengthSlider.active = manualStrength;

	}



	private static Component styleLabel(LowHpStyle style) {

		return switch (style) {

			case CONSTANT -> Component.translatable("screen.feel-the-damage.low_hp.style.constant");

			case PERIODIC -> Component.translatable("screen.feel-the-damage.low_hp.style.periodic");

			case DYNAMIC -> Component.translatable("screen.feel-the-damage.low_hp.style.dynamic");

		};

	}

}


