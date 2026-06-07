package dev.endeile.feelthedamage.client.ui;

import dev.endeile.feelthedamage.FeelTheDamageMod;
import dev.endeile.feelthedamage.config.ModConfig;
import dev.endeile.feelthedamage.handler.DamageChatMessages;
import dev.endeile.feelthedamage.network.DamagePayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public abstract class ConfigSectionScreen extends Screen {
	protected static final int PANEL_WIDTH = 320;
	protected static final int BACKGROUND_COLOR = 0x88000000;
	protected static final int PANEL_COLOR = 0xB0181818;

	protected final Screen parent;
	protected ModConfig workingConfig;

	protected ConfigSectionScreen(Screen parent, Component title, ModConfig config) {
		super(title);
		this.parent = parent;
		this.workingConfig = config;
	}

	protected int panelLeft() {
		return this.width / 2 - PANEL_WIDTH / 2;
	}

	@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		graphics.fill(0, 0, this.width, this.height, BACKGROUND_COLOR);
	}

	protected void drawPanel(GuiGraphics graphics) {
		int left = panelLeft() - 14;
		int top = 22;
		int right = panelLeft() + PANEL_WIDTH + 14;
		int bottom = this.height - 28;
		graphics.fill(left, top, right, bottom, PANEL_COLOR);
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		renderBackground(graphics, mouseX, mouseY, partialTick);
		drawPanel(graphics);
		graphics.drawCenteredString(this.font, this.title, this.width / 2, 8, 0xFFFFFF);
		super.render(graphics, mouseX, mouseY, partialTick);
	}

	protected Button backButton(int y) {
		return Button.builder(Component.translatable("gui.back"), button -> saveAndReturn())
				.bounds(this.width / 2 - 50, y, 100, 20)
				.build();
	}

	protected Button testVibrationButton(int x, int y, Runnable onTest) {
		return Button.builder(Component.translatable("screen.feel-the-damage.test_vibration"), button -> onTest.run())
				.bounds(x, y, PANEL_WIDTH, 20)
				.build();
	}

	protected void sendTestVibration(DamagePayload payload) {
		applyChanges();
		ModConfig saved = FeelTheDamageMod.getConfig();
		if (!saved.hasPhoneConfigured()) {
			DamageChatMessages.notifyTestNoPhone();
			return;
		}
		FeelTheDamageMod.getDamageNotifier().sendTest(payload);
	}

	protected void saveAndReturn() {
		applyChanges();
		FeelTheDamageMod.updateConfig(workingConfig);
		FeelTheDamageMod.getDamageNotifier().warmUpConnection();
		if (this.minecraft != null) {
			this.minecraft.setScreen(parent);
		}
	}

	@Override
	public void onClose() {
		saveAndReturn();
	}

	protected abstract void applyChanges();
}
