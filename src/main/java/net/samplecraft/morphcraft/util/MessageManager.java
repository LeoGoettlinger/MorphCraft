package net.samplecraft.morphcraft.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.samplecraft.morphcraft.MorphCraft;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.logging.Level;

/**
 * Lädt messages_&lt;lang&gt;.yml (Standard: de/en, gesteuert über config.yml: general.language)
 * und rendert die Texte via MiniMessage (Adventure), inkl. einfachem %platzhalter%-Ersatz.
 */
public class MessageManager {

    private final MorphCraft plugin;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();
    private YamlConfiguration messages;
    private String prefix = "";

    public MessageManager(MorphCraft plugin) {
        this.plugin = plugin;
    }

    public void load() {
        String language = plugin.getConfigManager().getLanguage();
        String fileName = "messages_" + language + ".yml";
        File file = new File(plugin.getDataFolder(), fileName);

        if (!file.exists()) {
            try {
                plugin.saveResource(fileName, false);
            } catch (IllegalArgumentException ex) {
                plugin.getLogger().warning("Keine gebündelte " + fileName
                        + " gefunden, verwende messages_en.yml als Fallback.");
                fileName = "messages_en.yml";
                file = new File(plugin.getDataFolder(), fileName);
                if (!file.exists()) {
                    plugin.saveResource(fileName, false);
                }
            }
        }

        messages = YamlConfiguration.loadConfiguration(file);

        // Neu hinzugekommene Keys aus der gebündelten Default-Datei ergänzen (nicht überschreiben),
        // damit Updates keine bestehenden Anpassungen des Server-Admins verlieren.
        try (InputStream defaultStream = plugin.getResource(fileName)) {
            if (defaultStream != null) {
                YamlConfiguration defaults = YamlConfiguration.loadConfiguration(
                        new InputStreamReader(defaultStream, StandardCharsets.UTF_8));
                messages.setDefaults(defaults);
            }
        } catch (IOException ex) {
            plugin.getLogger().log(Level.WARNING, "Konnte Standard-Nachrichten nicht laden.", ex);
        }

        // Prefix kommt zentral aus config.yml (general.prefix), nicht mehr aus der Sprachdatei -
        // so bleibt er unabhängig von der gewählten Sprache konsistent.
        this.prefix = plugin.getConfigManager().getPrefix();
    }

    public Component get(String path, Map<String, String> placeholders) {
        return render(rawWithPrefix(path, placeholders));
    }

    public Component get(String path) {
        return get(path, Map.of());
    }

    /** Wie get(), aber ohne Prefix - z. B. für kurze Actionbar-Texte. */
    public Component getPlain(String path, Map<String, String> placeholders) {
        String raw = messages.getString(path, "Fehlender Text: " + path);
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            raw = raw.replace("%" + entry.getKey() + "%", entry.getValue());
        }
        return miniMessage.deserialize(raw);
    }

    private String rawWithPrefix(String path, Map<String, String> placeholders) {
        String raw = messages.getString(path, "<red>Fehlender Text: " + path + "</red>");
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            raw = raw.replace("%" + entry.getKey() + "%", entry.getValue());
        }
        return prefix + raw;
    }

    private Component render(String text) {
        return miniMessage.deserialize(text);
    }

    public void send(CommandSender sender, String path, Map<String, String> placeholders) {
        sender.sendMessage(get(path, placeholders));
    }

    public void send(CommandSender sender, String path) {
        send(sender, path, Map.of());
    }

    /** Sendet eine kurze Actionbar-Nachricht (nur für Player sinnvoll, Konsole wird ignoriert). */
    public void sendActionBar(org.bukkit.entity.Player player, String path, Map<String, String> placeholders) {
        if (!messages.contains(path)) {
            return;
        }
        player.sendActionBar(getPlain(path, placeholders));
    }
}
