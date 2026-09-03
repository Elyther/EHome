package com.elyther.ehome;

import java.io.File;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class HomeStorage {

    private final EHome plugin;
    private Connection connection;

    public HomeStorage(EHome plugin) {
        this.plugin = plugin;
    }

    public void connect() {

        try {
            File dataFolder = plugin.getDataFolder();

            if (!dataFolder.exists()) {
                dataFolder.mkdirs();
            }

            File databaseFile = new File(dataFolder, "homes.db");

            String url = "jdbc:sqlite:" + databaseFile.getAbsolutePath();

            connection = DriverManager.getConnection(url);

            try (Statement statement = connection.createStatement()) {
                statement.execute("PRAGMA foreign_keys = ON");
            }

            plugin.getLogger().info("SQLite database connected.");

        } catch (SQLException e) {
            plugin.getLogger().severe("Could not connect to SQLite database!");
            e.printStackTrace();
        }
    }

    public void createTable() {

        if (connection == null) {
            return;
        }

        String sql = """
                CREATE TABLE IF NOT EXISTS homes (
                    uuid TEXT NOT NULL,
                    slot INTEGER NOT NULL,
                    world TEXT NOT NULL,
                    x DOUBLE NOT NULL,
                    y DOUBLE NOT NULL,
                    z DOUBLE NOT NULL,
                    yaw FLOAT NOT NULL,
                    pitch FLOAT NOT NULL,
                    PRIMARY KEY (uuid, slot)
                )
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.executeUpdate();

            plugin.getLogger().info("Homes table is ready.");

        } catch (SQLException e) {
            plugin.getLogger().severe("Could not create homes table!");
            e.printStackTrace();
        }
    }

    public void saveHome(HomeManager.Home home) {

        if (connection == null || home == null) {
            return;
        }

        String sql = """
                INSERT INTO homes
                (uuid, slot, world, x, y, z, yaw, pitch)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT(uuid, slot)
                DO UPDATE SET
                    world = excluded.world,
                    x = excluded.x,
                    y = excluded.y,
                    z = excluded.z,
                    yaw = excluded.yaw,
                    pitch = excluded.pitch
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, home.uuid().toString());
            statement.setInt(2, home.slot());
            statement.setString(3, home.world());
            statement.setDouble(4, home.x());
            statement.setDouble(5, home.y());
            statement.setDouble(6, home.z());
            statement.setFloat(7, home.yaw());
            statement.setFloat(8, home.pitch());

            statement.executeUpdate();

        } catch (SQLException e) {
            plugin.getLogger().severe("Could not save home!");
            e.printStackTrace();
        }
    }

    public void deleteHome(UUID uuid, int slot) {

        if (connection == null) {
            return;
        }

        String sql = """
                DELETE FROM homes
                WHERE uuid = ? AND slot = ?
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, uuid.toString());
            statement.setInt(2, slot);

            statement.executeUpdate();

        } catch (SQLException e) {
            plugin.getLogger().severe("Could not delete home!");
            e.printStackTrace();
        }
    }

    public HomeManager.Home getHome(UUID uuid, int slot) {

        if (connection == null) {
            return null;
        }

        String sql = """
                SELECT uuid, slot, world, x, y, z, yaw, pitch
                FROM homes
                WHERE uuid = ? AND slot = ?
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, uuid.toString());
            statement.setInt(2, slot);

            try (ResultSet result = statement.executeQuery()) {

                if (!result.next()) {
                    return null;
                }

                return new HomeManager.Home(
                        UUID.fromString(result.getString("uuid")),
                        result.getInt("slot"),
                        result.getString("world"),
                        result.getDouble("x"),
                        result.getDouble("y"),
                        result.getDouble("z"),
                        result.getFloat("yaw"),
                        result.getFloat("pitch")
                );
            }

        } catch (SQLException e) {
            plugin.getLogger().severe("Could not load home!");
            e.printStackTrace();
        }

        return null;
    }

    public List<HomeManager.Home> getHomes(UUID uuid) {

        List<HomeManager.Home> homes = new ArrayList<>();

        if (connection == null) {
            return homes;
        }

        String sql = """
                SELECT uuid, slot, world, x, y, z, yaw, pitch
                FROM homes
                WHERE uuid = ?
                ORDER BY slot ASC
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, uuid.toString());

            try (ResultSet result = statement.executeQuery()) {

                while (result.next()) {

                    HomeManager.Home home = new HomeManager.Home(
                            UUID.fromString(result.getString("uuid")),
                            result.getInt("slot"),
                            result.getString("world"),
                            result.getDouble("x"),
                            result.getDouble("y"),
                            result.getDouble("z"),
                            result.getFloat("yaw"),
                            result.getFloat("pitch")
                    );

                    homes.add(home);
                }
            }

        } catch (SQLException e) {
            plugin.getLogger().severe("Could not load homes!");
            e.printStackTrace();
        }

        return homes;
    }

    public void close() {

        if (connection == null) {
            return;
        }

        try {
            if (!connection.isClosed()) {
                connection.close();
            }

            plugin.getLogger().info("SQLite database closed.");

        } catch (SQLException e) {
            plugin.getLogger().severe("Could not close SQLite database!");
            e.printStackTrace();
        }
    }

    public Connection getConnection() {
        return connection;
    }
}
