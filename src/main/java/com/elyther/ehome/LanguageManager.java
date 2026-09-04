package com.elyther.ehome;

import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;

public class LanguageManager {

    private final EHome plugin;
    private YamlConfiguration language;

    public LanguageManager(EHome plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        File file = new File(plugin.getDataFolder(), "lang.yml");

        if (!file.exists()) {
            plugin.saveResource("lang.yml", false);
        }

        language = YamlConfiguration.loadConfiguration(file);
    }

    public String get(String path) {

        String selectedLanguage =
                language.getString("language", "en");

        String value = language.getString(
                selectedLanguage + "." + path
        );

        if (value == null) {
            value = language.getString(
                    "en." + path,
                    path
            );
        }

        return plugin.color(value);
    }

    public String get(String path, String... replacements) {

        String value = get(path);

        for (int i = 0; i + 1 < replacements.length; i += 2) {
            value = value.replace(
                    replacements[i],
                    replacements[i + 1]
            );
        }

        return value;
    }
}
