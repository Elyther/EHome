package com.elyther.ehome;

import org.bukkit.ChatColor;
import org.bukkit.plugin.java.JavaPlugin;

public final class EHome extends JavaPlugin {

    private HomeStorage homeStorage;
    private HomeManager homeManager;
    private LanguageManager languageManager;
    private HomeGUI homeGUI;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        saveResource("lang.yml", false);

        languageManager = new LanguageManager(this);
        homeStorage = new HomeStorage(this);
        homeStorage.connect();
        homeStorage.createTable();

        homeManager = new HomeManager(this, homeStorage);
        homeGUI = new HomeGUI(this, homeManager);
        getServer().getPluginManager().registerEvents(homeManager, this);

        HomeCommand homeCommand = new HomeCommand(this, homeManager);

        if (getCommand("home") != null) {
            getCommand("home").setExecutor(homeCommand);
            getCommand("home").setTabCompleter(homeCommand);
        }
        if (getCommand("sethome") != null) {
            getCommand("sethome").setExecutor(homeCommand);
            getCommand("sethome").setTabCompleter(homeCommand);
        }
        if (getCommand("delhome") != null) {
            getCommand("delhome").setExecutor(homeCommand);
            getCommand("delhome").setTabCompleter(homeCommand);
        }

        getLogger().info("EHome has been enabled!");
        getLogger().info("Made by Elyther");
    }

    @Override
    public void onDisable() {
        if (homeStorage != null) homeStorage.close();
        getLogger().info("EHome has been disabled!");
    }

    public HomeStorage getHomeStorage() {
        return homeStorage;
    }

    public HomeManager getHomeManager() {
        return homeManager;
    }

    public LanguageManager getLanguageManager() {
        return languageManager;
    }

    public HomeGUI getHomeGUI() {
        return homeGUI;
    }

    public String color(String text) {
        if (text == null) return "";
        return ChatColor.translateAlternateColorCodes('&', text);
    }
}
