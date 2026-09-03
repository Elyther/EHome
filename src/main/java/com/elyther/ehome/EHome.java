package com.elyther.ehome;

import org.bukkit.ChatColor;
import org.bukkit.plugin.java.JavaPlugin;

public final class EHome extends JavaPlugin {

    private HomeStorage homeStorage;
    private HomeManager homeManager;

    @Override
    public void onEnable() {

        // Create config.yml
        saveDefaultConfig();

        // Create lang.yml if it does not exist
        saveResource("lang.yml", false);

        // Initialize SQLite
        homeStorage = new HomeStorage(this);
        homeStorage.connect();
        homeStorage.createTable();

        // Initialize home manager
        homeManager = new HomeManager(this, homeStorage);

        /*
         * Register HomeManager as a listener.
         *
         * HomeManager handles:
         * - Teleport countdown
         * - Player movement cancellation
         * - Player quit cancellation
         */
        getServer().getPluginManager().registerEvents(
                homeManager,
                this
        );

        // Register commands
        HomeCommand homeCommand =
                new HomeCommand(this, homeManager);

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

        if (getCommand("homeadmin") != null) {
            getCommand("homeadmin").setExecutor(homeCommand);
            getCommand("homeadmin").setTabCompleter(homeCommand);
        }

        // Register GUI listener
        getServer().getPluginManager().registerEvents(
                new HomeGUI(this, homeManager),
                this
        );

        getLogger().info("EHome has been enabled!");
        getLogger().info("Made by Elyther");
    }

    @Override
    public void onDisable() {

        /*
         * Home data is stored in SQLite,
         * so homes will NOT disappear after restart.
         */
        if (homeStorage != null) {
            homeStorage.close();
        }

        getLogger().info("EHome has been disabled!");
    }

    public HomeStorage getHomeStorage() {
        return homeStorage;
    }

    public HomeManager getHomeManager() {
        return homeManager;
    }

    /**
     * Translates Minecraft color codes.
     *
     * Supports:
     * &a
     * &c
     * &l
     * etc.
     *
     * Also supports hex colors:
     * &#00FFAA
     */
    public String color(String text) {

        if (text == null) {
            return "";
        }

        // Hex colors: &#RRGGBB
        text = text.replaceAll(
                "&#([A-Fa-f0-9]{6})",
                "§x§$1".replaceAll(
                        "§([A-Fa-f0-9])",
                        "§$1§"
                )
        );

        return ChatColor.translateAlternateColorCodes(
                '&',
                text
        );
    }
}
