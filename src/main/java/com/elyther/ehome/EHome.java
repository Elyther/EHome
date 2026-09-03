package com.elyther.ehome;

import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;

public final class EHome extends JavaPlugin {

    private static EHome instance;

    private HomeDatabase database;
    private HomeManager homeManager;
    private HomeGUI homeGUI;

    @Override
    public void onEnable() {

        instance = this;

        saveDefaultConfig();
        saveResource("lang.yml", false);

        if (!getDataFolder().exists()) {
            getDataFolder().mkdirs();
        }

        try {
            database = new HomeDatabase(
                    new File(getDataFolder(), "homes.db")
            );

            database.connect();
            database.createTables();

        } catch (Exception e) {

            getLogger().severe("Could not initialize SQLite database!");
            e.printStackTrace();

            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        homeManager = new HomeManager(this, database);

        homeGUI = new HomeGUI(this, homeManager);

        HomeCommand homeCommand =
                new HomeCommand(this, homeManager, homeGUI);

        HomeAdminCommand adminCommand =
                new HomeAdminCommand(this, homeManager);

        getCommand("home").setExecutor(homeCommand);
        getCommand("home").setTabCompleter(homeCommand);

        getCommand("sethome").setExecutor(homeCommand);
        getCommand("sethome").setTabCompleter(homeCommand);

        getCommand("delhome").setExecutor(homeCommand);
        getCommand("delhome").setTabCompleter(homeCommand);

        getCommand("homeadmin").setExecutor(adminCommand);
        getCommand("homeadmin").setTabCompleter(adminCommand);

        getServer().getPluginManager()
                .registerEvents(homeGUI, this);

        getLogger().info("EHome has been enabled!");
    }

    @Override
    public void onDisable() {

        if (database != null) {
            database.close();
        }

        getLogger().info("EHome has been disabled!");
    }

    public static EHome getInstance() {
        return instance;
    }

    public HomeDatabase getDatabase() {
        return database;
    }

    public HomeManager getHomeManager() {
        return homeManager;
    }

    public HomeGUI getHomeGUI() {
        return homeGUI;
    }
}
