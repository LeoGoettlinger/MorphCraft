package net.samplecraft.morphcraft.commands;

import net.samplecraft.morphcraft.MorphCraft;
import net.samplecraft.morphcraft.config.MorphMode;
import net.samplecraft.morphcraft.data.PlayerMorphData;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * /morph [mob]
 * RANDOM-Modus: kein Argument nötig, morpht immer in das zugewiesene Mob.
 * KILL_UNLOCK-Modus: /morph &lt;mob&gt;, erfordert vorheriges Freischalten durch Töten.
 *
 * Die eigentliche Logik lebt zentral in {@link MorphExecutor}, damit /morphmenu (GUI)
 * dieselben Regeln verwendet.
 */
public class MorphCommand implements CommandExecutor, TabCompleter {

    private final MorphCraft plugin;

    public MorphCommand(MorphCraft plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(plugin.getMessageManager().get("general.player-only"));
            return true;
        }

        MorphMode mode = plugin.getConfigManager().getMode();
        if (mode == MorphMode.KILL_UNLOCK && args.length < 1) {
            plugin.getMessageManager().send(player, "morph.usage-kill-unlock");
            return true;
        }

        String rawMob = args.length > 0 ? args[0] : null;
        String targetMob = plugin.getMorphExecutor().resolvedTargetMob(player, rawMob);
        MorphResult result = plugin.getMorphExecutor().attemptMorph(player, rawMob);

        handleResult(player, result, targetMob);
        return true;
    }

    private void handleResult(Player player, MorphResult result, String targetMob) {
        Map<String, String> placeholders = targetMob == null ? Map.of() : Map.of("mob", targetMob);
        switch (result) {
            case SUCCESS -> plugin.getMessageManager().send(player, "morph.success", placeholders);
            case PLUGIN_DISABLED -> plugin.getMessageManager().send(player, "general.plugin-disabled");
            case WRONG_WORLD -> plugin.getMessageManager().send(player, "morph.wrong-world");
            case NO_ASSIGNED_MOB -> plugin.getMessageManager().send(player, "morph.no-assigned-mob");
            case NOT_UNLOCKED -> plugin.getMessageManager().send(player, "morph.not-unlocked", placeholders);
            case MOB_DISABLED -> plugin.getMessageManager().send(player, "morph.disabled-mob", placeholders);
            case NO_PERMISSION -> plugin.getMessageManager().send(player, "morph.no-permission-mob", placeholders);
            case ON_COOLDOWN -> plugin.getMessageManager().send(player, "morph.cooldown",
                    Map.of("seconds", String.valueOf(plugin.getMorphExecutor().remainingCooldownSeconds(player))));
            case UNKNOWN_MOB -> plugin.getMessageManager().send(player, "admin.unknown-mob", placeholders);
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length != 1) {
            return List.of();
        }

        boolean bypass = sender instanceof Player p
                && plugin.getPlayerDataManager().getOrCreate(p).isAllMobsBypass();

        if (plugin.getConfigManager().getMode() == MorphMode.RANDOM && !bypass) {
            return List.of(); // RANDOM-Modus nimmt normalerweise kein Argument entgegen.
        }

        String prefix = args[0].toUpperCase(Locale.ROOT);
        List<String> enabledMobs = plugin.getConfigManager().getConfiguredMobs().stream()
                .filter(plugin.getConfigManager()::isMobEnabled)
                .toList();

        if (sender instanceof Player player && !bypass && !player.isOp() && !player.hasPermission("morphcraft.bypasskill.*")) {
            PlayerMorphData data = plugin.getPlayerDataManager().get(player.getUniqueId());
            if (data != null) {
                return enabledMobs.stream()
                        .filter(data::hasUnlocked)
                        .filter(m -> m.startsWith(prefix))
                        .collect(Collectors.toList());
            }
        }

        return enabledMobs.stream().filter(m -> m.startsWith(prefix)).collect(Collectors.toList());
    }
}
