package com.elyther.ehome;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.Arrays;

public class HomeGUI implements Listener {

    private final EHome plugin;
    private final HomeManager homeManager;

    private final NamespacedKey slotKey;
    private final NamespacedKey actionKey;

    // =====================================================
    // GUI SLOTS
    // =====================================================

    // Team Home - normal homes-dan kənarda
    private static final int TEAM_HOME_SLOT = 10;

    // 5 normal home
    private static final int[] BED_SLOTS = {
            11, 12, 13, 14, 15
    };

    // Silmə düymələri
    private static final int[] DYE_SLOTS = {
            19, 20, 21, 22, 23
    };

    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public HomeGUI(
            EHome plugin,
            HomeManager homeManager
    ) {

        this.plugin = plugin;
        this.homeManager = homeManager;

        slotKey =
                new NamespacedKey(
                        plugin,
                        "home-slot"
                );

        actionKey =
                new NamespacedKey(
                        plugin,
                        "home-action"
                );
    }

    // =====================================================
    // OPEN
    // =====================================================

    public void open(Player player) {

        String title =
                plugin.getLanguageManager()
                        .get("home.title");

        Inventory inventory =
                Bukkit.createInventory(
                        null,
                        36,
                        title
                );

        // =================================================
        // GLASS BACKGROUND
        // =================================================

        ItemStack glass =
                createItem(
                        Material.GRAY_STAINED_GLASS_PANE,
                        "&7"
                );

        for (int i = 0; i < 36; i++) {

            inventory.setItem(
                    i,
                    glass
            );
        }

        // =================================================
        // TEAM HOME
        // =================================================

        boolean hasTeamHome =
                hasTeamHome(player);

        Material bannerMaterial =
                hasTeamHome
                        ? Material.BLUE_BANNER
                        : Material.WHITE_BANNER;

        String bannerName =
                plugin.getLanguageManager()
                        .get("team-home.name");

        String bannerLore;

        if (hasTeamHome) {

            bannerLore =
                    plugin.getLanguageManager()
                            .get(
                                    "team-home.teleport"
                            );

        } else {

            bannerLore =
                    plugin.getLanguageManager()
                            .get(
                                    "team-home.create"
                            );
        }

        ItemStack teamHome =
                createItem(
                        bannerMaterial,
                        bannerName,
                        bannerLore
                );

        setData(
                teamHome,
                0,
                "team-home"
        );

        inventory.setItem(
                TEAM_HOME_SLOT,
                teamHome
        );

        // =================================================
        // NORMAL HOMES
        // =================================================

        for (int slot = 1; slot <= 5; slot++) {

            int bedSlot =
                    BED_SLOTS[slot - 1];

            int dyeSlot =
                    DYE_SLOTS[slot - 1];

            boolean allowed =
                    homeManager.canUseSlot(
                            player,
                            slot
                    );

            boolean hasHome =
                    homeManager.hasHome(
                            player.getUniqueId(),
                            slot
                    );

            // =================================================
            // BED
            // =================================================

            Material bedMaterial;

            String bedName;
            String bedLore;

            if (!allowed) {

                // İcazə yoxdur
                bedMaterial =
                        Material.RED_BED;

                bedName =
                        plugin.getLanguageManager()
                                .get(
                                        "gui.home-locked",
                                        "%slot%",
                                        String.valueOf(slot)
                                );

                bedLore =
                        plugin.getLanguageManager()
                                .get(
                                        "gui.no-permission"
                                );

            } else if (hasHome) {

                // Ev mövcuddur
                bedMaterial =
                        Material.BLUE_BED;

                bedName =
                        plugin.getLanguageManager()
                                .get(
                                        "gui.home-set",
                                        "%slot%",
                                        String.valueOf(slot)
                                );

                bedLore =
                        plugin.getLanguageManager()
                                .get(
                                        "gui.teleport"
                                );

            } else {

                // Ev yoxdur
                bedMaterial =
                        Material.GRAY_BED;

                bedName =
                        plugin.getLanguageManager()
                                .get(
                                        "gui.home-empty",
                                        "%slot%",
                                        String.valueOf(slot)
                                );

                bedLore =
                        plugin.getLanguageManager()
                                .get(
                                        "gui.set-command",
                                        "%slot%",
                                        String.valueOf(slot)
                                );
            }

            ItemStack bed =
                    createItem(
                            bedMaterial,
                            bedName,
                            bedLore
                    );

            setData(
                    bed,
                    slot,
                    "teleport"
            );

            inventory.setItem(
                    bedSlot,
                    bed
            );

            // =================================================
            // DYE / DELETE
            // =================================================

            Material dyeMaterial;

            String dyeName;
            String dyeLore;

            if (!allowed) {

                dyeMaterial =
                        Material.RED_DYE;

                dyeName =
                        plugin.getLanguageManager()
                                .get(
                                        "gui.home-locked",
                                        "%slot%",
                                        String.valueOf(slot)
                                );

                dyeLore =
                        plugin.getLanguageManager()
                                .get(
                                        "gui.no-permission"
                                );

            } else if (hasHome) {

                dyeMaterial =
                        Material.BLUE_DYE;

                dyeName =
                        plugin.getLanguageManager()
                                .get(
                                        "gui.delete",
                                        "%slot%",
                                        String.valueOf(slot)
                                );

                dyeLore =
                        plugin.getLanguageManager()
                                .get(
                                        "gui.delete-lore"
                                );

            } else {

                dyeMaterial =
                        Material.GRAY_DYE;

                dyeName =
                        plugin.getLanguageManager()
                                .get(
                                        "gui.home-empty",
                                        "%slot%",
                                        String.valueOf(slot)
                                );

                dyeLore =
                        plugin.getLanguageManager()
                                .get(
                                        "gui.empty"
                                );
            }

            ItemStack dye =
                    createItem(
                            dyeMaterial,
                            dyeName,
                            dyeLore
                    );

            setData(
                    dye,
                    slot,
                    "delete"
            );

            inventory.setItem(
                    dyeSlot,
                    dye
            );
        }

        // =====================================================
        // OPEN GUI
        // =====================================================

        player.openInventory(
                inventory
        );
    }

