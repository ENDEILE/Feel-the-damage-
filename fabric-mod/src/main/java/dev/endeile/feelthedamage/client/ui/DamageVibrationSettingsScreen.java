package dev.endeile.feelthedamage.client.ui;

import dev.endeile.feelthedamage.config.ModConfig;
import dev.endeile.feelthedamage.network.DamagePayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class DamageVibrationSettingsScreen extends ConfigSectionScreen {
	private Checkbox enabledCheckbox;
	private Checkbox showDamageInChatCheckbox;
	private Checkbox scaleByDamageCheckbox;
	private IntSliderWidget strengthSlider;
	private IntSliderWidget durationSlider;

	public DamageVibrationSettingsScreen(Screen parent, ModConfig config) {
		super(parent, Component.translatable("screen.feel-the-damage.menu.damage_vibration"), config);
	}

	@Override
	protected void init() {
		int left = panelLeft();
		int y = 36;

		enabledCheckbox = Checkbox.builder(Component.translatable("screen.feel-the-damage.damage.enabled"), this.font)
				.pos(left, y)
				.selected(workingConfig.damageVibrationEnabled())
				.onValueChange((checkbox, selected) -> {
					workingConfig = workingConfig.withDamageVibrationEnabled(selected);
					updateDependentControls();
				})
				.build();
		addRenderableWidget(enabledCheckbox);
		y += 28;

		showDamageInChatCheckbox = Checkbox.builder(
				Component.translatable("screen.feel-the-damage.damage.show_in_chat"),
				this.font
		).pos(left, y)
				.selected(workingConfig.showDamageInChat())
				.onValueChange((checkbox, selected) -> workingConfig = workingConfig.withShowDamageInChat(selected))
				.build();
		addRenderableWidget(showDamageInChatCheckbox);
		y += 28;

		scaleByDamageCheckbox = Checkbox.builder(
				Component.translatable("screen.feel-the-damage.damage.scale_by_damage"),
				this.font
		).pos(left, y)
				.selected(workingConfig.scaleVibrationByDamage())
				.onValueChange((checkbox, selected) -> {
					workingConfig = workingConfig.withScaleVibrationByDamage(selected);
					updateDependentControls();
				})
				.build();
		addRenderableWidget(scaleByDamageCheckbox);
		y += 36;

		strengthSlider = new IntSliderWidget(
				left,
				y,
				PANEL_WIDTH,
				1,
				100,
				workingConfig.damageVibrationStrength(),
				Component.translatable("screen.feel-the-damage.damage.strength"),
				() -> workingConfig = workingConfig.withDamageVibrationStrength(strengthSlider.getIntValue())
		);
		addRenderableWidget(strengthSlider);
		y += 28;

		durationSlider = new IntSliderWidget(
				left,
				y,
				PANEL_WIDTH,
				50,
				2000,
				workingConfig.damageVibrationDurationMs(),
				Component.translatable("screen.feel-the-damage.damage.duration"),
				() -> workingConfig = workingConfig.withDamageVibrationDurationMs(durationSlider.getIntValue())
		);
		addRenderableWidget(durationSlider);
		y += 32;

		addRenderableWidget(testVibrationButton(left, y, this::sendDamageTest));
		updateDependentControls();
		addRenderableWidget(backButton(this.height - 32));
	}

	private void sendDamageTest() {
		ModConfig preview = workingConfig
				.withDamageVibrationStrength(strengthSlider.getIntValue())
				.withDamageVibrationDurationMs(durationSlider.getIntValue());
		var vibration = preview.computeDamageVibration(4.0f);
		sendTestVibration(new DamagePayload(
				"Test",
				4.0f,
				4.0f,
				false,
				"other",
				"minecraft:test",
				vibration.durationMs(),
				vibration.amplitude(),
				DamagePayload.KIND_DAMAGE,
				System.currentTimeMillis()
		));
	}

	private void updateDependentControls() {
		boolean sectionEnabled = workingConfig.damageVibrationEnabled();
		boolean adaptive = workingConfig.scaleVibrationByDamage();

		showDamageInChatCheckbox.active = sectionEnabled;
		scaleByDamageCheckbox.active = sectionEnabled;
		strengthSlider.active = sectionEnabled;
		durationSlider.active = sectionEnabled;

		Component strengthLabel = adaptive
				? Component.translatable("screen.feel-the-damage.damage.strength_max")
				: Component.translatable("screen.feel-the-damage.damage.strength");
		Component durationLabel = adaptive
				? Component.translatable("screen.feel-the-damage.damage.duration_max")
				: Component.translatable("screen.feel-the-damage.damage.duration");
		strengthSlider.setLabel(strengthLabel);
		durationSlider.setLabel(durationLabel);
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		Component hint = workingConfig.scaleVibrationByDamage()
				? Component.translatable("screen.feel-the-damage.damage.scale_hint")
				: Component.translatable("screen.feel-the-damage.damage.fixed_hint");
		graphics.drawWordWrap(this.font, hint, panelLeft(), this.height - 72, PANEL_WIDTH, 0xFF888888);
	}

	@Override
	protected void applyChanges() {
		workingConfig = workingConfig.withShowDamageInChat(showDamageInChatCheckbox.selected());
		workingConfig = workingConfig.withDamageVibrationStrength(strengthSlider.getIntValue());
		workingConfig = workingConfig.withDamageVibrationDurationMs(durationSlider.getIntValue());
	}
}
