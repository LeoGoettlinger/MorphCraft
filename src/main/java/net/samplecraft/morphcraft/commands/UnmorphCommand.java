package net.samplecraft.morphcraft.commands;

import net.samplecraft.morphcraft.MorphCraft;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class UnmorphCommand implements CommandExecutor {

    private final MorphCraft plugin;

    public UnmorphCommand(MorphCraft plugin) {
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
        if (!plugin.getDisguiseService().isMorphed(player)) {
            plugin.getMessageManager().send(player, "unmorph.not-morphed");
            return true;
        }

        plugin.getMorphExecutor().unmorph(player);
        plugin.getMessageManager().send(player, "unmorph.success");
        return true;
    }
}
