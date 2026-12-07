package net.samplecraft.morphcraft.integration;

import net.luckperms.api.LuckPerms;
import net.samplecraft.morphcraft.MorphCraft;
import org.bukkit.Bukkit;
import org.bukkit.plugin.RegisteredServiceProvider;

/**
 * Erkennt, ob LuckPerms auf dem Server installiert ist.
 *
 * WICHTIG zum Verständnis: MorphCraft prüft sämtliche Rechte ausschließlich über die normale
 * Bukkit-Permission-API (player.hasPermission(...)), die von JEDEM Permission-Plugin (LuckPerms,
 * PermissionsEx, GroupManager, ...) transparent unterstützt wird - dafür ist keine LuckPerms-
 * spezifische Sonderbehandlung nötig. Diese Klasse dient daher "nur" dazu:
 *   1. beim Start freundlich zu bestätigen, dass LuckPerms erkannt wurde (Logging),
 *   2. bei Bedarf Zugriff auf die LuckPerms-API bereitzustellen, falls künftige Features
 *      (z. B. Kontext-abhängige Rechte) das brauchen.
 */
public class LuckPermsHook {

    private final MorphCraft plugin;
    private LuckPerms api;

    public LuckPermsHook(MorphCraft plugin) {
        this.plugin = plugin;
    }

    public void detect() {
        RegisteredServiceProvider<LuckPerms> provider = Bukkit.getServicesManager().getRegistration(LuckPerms.class);
        if (provider == null) {
            plugin.getLogger().info("LuckPerms nicht gefunden - Standard-Bukkit-Permissions "
                    + "(plugin.yml-Defaults/ops.txt bzw. ein anderes Permission-Plugin) werden verwendet. "
                    + "Alle morphcraft.*-Rechte funktionieren unabhängig davon normal.");
            return;
        }

        this.api = provider.getProvider();
        plugin.getLogger().info("LuckPerms erkannt (Version " + api.getPluginMetadata().getVersion()
                + ") - MorphCraft-Permissions (morphcraft.*) können darüber verwaltet werden.");
    }

    public boolean isPresent() {
        return api != null;
    }

    public LuckPerms getApi() {
        return api;
    }
}
