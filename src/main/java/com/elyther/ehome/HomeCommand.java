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

public class HomeCommand
        implements CommandExecutor, TabCompleter {

    private final EHome plugin;
    private final HomeManager homeManager;
    private final HomeGUI homeGUI;

    public HomeCommand(
            EHome plugin,
            HomeManager homeManager
    ) {
        this.plugin = plugin;
        this.homeManager = homeManager;
        this.homeGUI =
                new HomeGUI(
                        plugin,
                        homeManager
                );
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

        String name =
                command.getName().toLowerCase();

        // =====================================================
        // /HOME
        // =====================================================

        if (name.equals("home")) {

            if (!(sender instanceof Player player)) {
                sender.sendMessage(
                        "Only players can use this command."
                );
                return true;
            }

            // /home
            if (args.length == 0) {

                if (!player.hasPermission(
                        "ehome.home"
                )) {

                    send(
                            player,
                            "home.no-permission"
                    );

                    return true;
                }

                homeGUI.open(player);

                return true;
            }

            // /home 1
            if (args.length == 1) {

                int slot = parseSlot(
                        player,
                        args[0]
                );

                if (slot == -1) {
                    return true;
                }

                if (!homeManager.canUseSlot(
                        player,
                        slot
                )) {

                    send(
                            player,
                            "home.no-permission"
                    );

                    return true;
                }

                if (!homeManager.hasHome(
                        player.getUniqueId(),
                        slot
                )) {

                    send(
                            player,
                            "home.not-set"
                    );

                    return true;
                }

                homeManager.teleportToHome(
                        player,
                        slot
                );

                return true;
            }

            // /home <player> <slot>
            if (args.length == 2) {

                if (!player.hasPermission(
                        "ehome.admin"
                )) {

                    send(
                            player,
                            "home.no-permission"
                    );

                    return true;
                }

                int slot = parseSlot(
                        player,
                        args[1]
                );

                if (slot == -1) {
                    return true;
                }

                OfflinePlayer target =
                        Bukkit.getOfflinePlayer(
                                args[0]
                        );

                if (!target.hasPlayedBefore()
                        && !target.isOnline()) {

                    send(
                            player,
                            "command.player-not-found"
                    );

                    return true;
                }

                HomeManager.Home home =
                        homeManager.getHome(
                                target.getUniqueId(),
                                slot
                        );

                if (home == null) {

                    send(
                            player,
                            "command.target-home-not-set"
                    );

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

        // =====================================================
        // /SETHOME
        // =====================================================

        if (name.equals("sethome")) {

            if (!(sender instanceof Player player)) {
                return true;
            }

            if (!player.hasPermission(
                    "ehome.sethome"
            )) {

                send(
                        player,
                        "home.no-permission"
                );

                return true;
            }

            if (args.length != 1) {

                send(
                        player,
                        "command.sethome-usage"
                );

                return true;
            }

            int slot = parseSlot(
                    player,
                    args[0]
            );

            if (slot == -1) {
                return true;
            }

            if (!homeManager.canUseSlot(
                    player,
                    slot
            )) {

                send(
                        player,
                        "home.no-permission"
                );

                return true;
            }

            boolean exists =
                    homeManager.hasHome(
                            player.getUniqueId(),
                            slot
                    );

            homeManager.setHome(
                    player,
                    slot
            );

            if (exists) {

                send(
                        player,
                        "home.updated"
                );

            } else {

                send(
                        player,
                        "home.set"
                );
            }

            return true;
        }

        // =====================================================
        // /DELHOME
        // =====================================================

        if (name.equals("delhome")) {

            if (!(sender instanceof Player player)) {
                return true;
            }

            if (!player.hasPermission(
                    "ehome.delhome"
            )) {

                send(
                        player,
                        "home.no-permission"
                );

                return true;
            }

            if (args.length != 1) {

                send(
                        player,
                        "command.delhome-usage"
                );

                return true;
            }

            int slot = parseSlot(
                    player,
                    args[0]
            );

            if (slot == -1) {
                return true;
            }

            if (!homeManager.canUseSlot(
                    player,
                    slot
            )) {

                send(
                        player,
                        "home.no-permission"
                );

                return true;
            }

            if (!homeManager.hasHome(
                    player.getUniqueId(),
                    slot
            )) {

                send(
                        player,
                        "home.not-set"
                );

                return true;
            }

            homeManager.deleteHome(
                    player.getUniqueId(),
                    slot
            );

            send(
                    player,
                    "home.deleted"
            );

            return true;
        }

        return true;
    }

    // =====================================================
    // PARSE SLOT
    // =====================================================

    private int parseSlot(
            Player player,
            String text
    ) {

        int slot;

        try {
            slot = Integer.parseInt(text);
        } catch (NumberFormatException e) {

            send(
                    player,
                    "home.invalid-slot"
            );

            return -1;
        }

        if (slot < 1 || slot > 5) {

            send(
                    player,
                    "home.invalid-slot"
            );

            return -1;
        }

        return slot;
    }

    // =====================================================
    // USAGE
    // =====================================================

    private void sendUsage(Player player) {

        player.sendMessage(
                plugin.color(
                        "&8&m----------------------"
                )
        );

        player.sendMessage(
                plugin.color(
                        "&b/home &7- Open home menu"
                )
        );

        player.sendMessage(
                plugin.color(
                        "&b/home <1-5> &7- Teleport"
                )
        );

        player.sendMessage(
                plugin.color(
                        "&b/sethome <1-5> &7- Set home"
                )
        );

        player.sendMessage(
                plugin.color(
                        "&b/delhome <1-5> &7- Delete home"
                )
        );

        if (player.hasPermission(
                "ehome.admin"
        )) {

            player.sendMessage(
                    plugin.color(
                            "&c/home <player> <1-5>"
                    )
            );
        }

        player.sendMessage(
                plugin.color(
                        "&8&m----------------------"
                )
        );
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

    // =====================================================
    // TAB COMPLETE
    // =====================================================

    @Override
    public List<String> onTabComplete(
            CommandSender sender,
            Command command,
            String alias,
            String[] args
    ) {

        List<String> list =
                new ArrayList<>();

        String name =
                command.getName().toLowerCase();

        if (name.equals("home")) {

            if (args.length == 1) {

                list.add("1");
                list.add("2");
                list.add("3");
                list.add("4");
                list.add("5");

                if (sender.hasPermission(
                        "ehome.admin"
                )) {

                    for (Player player :
                            Bukkit.getOnlinePlayers()) {

                        list.add(
                                player.getName()
                        );
                    }
                }
            }

            if (args.length == 2 &&
                    sender.hasPermission(
                            "ehome.admin"
                    )) {

                list.add("1");
                list.add("2");
                list.add("3");
                list.add("4");
                list.add("5");
            }
        }

        if (name.equals("sethome")
                || name.equals("delhome")) {

            if (args.length == 1) {

                list.add("1");
                list.add("2");
                list.add("3");
                list.add("4");
                list.add("5");
            }
        }

        return list;
    }
}
