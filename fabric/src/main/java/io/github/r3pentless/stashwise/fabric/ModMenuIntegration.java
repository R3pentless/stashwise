package io.github.r3pentless.stashwise.fabric;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import io.github.r3pentless.stashwise.client.ConfigScreen;

/** Opcjonalna integracja z Mod Menu: przycisk ustawien na liscie modow. Bez Mod Menu ta klasa sie nie laduje. */
public final class ModMenuIntegration implements ModMenuApi {

    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return ConfigScreen::new;
    }
}
