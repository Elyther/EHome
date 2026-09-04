package com.elyther.ehome;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public class HomeCommand implements CommandExecutor, TabCompleter {

    private final EHome plugin;
    private final HomeManager homeManager;
    private final HomeGUI homeGUI;

    public HomeCommand(EHome plugin, HomeManager homeManager) {
        this.plugin = plugin;
        this.homeManager = homeManager;
        this.homeGUI = new HomeGUI(plugin, homeManager);
    }

    public HomeGUI getHomeGUI() {
        return homeGUI;
    }

    @Override
    public boolean onCommand(
            CommandSender sender,
            Command command,
            String label,
            String[] args
    ) {

        String commandName = command.getName().toLowerCase();

        // =========================
        // /home
        // =========================
        if (commandName.equals("home")) {

            if (!(sender instanceof Player player)) {
                sender.sendMessage("Only players can use this command.");
                return true;
            }

            // /home
            // Opens GUI
            if (args.length == 0) {
                homeGUI.open(player);
                return true;
            }

            // /home 1
            if (args.length == 1) {

                int slot;

                try {
                    slot = Integer.parseInt(args[0]);
                } catch (NumberFormatException e) {
                    sendMessage(player, "messages.invalid-slot");
                    return true;
                }

                if (slot < 1 || slot > 5) {
                    sendMessage(player, "messages.invalid-slot");
                    return true;
                }

                if (!homeManager.canUseSlot(player, slot)) {
                    sendMessage(player, "messages.no-permission");
                    return true;
                }

                if (!homeManager.hasHome(player.getUniqueId(), slot)) {
                    sendMessage(player, "messages.home-not-set");
                    return true;
                }

                homeManager.teleportToHome(player, slot);
                return true;
            }

            // /home <player> <slot>
            // Admin only
            if (args.length == 2) {

                if (!player.hasPermission("ehome.admin")) {
                    sendMessage(player, "messages.no-permission");
                    return true;
                }

                String targetName = args[0];

                int slot;

                try {
                    slot = Integer.parseInt(args[1]);
                } catch (NumberFormatException e) {
                    sendMessage(player, "messages.invalid-slot");
                    return true;
                }

                if (slot < 1 || slot > 5) {
                    sendMessage(player, "messages.invalid-slot");
                    return true;
                }

                OfflinePlayer target = Bukkit.getOfflinePlayer(targetName);

                if (target.getUniqueId() == null) {
                    sendMessage(player, "messages.player-not-found");
                    return true;
                }

                HomeManager.Home home =
                        homeManager.getHome(target.getUniqueId(), slot);

                if (home == null) {
                    sendMessage(player, "messages.target-home-not-set");
                    return true;
                }

                if (Bukkit.getWorld(home.world()) == null) {
                    sendMessage(player, "messages.world-not-found");
                    return true;
                }

                homeManager.teleportToLocation(
                        player,
                        home
                );

                return true;
            }

            sendUsage(player);
            return true;
        }

        // =========================
        // /sethome <1-5>
        // =========================
        if (commandName.equals("sethome")) {

            if (!(sender instanceof Player player)) {
                sender.sendMessage("Only players can use this command.");
                return true;
            }

            if (args.length != 1) {
                sendMessage(player, "messages.sethome-usage");
                return true;
            }

            int slot;

            try {
                slot = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                sendMessage(player, "messages.invalid-slot");
                return true;
            }

            if (slot < 1 || slot > 5) {
                sendMessage(player, "messages.invalid-slot");
                return true;
            }

            if (!homeManager.canUseSlot(player, slot)) {
                sendMessage(player, "messages.no-permission");
                return true;
            }

            boolean replacing =
                    homeManager.hasHome(player.getUniqueId(), slot);

            homeManager.setHome(player, slot);

            if (replacing) {
                sendMessage(player, "messages.home-updated");
            } else {
                sendMessage(player, "messages.home-set");
            }

            return true;
        }

        // =========================
        // /delhome <1-5>
        // =========================
        if (commandName.equals("delhome")) {

            if (!(sender instanceof Player player)) {
                sender.sendMessage("Only players can use this command.");
                return true;
            }

            if (args.length != 1) {
                sendMessage(player, "messages.delhome-usage");
                return true;
            }

            int slot;

            try {
                slot = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                sendMessage(player, "messages.invalid-slot");
                return true;
            }

            if (slot < 1 || slot > 5) {
                sendMessage(player, "messages.invalid-slot");
                return true;
            }

            if (!homeManager.canUseSlot(player, slot)) {
                sendMessage(player, "messages.no-permission");
                return true;
            }

            if (!homeManager.hasHome(player.getUniqueId(), slot)) {
                sendMessage(player, "messages.home-not-set");
                return true;
            }

            homeManager.deleteHome(
                    player.getUniqueId(),
                    slot
            );

            sendMessage(player, "messages.home-deleted");

            return true;
        }

        return true;
    }

    private void sendUsage(Player player) {
        player.sendMessage(plugin.color(
                "&8&m-----------------------------"
        ));

        player.sendMessage(plugin.color(
                "&b/home &7- Open home menu"
        ));

        player.sendMessage(plugin.color(
                "&b/home <1-5> &7- Teleport to a home"
        ));

        if (player.hasPermission("ehome.admin")) {
            player.sendMessage(plugin.color(
                    "&c/home <player> <1-5> &7- Admin teleport"
            ));
        }

        player.sendMessage(plugin.color(
                "&b/sethome <1-5> &7- Set a home"
        ));

        player.sendMessage(plugin.color(
                "&b/delhome <1-5> &7- Delete a home"
        ));

        player.sendMessage(plugin.color(
                "&8&m-----------------------------"
        ));
    }

    private void sendMessage(Player player, String path) {

        String message = plugin.getConfig().getString(
                path,
                path
        );

        player.sendMessage(plugin.color(message));
    }

    // =========================
    // TAB COMPLETER
    // =========================

    @Override
    public List<String> onTabComplete(
            CommandSender sender,
            Command command,
            String alias,
            String[] args
    ) {

        List<String> result = new ArrayList<>();

        String commandName = command.getName().toLowerCase();

        if (commandName.equals("home")) {

            if (args.length == 1) {

                for (int i = 1; i <= 5; i++) {
                    result.add(String.valueOf(i));
                }

                if (sender.hasPermission("ehome.admin")) {
                    for (Player player : Bukkit.getOnlinePlayers()) {
                        result.add(player.getName());
                    }
                }
            }

            if (args.length == 2 &&
                    sender.hasPermission("ehome.admin")) {

                result.add("1");
                result.add("2");
                result.add("3");
                result.add("4");
                result.add("5");
            }
        }

        if (commandName.equals("sethome") ||
                commandName.equals("delhome")) {

            if (args.length == 1) {
                result.add("1");
                result.add("2");
                result.add("3");
                result.add("4");
                result.add("5");
            }
        }

        return result;
    }
}
