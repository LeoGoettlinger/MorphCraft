package net.samplecraft.morphcraft.commands;

import net.samplecraft.morphcraft.MorphCraft;
import net.samplecraft.morphcraft.config.MorphMode;
import net.samplecraft.morphcraft.data.PlayerMorphData;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * /morphadmin reload | save | setmode &lt;RANDOM|KILL_UNLOCK&gt; | give &lt;Spieler&gt; &lt;Mob&gt;
 *            | reroll &lt;Spieler&gt; | reset &lt;Spieler&gt;
 */
public class MorphAdminCommand implements CommandExecutor, TabCompleter {

    private static final List<String> SUBCOMMANDS = List.of("reload", "save", "setmode", "give", "reroll", "reset", "allmobs");

    private final MorphCraft plugin;

    public MorphAdminCommand(MorphCraft plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("morphcraft.admin")) {
            plugin.getMessageManager().send(sender, "admin.no-permission");
            return true;
        }
        if (args.length < 1) {
            sender.sendMessage("§cNutzung: /morphadmin reload|save|setmode|give|reroll|reset|allmobs");
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "reload" -> handleReload(sender);
            case "save" -> handleSave(sender);
            case "setmode" -> handleSetMode(sender, args);
            case "give" -> handleGive(sender, args);
            case "reroll" -> handleReroll(sender, args);
            case "reset" -> handleReset(sender, args);
            case "allmobs" -> handleAllMobs(sender, args);
            default -> sender.sendMessage("§cUnbekanntes Sub-Kommando: " + args[0]);
        }
        return true;
    }

    private void handleReload(CommandSender sender) {
        plugin.getConfigManager().load();
        plugin.getMessageManager().load();
        // Player state is already live in memory; reloading the YAML here could discard recent
        // changes that have not reached the asynchronous autosave queue yet.
        plugin.getMessageManager().send(sender, "admin.reloaded");
    }

    private void handleSave(CommandSender sender) {
        plugin.getPlayerDataManager().saveBlocking();
        plugin.getMessageManager().send(sender, "admin.saved");
    }

    private void handleSetMode(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage("§cNutzung: /morphadmin setmode <RANDOM|KILL_UNLOCK>");
            return;
        }
        try {
            MorphMode newMode = MorphMode.valueOf(args[1].toUpperCase(Locale.ROOT));
            plugin.getConfigManager().setMode(newMode);
            plugin.getMessageManager().send(sender, "admin.mode-set", Map.of("mode", newMode.name()));
        } catch (IllegalArgumentException ex) {
            sender.sendMessage("§cUngültiger Modus. Erlaubt: RANDOM, KILL_UNLOCK");
        }
    }

    private void handleGive(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage("§cNutzung: /morphadmin give <Spieler> <Mob>");
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            plugin.getMessageManager().send(sender, "admin.player-not-found", Map.of("player", args[1]));
            return;
        }
        String mob = args[2].toUpperCase(Locale.ROOT);
        if (!plugin.getConfigManager().isMobEnabled(mob)) {
            plugin.getMessageManager().send(sender, "admin.unknown-mob", Map.of("mob", mob));
            return;
        }
        plugin.getPlayerDataManager().unlockMob(target.getUniqueId(), mob);
        plugin.getMessageManager().send(sender, "admin.given", Map.of("player", target.getName(), "mob", mob));
    }

    private void handleReroll(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage("§cNutzung: /morphadmin reroll <Spieler>");
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            plugin.getMessageManager().send(sender, "admin.player-not-found", Map.of("player", args[1]));
            return;
        }
        PlayerMorphData data = plugin.getPlayerDataManager().getOrCreate(target);
        plugin.getPlayerDataManager().assignRandomMob(data);
        String newMob = data.getAssignedMob() == null ? "-" : data.getAssignedMob();
        plugin.getMessageManager().send(sender, "admin.rerolled", Map.of("player", target.getName(), "mob", newMob));
    }

    private void handleReset(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage("§cNutzung: /morphadmin reset <Spieler>");
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            plugin.getMessageManager().send(sender, "admin.player-not-found", Map.of("player", args[1]));
            return;
        }
        if (plugin.getDisguiseService().isMorphed(target)) {
            plugin.getDisguiseService().unmorph(target);
            plugin.getAbilityManager().removePassive(target);
        }
        plugin.getPlayerDataManager().reset(target.getUniqueId());
        plugin.getMessageManager().send(sender, "admin.reset", Map.of("player", target.getName()));
    }

    /**
     * /morphadmin allmobs [Spieler] - eigene Permission (morphcraft.admin.allmobs), bewusst
     * getrennt von morphcraft.admin, da das hier deutlich mehr freischaltet als reload/save/....
     * Schaltet für den Zielspieler ALLE Mobs frei, unabhängig vom aktuellen Server-Modus, bis es
     * erneut aufgerufen wird - danach gilt wieder exakt der vorherige Freischalt-/Zuweisungsstand
     * (der wird durch den Bypass nie verändert, nur währenddessen ignoriert).
     */
    private void handleAllMobs(CommandSender sender, String[] args) {
        if (!sender.hasPermission("morphcraft.admin.allmobs")) {
            plugin.getMessageManager().send(sender, "admin.no-permission");
            return;
        }

        Player target = resolveAllMobsTarget(sender, args);
        if (target == null) {
            return;
        }

        PlayerMorphData data = plugin.getPlayerDataManager().getOrCreate(target);
        boolean newState = !data.isAllMobsBypass();
        data.setAllMobsBypass(newState);

        String senderKey = newState ? "admin.allmobs-enabled" : "admin.allmobs-disabled";
        plugin.getMessageManager().send(sender, senderKey, Map.of("player", target.getName()));

        if (!target.equals(sender)) {
            String targetKey = newState ? "admin.allmobs-enabled-target" : "admin.allmobs-disabled-target";
            plugin.getMessageManager().send(target, targetKey);
        }

        if (!newState) {
            plugin.getMorphExecutor().revertIfNoLongerLegitimate(target);
        }
    }

    private Player resolveAllMobsTarget(CommandSender sender, String[] args) {
        if (args.length >= 2) {
            Player target = Bukkit.getPlayerExact(args[1]);
            if (target == null) {
                plugin.getMessageManager().send(sender, "admin.player-not-found", Map.of("player", args[1]));
            }
            return target;
        }
        if (sender instanceof Player self) {
            return self;
        }
        sender.sendMessage("§cNutzung: /morphadmin allmobs <Spieler> (auf der Konsole ist der Spielername Pflicht)");
        return null;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("morphcraft.admin")) {
            return List.of();
        }
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            return SUBCOMMANDS.stream().filter(s -> s.startsWith(prefix)).collect(Collectors.toList());
        }
        if (args.length == 2) {
            return switch (args[0].toLowerCase(Locale.ROOT)) {
                case "setmode" -> Stream.of(MorphMode.values()).map(Enum::name)
                        .filter(m -> m.startsWith(args[1].toUpperCase(Locale.ROOT)))
                        .collect(Collectors.toList());
                case "give", "reroll", "reset", "allmobs" -> Bukkit.getOnlinePlayers().stream()
                        .map(Player::getName)
                        .filter(n -> n.toLowerCase(Locale.ROOT).startsWith(args[1].toLowerCase(Locale.ROOT)))
                        .collect(Collectors.toList());
                default -> List.of();
            };
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("give")) {
            String prefix = args[2].toUpperCase(Locale.ROOT);
            return plugin.getConfigManager().getConfiguredMobs().stream()
                    .filter(plugin.getConfigManager()::isMobEnabled)
                    .filter(m -> m.startsWith(prefix))
                    .collect(Collectors.toList());
        }
        return List.of();
    }
}
