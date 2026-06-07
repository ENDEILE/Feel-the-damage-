package dev.endeile.feelthedamage.client.ui;

import dev.endeile.feelthedamage.FeelTheDamageMod;
import dev.endeile.feelthedamage.config.ModConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class FeelTheDamageConfigScreen extends Screen {
	private static final int BUTTON_WIDTH = 260;
	private static final int BUTTON_HEIGHT = 20;
	private static final int BACKGROUND_COLOR = 0x88000000;
	private static final int PANEL_COLOR = 0xB0181818;

	private final Screen parent;

	public FeelTheDamageConfigScreen(Screen parent) {
		super(Component.translatable("screen.feel-the-damage.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		int centerX = this.width / 2;
		int y = this.height / 2 - 50;

		addRenderableWidget(Button.builder(
				Component.translatable("screen.feel-the-damage.menu.connection"),
				button -> openSection(new ConnectionSettingsScreen(this, FeelTheDamageMod.getConfig()))
		).bounds(centerX - BUTTON_WIDTH / 2, y, BUTTON_WIDTH, BUTTON_HEIGHT).build());
		y += 28;

		addRenderableWidget(Button.builder(
				Component.translatable("screen.feel-the-damage.menu.damage_vibration"),
				button -> openSection(new DamageVibrationSettingsScreen(this, FeelTheDamageMod.getConfig()))
		).bounds(centerX - BUTTON_WIDTH / 2, y, BUTTON_WIDTH, BUTTON_HEIGHT).build());
		y += 28;

		addRenderableWidget(Button.builder(
				Component.translatable("screen.feel-the-damage.menu.low_hp_vibration"),
				button -> openSection(new LowHpVibrationSettingsScreen(this, FeelTheDamageMod.getConfig()))
		).bounds(centerX - BUTTON_WIDTH / 2, y, BUTTON_WIDTH, BUTTON_HEIGHT).build());
		y += 36;

		addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> onClose())
				.bounds(centerX - 50, y, 100, BUTTON_HEIGHT)
				.build());
	}

	private void openSection(Screen sectionScreen) {
		if (this.minecraft != null) {
			this.minecraft.setScreen(sectionScreen);
		}
	}

	@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		graphics.fill(0, 0, this.width, this.height, BACKGROUND_COLOR);
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		renderBackground(graphics, mouseX, mouseY, partialTick);
		int centerX = this.width / 2;
		int panelTop = this.height / 2 - 72;
		graphics.fill(centerX - 150, panelTop, centerX + 150, panelTop + 170, PANEL_COLOR);
		graphics.drawCenteredString(this.font, this.title, this.width / 2, 16, 0xFFFFFF);
		graphics.drawCenteredString(
				this.font,
				Component.translatable("screen.feel-the-damage.menu.subtitle"),
				this.width / 2,
				30,
				0xFFAAAAAA
		);
		super.render(graphics, mouseX, mouseY, partialTick);
	}

	@Override
	public void onClose() {
		if (this.minecraft != null) {
			this.minecraft.setScreen(parent);
		}
	}
}
