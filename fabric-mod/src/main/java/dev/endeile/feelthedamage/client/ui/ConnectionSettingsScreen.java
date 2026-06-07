package dev.endeile.feelthedamage.client.ui;

import dev.endeile.feelthedamage.FeelTheDamageMod;
import dev.endeile.feelthedamage.config.ModConfig;
import dev.endeile.feelthedamage.handler.DamageChatMessages;
import dev.endeile.feelthedamage.network.PhoneDiscovery;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class ConnectionSettingsScreen extends ConfigSectionScreen {
	private static final int STATUS_Y = 180;

	private Checkbox enabledCheckbox;
	private Checkbox debugCheckbox;
	private EditBox phoneHostField;
	private EditBox portField;
	private Button searchButton;
	private Button connectButton;

	private String statusText = "";
	private boolean searching;
	private boolean connecting;

	public ConnectionSettingsScreen(Screen parent, ModConfig config) {
		super(parent, Component.translatable("screen.feel-the-damage.menu.connection"), config);
		this.statusText = connectionStatusText(config);
	}

	@Override
	protected void init() {
		int left = panelLeft();
		int y = 36;

		enabledCheckbox = Checkbox.builder(Component.translatable("screen.feel-the-damage.enabled"), this.font)
				.pos(left, y)
				.selected(workingConfig.enabled())
				.onValueChange((checkbox, selected) -> workingConfig = workingConfig.withEnabled(selected))
				.build();
		addRenderableWidget(enabledCheckbox);
		y += 28;

		searchButton = Button.builder(
				Component.translatable(searching ? "screen.feel-the-damage.searching" : "screen.feel-the-damage.search"),
				button -> startSearch()
		).bounds(left, y, PANEL_WIDTH, 20).build();
		addRenderableWidget(searchButton);
		y += 28;

		phoneHostField = new EditBox(this.font, left, y, PANEL_WIDTH, 20, Component.translatable("screen.feel-the-damage.phone_host"));
		phoneHostField.setMaxLength(64);
		phoneHostField.setHint(Component.translatable("screen.feel-the-damage.phone_host_hint"));
		if (workingConfig.hasPhoneConfigured()) {
			phoneHostField.setValue(workingConfig.phoneHost());
		}
		addRenderableWidget(phoneHostField);
		y += 28;

		portField = new EditBox(this.font, left, y, PANEL_WIDTH, 20, Component.translatable("screen.feel-the-damage.port"));
		portField.setValue(Integer.toString(workingConfig.phonePort()));
		portField.setFilter(value -> value.chars().allMatch(Character::isDigit));
		portField.setMaxLength(5);
		portField.setHint(Component.translatable("screen.feel-the-damage.port_hint"));
		addRenderableWidget(portField);
		y += 28;

		connectButton = Button.builder(
				Component.translatable(connecting ? "screen.feel-the-damage.connecting" : "screen.feel-the-damage.connect"),
				button -> startConnect()
		).bounds(left, y, PANEL_WIDTH, 20).build();
		addRenderableWidget(connectButton);
		y += 28;

		debugCheckbox = Checkbox.builder(Component.translatable("screen.feel-the-damage.debug_logging"), this.font)
				.pos(left, y)
				.selected(workingConfig.debugLogging())
				.onValueChange((checkbox, selected) -> workingConfig = workingConfig.withDebugLogging(selected))
				.build();
		addRenderableWidget(debugCheckbox);

		addRenderableWidget(backButton(this.height - 32));
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		graphics.drawString(
				this.font,
				Component.translatable("screen.feel-the-damage.connection_status", statusText),
				panelLeft(),
				STATUS_Y,
				0xFFCCCCCC
		);
		graphics.drawWordWrap(
				this.font,
				Component.translatable("screen.feel-the-damage.hint"),
				panelLeft(),
				this.height - 72,
				PANEL_WIDTH,
				0xFF888888
		);
	}

	@Override
	protected void applyChanges() {
		statusText = connectionStatusText(workingConfig);
	}

	private void startSearch() {
		if (searching || connecting) {
			return;
		}

		Integer port = parsePortFromField();
		if (port == null) {
			statusText = Component.translatable("screen.feel-the-damage.invalid_port").getString();
			return;
		}

		searching = true;
		setConnectionButtonsActive(false);
		statusText = Component.translatable("screen.feel-the-damage.searching").getString();

		PhoneDiscovery.search(port).whenComplete((results, throwable) -> this.minecraft.execute(() -> {
			searching = false;
			resetConnectionButtonLabels();
			setConnectionButtonsActive(true);

			if (throwable != null) {
				statusText = Component.translatable("screen.feel-the-damage.search_failed").getString();
				FeelTheDamageMod.LOGGER.warn("Phone discovery failed", throwable);
				return;
			}

			if (results.isEmpty()) {
				statusText = Component.translatable("screen.feel-the-damage.not_found").getString();
				DamageChatMessages.notifyDiscoveryFailed();
				return;
			}

			PhoneDiscovery.DiscoveryResult bestMatch = results.getFirst();
			phoneHostField.setValue(bestMatch.host());
			portField.setValue(Integer.toString(bestMatch.port()));
			completeConnection(bestMatch.host(), bestMatch.port());
		}));
	}

	private void startConnect() {
		if (searching || connecting) {
			return;
		}

		String host = phoneHostField.getValue().trim();
		if (!ModConfig.isValidPhoneHost(host)) {
			statusText = Component.translatable("screen.feel-the-damage.invalid_host").getString();
			DamageChatMessages.notifyConnectionFailed(
					Component.translatable("screen.feel-the-damage.invalid_host").getString()
			);
			return;
		}

		Integer port = parsePortFromField();
		if (port == null) {
			statusText = Component.translatable("screen.feel-the-damage.invalid_port").getString();
			DamageChatMessages.notifyConnectionFailed(
					Component.translatable("screen.feel-the-damage.invalid_port").getString()
			);
			return;
		}

		connecting = true;
		setConnectionButtonsActive(false);
		statusText = Component.translatable("screen.feel-the-damage.connecting").getString();

		FeelTheDamageMod.getDamageNotifier().checkConnection(host, port).whenComplete((result, throwable) -> this.minecraft.execute(() -> {
			connecting = false;
			resetConnectionButtonLabels();
			setConnectionButtonsActive(true);

			if (throwable != null) {
				statusText = Component.translatable("screen.feel-the-damage.connection_failed").getString();
				FeelTheDamageMod.LOGGER.warn("Phone connection failed", throwable);
				DamageChatMessages.notifyConnectionFailed(throwable.getMessage());
				return;
			}

			if (!result.success()) {
				String reason = result.error() != null ? result.error() : "HTTP " + result.statusCode();
				statusText = Component.translatable("screen.feel-the-damage.connection_failed").getString();
				DamageChatMessages.notifyConnectionFailed(reason);
				return;
			}

			completeConnection(host, port);
		}));
	}

	private void completeConnection(String host, int port) {
		workingConfig = workingConfig.withPhoneHost(host).withPhonePort(port);
		FeelTheDamageMod.updateConfig(workingConfig);
		FeelTheDamageMod.getDamageNotifier().warmUpConnection();
		statusText = connectedStatusText(host, port);
		DamageChatMessages.notifyPhoneSet(host, port);
	}

	private Integer parsePortFromField() {
		try {
			String portText = portField.getValue().trim();
			if (portText.isEmpty()) {
				return null;
			}
			int port = Integer.parseInt(portText);
			if (port < 1 || port > 65535) {
				return null;
			}
			return port;
		} catch (NumberFormatException exception) {
			return null;
		}
	}

	private void setConnectionButtonsActive(boolean active) {
		searchButton.active = active;
		connectButton.active = active;
	}

	private void resetConnectionButtonLabels() {
		searchButton.setMessage(Component.translatable("screen.feel-the-damage.search"));
		connectButton.setMessage(Component.translatable("screen.feel-the-damage.connect"));
	}

	private static String connectionStatusText(ModConfig config) {
		if (!config.hasPhoneConfigured()) {
			return Component.translatable("screen.feel-the-damage.not_connected").getString();
		}
		return connectedStatusText(config.phoneHost(), config.phonePort());
	}

	private static String connectedStatusText(String host, int port) {
		return Component.translatable("screen.feel-the-damage.connected", host, port).getString();
	}
}
