package com.elyther.ehome;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.NamespacedKey;

import java.util.Arrays;

public class HomeGUI implements Listener {

    private final EHome plugin;
    private final HomeManager homeManager;

    private final NamespacedKey slotKey;
    private final NamespacedKey actionKey;

    private static final int[] BED_SLOTS = {
            13, 14, 15, 16, 17
    };

    private static final int[] DYE_SLOTS = {
            22, 23, 24, 25, 26
    };

    public HomeGUI(EHome plugin, HomeManager homeManager) {
        this.plugin = plugin;
        this.homeManager = homeManager;

        this.slotKey = new NamespacedKey(plugin, "home-slot");
        this.actionKey = new NamespacedKey(plugin, "home-action");
    }

    // =========================
    // OPEN GUI
    // =========================

    public void open(Player player) {

        Inventory inventory = Bukkit.createInventory(
                null,
                36,
                plugin.color("&8Your Homes")
        );

        // Decorative glass
        ItemStack glass = createItem(
                Material.GRAY_STAINED_GLASS_PANE,
                "&7",
                null
        );

        for (int i = 0; i < 36; i++) {
            inventory.setItem(i, glass);
        }

        // Five home slots
        for (int slot = 1; slot <= 5; slot++) {

            int bedSlot = BED_SLOTS[slot - 1];
            int dyeSlot = DYE_SLOTS[slot - 1];

            boolean allowed =
                    homeManager.canUseSlot(player, slot);

            boolean hasHome =
                    homeManager.hasHome(
                            player.getUniqueId(),
                            slot
                    );

            // =========================
            // BED
            // =========================

            Material bedMaterial;

            if (!allowed) {
                bedMaterial = Material.RED_BED;
            } else if (hasHome) {
                bedMaterial = Material.BLUE_BED;
            } else {
                bedMaterial = Material.GRAY_BED;
            }

            String bedName;

            if (!allowed) {
                bedName = "&cHome " + slot + " &8- &cLocked";
            } else if (hasHome) {
                bedName = "&9Home " + slot + " &8- &bSet";
            } else {
                bedName = "&7Home " + slot + " &8- &fEmpty";
            }

            ItemStack bed = createItem(
                    bedMaterial,
                    bedName,
                    hasHome
                            ? "&7Click to teleport."
                            : allowed
                            ? "&7Use &f/sethome " + slot
                            : "&cYou don't have permission."
            );

            setSlotData(
                    bed,
                    slot,
                    "teleport"
            );

            inventory.setItem(bedSlot, bed);

            // =========================
            // DYE
            // =========================

            Material dyeMaterial;

            if (!allowed) {
                dyeMaterial = Material.RED_DYE;
            } else if (hasHome) {
                dyeMaterial = Material.BLUE_DYE;
            } else {
                dyeMaterial = Material.GRAY_DYE;
            }

            String dyeName;

            if (hasHome) {
                dyeName = "&bDelete Home " + slot;
            } else {
                dyeName = "&7Home " + slot + " is empty";
            }

            ItemStack dye = createItem(
                    dyeMaterial,
                    dyeName,
                    hasHome
                            ? "&cClick to delete this home."
                            : "&7Nothing to delete."
            );

            setSlotData(
                    dye,
                    slot,
                    "delete"
            );

            inventory.setItem(dyeSlot, dye);
        }

        // Center decorative items
        inventory.setItem(
                4,
                createItem(
                        Material.COMPASS,
                        "&bYour Homes",
                        "&7Select a home below."
                )
        );

        player.openInventory(inventory);
    }

    // =========================
    // INVENTORY CLICK
    // =========================

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        if (!event.getView().getTitle()
                .equals(plugin.color("&8Your Homes"))) {
            return;
        }

        event.setCancelled(true);

        ItemStack item = event.getCurrentItem();

        if (item == null ||
                item.getType() == Material.AIR) {
            return;
        }

        ItemMeta meta = item.getItemMeta();

        if (meta == null) {
            return;
        }

        Integer slot = meta.getPersistentDataContainer()
                .get(
                        slotKey,
                        PersistentDataType.INTEGER
                );

        String action = meta.getPersistentDataContainer()
                .get(
                        actionKey,
                        PersistentDataType.STRING
                );

        if (slot == null || action == null) {
            return;
        }

        // =========================
        // TELEPORT
        // =========================

        if (action.equals("teleport")) {

            if (!homeManager.canUseSlot(player, slot)) {
                sendMessage(
                        player,
                        "messages.no-permission"
                );
                return;
            }

            if (!homeManager.hasHome(
                    player.getUniqueId(),
                    slot
            )) {

                sendMessage(
                        player,
                        "messages.home-not-set"
                );

                return;
            }

            player.closeInventory();

            homeManager.teleportToHome(
                    player,
                    slot
            );

            return;
        }

        // =========================
        // DELETE
        // =========================

        if (action.equals("delete")) {

            if (!homeManager.canUseSlot(player, slot)) {
                sendMessage(
                        player,
                        "messages.no-permission"
                );
                return;
            }

            if (!homeManager.hasHome(
                    player.getUniqueId(),
                    slot
            )) {
                return;
            }

            homeManager.deleteHome(
                    player.getUniqueId(),
                    slot
            );

            sendMessage(
                    player,
                    "messages.home-deleted"
            );

            // Refresh GUI
            open(player);
        }
    }

    // =========================
    // CREATE ITEM
    // =========================

    private ItemStack createItem(
            Material material,
            String name,
            String... lore
    ) {

        ItemStack item = new ItemStack(material);

        ItemMeta meta = item.getItemMeta();

        if (meta == null) {
            return item;
        }

        meta.setDisplayName(
                plugin.color(name)
        );

        if (lore != null && lore.length > 0) {

            String[] coloredLore =
                    Arrays.stream(lore)
                            .map(plugin::color)
                            .toArray(String[]::new);

            meta.setLore(
                    Arrays.asList(coloredLore)
            );
        }

        item.setItemMeta(meta);

        return item;
    }

    // =========================
    // STORE SLOT/ACTION
    // =========================

    private void setSlotData(
            ItemStack item,
            int slot,
            String action
    ) {

        ItemMeta meta = item.getItemMeta();

        if (meta == null) {
            return;
        }

        meta.getPersistentDataContainer().set(
                slotKey,
                PersistentDataType.INTEGER,
                slot
        );

        meta.getPersistentDataContainer().set(
                actionKey,
                PersistentDataType.STRING,
                action
        );

        item.setItemMeta(meta);
    }

    private void sendMessage(
            Player player,
            String path
    ) {

        String message = plugin.getConfig().getString(
                path,
                path
        );

        player.sendMessage(
                plugin.color(message)
        );
    }
}
