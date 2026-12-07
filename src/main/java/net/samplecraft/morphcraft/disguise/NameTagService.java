package net.samplecraft.morphcraft.disguise;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Blendet das Namensschild (den Gamertag über dem Kopf) eines verkleideten Spielers aus, indem
 * er in ein eigenes Scoreboard-Team mit NAME_TAG_VISIBILITY=NEVER verschoben wird. Ein zuvor
 * bestehendes Team-Mitgliedschaft (z. B. durch ein Fraktions-Plugin) wird gemerkt und beim
 * Entmorphen wiederhergestellt.
 *
 * Hinweis: Nutzt bewusst reines Vanilla-Scoreboard-API statt LibsDisguises-Internas, damit das
 * unabhängig von der genauen LibsDisguises-Version zuverlässig funktioniert.
 */
public class NameTagService {

    private static final String HIDE_TEAM_NAME = "morphcraft_hide";

    private final Map<UUID, String> previousTeam = new ConcurrentHashMap<>();

    public void hide(Player player) {
        Scoreboard scoreboard = Bukkit.getScoreboardManager() == null
                ? null
                : Bukkit.getScoreboardManager().getMainScoreboard();
        if (scoreboard == null) {
            return;
        }

        Team hideTeam = scoreboard.getTeam(HIDE_TEAM_NAME);
        if (hideTeam == null) {
            hideTeam = scoreboard.registerNewTeam(HIDE_TEAM_NAME);
            hideTeam.setOption(Team.Option.NAME_TAG_VISIBILITY, Team.OptionStatus.NEVER);
        }

        Team currentTeam = scoreboard.getEntryTeam(player.getName());
        if (currentTeam != null && !currentTeam.getName().equals(HIDE_TEAM_NAME)) {
            previousTeam.put(player.getUniqueId(), currentTeam.getName());
            currentTeam.removeEntry(player.getName());
        }

        if (!hideTeam.hasEntry(player.getName())) {
            hideTeam.addEntry(player.getName());
        }
    }

    public void restore(Player player) {
        Scoreboard scoreboard = Bukkit.getScoreboardManager() == null
                ? null
                : Bukkit.getScoreboardManager().getMainScoreboard();
        if (scoreboard == null) {
            return;
        }

        Team hideTeam = scoreboard.getTeam(HIDE_TEAM_NAME);
        if (hideTeam != null) {
            hideTeam.removeEntry(player.getName());
        }

        String previous = previousTeam.remove(player.getUniqueId());
        if (previous != null) {
            Team team = scoreboard.getTeam(previous);
            if (team != null) {
                team.addEntry(player.getName());
            }
        }
    }
}
