package dev.endeile.feelthedamage.integration;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import dev.endeile.feelthedamage.client.ui.FeelTheDamageConfigScreen;

public class ModMenuIntegration implements ModMenuApi {
	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		return FeelTheDamageConfigScreen::new;
	}
}
