package dev.anonymity;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** {@code /sirius}: toggles the Sirius disguise. Only the configured players may use it. */
final class SiriusCommand implements CommandExecutor {

    private final SiriusManager manager;

    SiriusCommand(SiriusManager manager) {
        this.manager = manager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player) || !manager.isAllowed(player)) {
            // Look like an unknown command to anyone else.
            sender.sendMessage(Component.text("Unknown or incomplete command.", NamedTextColor.RED));
            return true;
        }
        manager.toggle(player);
        return true;
    }
}