    // =====================================================
    // CLICK
    // =====================================================

    @EventHandler
    public void onClick(
            InventoryClickEvent event
    ) {

        if (!(event.getWhoClicked()
                instanceof Player player)) {

            return;
        }

        String title =
                plugin.getLanguageManager()
                        .get("home.title");

        // Yalnız bizim GUI
        if (!event.getView()
                .getTitle()
                .equals(title)) {

            return;
        }

        // Item götürməyə icazə vermə
        event.setCancelled(true);

        ItemStack item =
                event.getCurrentItem();

        if (item == null ||
                item.getType() ==
                        Material.AIR) {

            return;
        }

        ItemMeta meta =
                item.getItemMeta();

        if (meta == null) {

            return;
        }

        Integer slot =
                meta.getPersistentDataContainer()
                        .get(
                                slotKey,
                                PersistentDataType.INTEGER
                        );

        String action =
                meta.getPersistentDataContainer()
                        .get(
                                actionKey,
                                PersistentDataType.STRING
                        );

        if (slot == null ||
                action == null) {

            return;
        }

        // =====================================================
        // TEAM HOME CLICK
        // =====================================================

        if (action.equals("team-home")) {

            player.closeInventory();

            // Team home varsa
            if (hasTeamHome(player)) {

                player.performCommand(
                        "team home"
                );

            }

            // Team home yoxdursa
            else {

                player.performCommand(
                        "team sethome"
                );
            }

            return;
        }

        // =====================================================
        // BED CLICK
        // =====================================================

        if (action.equals("teleport")) {

            // -------------------------------------------------
            // Permission
            // -------------------------------------------------

            if (!homeManager.canUseSlot(
                    player,
                    slot
            )) {

                send(
                        player,
                        "home.no-permission"
                );

                return;
            }

            // -------------------------------------------------
            // HOME VARSA → TELEPORT
            // -------------------------------------------------

            if (homeManager.hasHome(
                    player.getUniqueId(),
                    slot
            )) {

                player.closeInventory();

                homeManager.teleportToHome(
                        player,
                        slot
                );

                return;
            }

            // -------------------------------------------------
            // HOME YOXDURSA → SETHOME
            // -------------------------------------------------

            player.closeInventory();

            player.performCommand(
                    "sethome " + slot
            );

            return;
        }

        // =====================================================
        // DELETE CLICK
        // =====================================================

        if (action.equals("delete")) {

            // -------------------------------------------------
            // Permission
            // -------------------------------------------------

            if (!homeManager.canUseSlot(
                    player,
                    slot
            )) {

                send(
                        player,
                        "home.no-permission"
                );

                return;
            }

            // -------------------------------------------------
            // Home yoxdur
            // -------------------------------------------------

            if (!homeManager.hasHome(
                    player.getUniqueId(),
                    slot
            )) {

                return;
            }

            // -------------------------------------------------
            // Delete
            // -------------------------------------------------

            homeManager.deleteHome(
                    player.getUniqueId(),
                    slot
            );

            send(
                    player,
                    "home.deleted"
            );

            // GUI-ni yenilə
            open(player);
        }
    }

