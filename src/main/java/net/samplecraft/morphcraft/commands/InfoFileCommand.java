package net.samplecraft.morphcraft.commands;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.samplecraft.morphcraft.MorphCraft;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.List;

/**
 * Gemeinsame Basis für /readme (alias /tutorial) und /rules (alias /regeln): liest eine Liste
 * MiniMessage-formatierter Zeilen aus einer YAML-Datei im Plugin-Datenordner und schickt sie
 * zeilenweise an den Aufrufer. Beide Befehle sind unabhängig voneinander per config.yml
 * (commands.readme-enabled / commands.rules-enabled) abschaltbar.
 */
public abstract class InfoFileCommand implements CommandExecutor {

    protected final MorphCraft plugin;
    private final String fileName;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();

    protected InfoFileCommand(MorphCraft plugin, String fileName) {
        this.plugin = plugin;
        this.fileName = fileName;
    }

    protected abstract boolean isEnabled();

    protected abstract String disabledMessageKey();

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!isEnabled()) {
            plugin.getMessageManager().send(sender, disabledMessageKey());
            return true;
        }

        File file = new File(plugin.getDataFolder(), fileName);
        if (!file.exists()) {
            try {
                plugin.saveResource(fileName, false);
            } catch (IllegalArgumentException ignored) {
                // Keine gebündelte Vorlage vorhanden - unten wird "leer" sauber abgefangen.
            }
        }

        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        List<String> lines = yaml.getStringList("lines");
        if (lines.isEmpty()) {
            sender.sendMessage(miniMessage.deserialize(
                    "<red>" + fileName + " ist leer oder konnte nicht geladen werden.</red>"));
            return true;
        }

        for (String line : lines) {
            sender.sendMessage(miniMessage.deserialize(line));
        }
        return true;
    }
}
