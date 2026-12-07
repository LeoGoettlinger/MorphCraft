package net.samplecraft.morphcraft.commands;

import net.samplecraft.morphcraft.MorphCraft;
import net.samplecraft.morphcraft.gui.MorphMenuGUI;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class MorphMenuCommand implements CommandExecutor {

    private final MorphCraft plugin;

    public MorphMenuCommand(MorphCraft plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(plugin.getMessageManager().get("general.player-only"));
            return true;
        }
        if (!plugin.getConfigManager().isPluginEnabled()) {
            plugin.getMessageManager().send(player, "general.plugin-disabled");
            return true;
        }

        MorphMenuGUI gui = new MorphMenuGUI(plugin, player, 0);
        player.openInventory(gui.getInventory());
        return true;
    }
}
