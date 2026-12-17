package com.elyther.ehome;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class HomeGUI {

    private static final LegacyComponentSerializer LEGACY =
            LegacyComponentSerializer.legacySection();

    private final EHome plugin;
    private final HomeManager homeManager;

    public HomeGUI(EHome plugin, HomeManager homeManager) {
        this.plugin = plugin;
        this.homeManager = homeManager;
    }

    /** Main homes dialog. */
    public void open(Player player) {
        List<ActionButton> buttons = new ArrayList<>();
        List<DialogBody> body = new ArrayList<>();

        body.add(DialogBody.plainMessage(text("§bElytherSMP §8• §7Home management")));

        boolean teamHome = hasTeamHome(player);
        buttons.add(commandButton(
                teamHome ? "§9Team Home §8• §bTeleport" : "§9Team Home §8• §aCreate",
                teamHome ? "team home" : "team sethome"
        ));

        for (int slot = 1; slot <= 5; slot++) {
            if (!homeManager.canUseSlot(player, slot)) {
                body.add(DialogBody.plainMessage(text("§cHome " + slot + " §8— §cLocked")));
                continue;
            }

            boolean exists = homeManager.hasHome(player.getUniqueId(), slot);
            if (exists) {
                buttons.add(commandButton("§bHome " + slot + " §8• §fTeleport", "home " + slot));
                buttons.add(deleteButton(slot));
                body.add(DialogBody.plainMessage(text("§bHome " + slot + " §8— §aSet")));
            } else {
                buttons.add(commandButton("§aHome " + slot + " §8• §fCreate", "sethome " + slot));
                body.add(DialogBody.plainMessage(text("§bHome " + slot + " §8— §7Empty")));
            }
        }

        DialogBase base = DialogBase.builder(text("§3§lELYTHERSMP §8» §bHomes"))
                .body(body)
                .canCloseWithEscape(true)
                .build();

        Dialog dialog = Dialog.create(builder -> builder
                .empty()
                .base(base)
                .type(DialogType.multiAction(buttons, null, 2))
        );

        player.showDialog(dialog);
    }

    /** "Are you sure?" dialog shown before a home is deleted. */
    public void openDeleteConfirm(Player player, int slot) {
        DialogBase base = DialogBase.builder(text("§c§lDelete Home " + slot))
                .body(List.of(DialogBody.plainMessage(
                        text("§7Are you sure you want to delete §bHome " + slot + "§7?"))))
                .canCloseWithEscape(true)
                .build();

        // "No" runs /home with no arguments, which reopens the main dialog.
        ActionButton yes = commandButton("§cYes, delete", "delhome " + slot);
        ActionButton no = commandButton("§aCancel", "home");

        Dialog dialog = Dialog.create(builder -> builder
                .empty()
                .base(base)
                .type(DialogType.confirmation(yes, no))
        );

        player.showDialog(dialog);
    }

    private ActionButton deleteButton(int slot) {
        return ActionButton.builder(text("§cDelete " + slot))
                .width(200)
                .action(DialogAction.customClick(
                        (response, audience) -> openConfirmFor(audience, slot),
                        ClickCallback.Options.builder().build()))
                .build();
    }

    private void openConfirmFor(Audience audience, int slot) {
        if (audience instanceof Player player) {
            // Run on the main thread to be safe.
            Bukkit.getScheduler().runTask(plugin, () -> openDeleteConfirm(player, slot));
        }
    }

    private ActionButton commandButton(String label, String command) {
        return ActionButton.builder(text(label))
                .width(200)
                .action(DialogAction.commandTemplate(command))
                .build();
    }

    private Component text(String legacy) {
        return LEGACY.deserialize(legacy);
    }

    private boolean hasTeamHome(Player player) {
        try {
            Plugin eteam = Bukkit.getPluginManager().getPlugin("ETeam");
            if (eteam == null || !eteam.isEnabled()) return false;

            Method getTeamManager = eteam.getClass().getMethod("getTeamManager");
            Object manager = getTeamManager.invoke(eteam);
            if (manager == null) return false;

            Method getTeam = manager.getClass().getMethod("getTeam", UUID.class);
            Object team = getTeam.invoke(manager, player.getUniqueId());
            if (team == null) return false;

            Method hasHome = team.getClass().getMethod("hasHome");
            Object result = hasHome.invoke(team);
            return result instanceof Boolean value && value;
        } catch (Exception ignored) {
            return false;
        }
    }
}
