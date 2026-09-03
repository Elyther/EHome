package com.elyther.ehome;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class TeleportListener implements Listener {

    private final TeleportManager teleportManager;

    public TeleportListener(TeleportManager teleportManager) {
        this.teleportManager = teleportManager;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerMove(PlayerMoveEvent event) {

        if (!teleportManager.isTeleporting(event.getPlayer())) {
            return;
        }

        /*
         * TeleportManager özü dəqiq movement yoxlaması edir.
         * Listener yalnız hərəkət event-i gələndə yoxlamanı işə salır.
         */

        if (event.getFrom().getWorld() == null
                || event.getTo().getWorld() == null) {
            teleportManager.cancelTeleport(
                    event.getPlayer(),
                    true
            );
            return;
        }

        boolean moved =
                event.getFrom().getX() != event.getTo().getX()
                        || event.getFrom().getY() != event.getTo().getY()
                        || event.getFrom().getZ() != event.getTo().getZ();

        if (moved) {

            teleportManager.cancelTeleport(
                    event.getPlayer(),
                    true
            );
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {

        teleportManager.cancelTeleport(
                event.getPlayer(),
                false
        );
    }
}