    // =====================================================
    // TEAM HOME CHECK
    // =====================================================

    /**
     * ETeam pluginindən player-in team home vəziyyətini yoxlayır.
     *
     * EHome ETeam-in Java class-larına birbaşa dependency
     * etmədiyi üçün reflection istifadə olunur.
     *
     * Məntiq:
     *
     * ETeam
     *   ↓
     * getTeamManager()
     *   ↓
     * getTeam(player UUID)
     *   ↓
     * team.hasHome()
     */
    private boolean hasTeamHome(
            Player player
    ) {

        try {

            Plugin eteam =
                    Bukkit.getPluginManager()
                            .getPlugin("ETeam");

            if (eteam == null ||
                    !eteam.isEnabled()) {

                return false;
            }

            // =================================================
            // getTeamManager()
            // =================================================

            Method getTeamManager =
                    eteam.getClass()
                            .getMethod(
                                    "getTeamManager"
                            );

            Object teamManager =
                    getTeamManager.invoke(
                            eteam
                    );

            if (teamManager == null) {

                return false;
            }

            // =================================================
            // getTeam(UUID)
            // =================================================

            Method getTeam =
                    teamManager.getClass()
                            .getMethod(
                                    "getTeam",
                                    java.util.UUID.class
                            );

            Object team =
                    getTeam.invoke(
                            teamManager,
                            player.getUniqueId()
                    );

            if (team == null) {

                return false;
            }

            // =================================================
            // hasHome()
            // =================================================

            Method hasHome =
                    team.getClass()
                            .getMethod(
                                    "hasHome"
                            );

            Object result =
                    hasHome.invoke(
                            team
                    );

            if (result instanceof Boolean) {

                return (Boolean) result;
            }

        } catch (Exception ignored) {
        }

        return false;
    }

    // =====================================================
    // CREATE ITEM
    // =====================================================

    private ItemStack createItem(
            Material material,
            String name,
            String... lore
    ) {

        ItemStack item =
                new ItemStack(material);

        ItemMeta meta =
                item.getItemMeta();

        if (meta == null) {

            return item;
        }

        // =================================================
        // NAME
        // =================================================

        meta.setDisplayName(
                plugin.color(name)
        );

        // =================================================
        // LORE
        // =================================================

        if (lore != null &&
                lore.length > 0) {

            meta.setLore(
                    Arrays.stream(lore)
                            .map(plugin::color)
                            .toList()
            );
        }

        item.setItemMeta(meta);

        return item;
    }

    // =====================================================
    // DATA
    // =====================================================

    private void setData(
            ItemStack item,
            int slot,
            String action
    ) {

        ItemMeta meta =
                item.getItemMeta();

        if (meta == null) {

            return;
        }

        // Home slot
        meta.getPersistentDataContainer()
                .set(
                        slotKey,
                        PersistentDataType.INTEGER,
                        slot
                );

        // Action
        meta.getPersistentDataContainer()
                .set(
                        actionKey,
                        PersistentDataType.STRING,
                        action
                );

        item.setItemMeta(meta);
    }

    // =====================================================
    // MESSAGE
    // =====================================================

    private void send(
            Player player,
            String path
    ) {

        player.sendMessage(
                plugin.getLanguageManager()
                        .get(path)
        );
    }
}
