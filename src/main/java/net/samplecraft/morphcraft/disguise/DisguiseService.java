package net.samplecraft.morphcraft.disguise;

import me.libraryaddict.disguise.DisguiseAPI;
import me.libraryaddict.disguise.disguisetypes.DisguiseType;
import me.libraryaddict.disguise.disguisetypes.MobDisguise;
import net.samplecraft.morphcraft.MorphCraft;
import net.samplecraft.morphcraft.config.ConfigManager;
import org.bukkit.entity.Player;

import java.util.Locale;
import java.util.Optional;

/**
 * Kapselt sämtliche Interaktion mit der LibsDisguises-API.
 *
 * MorphCraft manipuliert selbst KEINE Packets. Die eigentliche "Verwandlung"
 * (gefälschte Metadata-/Spawn-Packets an andere Spieler, sodass deren Vanilla-Client
 * den verkleideten Spieler als Mob rendert) übernimmt vollständig LibsDisguises
 * zusammen mit PacketEvents im Hintergrund. Das reale Player-Entity, die Hitbox
 * (sofern modify-bounding-box=false) und sämtliche Server-Logik bleiben unverändert
 * ein normaler Spieler.
 */
public class DisguiseService {

    private final ConfigManager configManager;
    private final NameTagService nameTagService = new NameTagService();

    public DisguiseService(MorphCraft plugin) {
        this.configManager = plugin.getConfigManager();
    }

    /**
     * Prüft, ob der übergebene Name einem gültigen, morph-fähigen LibsDisguises-DisguiseType
     * entspricht (also einem echten Mob und nicht z. B. einem Boot oder Item-Display).
     */
    public Optional<DisguiseType> resolveType(String mob) {
        if (mob == null || mob.isBlank()) {
            return Optional.empty();
        }
        try {
            DisguiseType type = DisguiseType.valueOf(mob.trim().toUpperCase(Locale.ROOT));
            if (!type.isMob()) {
                return Optional.empty();
            }
            return Optional.of(type);
        } catch (IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    public boolean morph(Player player, String mob) {
        Optional<DisguiseType> typeOpt = resolveType(mob);
        if (typeOpt.isEmpty()) {
            return false;
        }

        // Vorherige Verkleidung sauber entfernen, bevor eine neue gesetzt wird.
        if (DisguiseAPI.isDisguised(player)) {
            DisguiseAPI.undisguiseToAll(player);
        }

        MobDisguise disguise = new MobDisguise(typeOpt.get());
        disguise.setReplaceSounds(configManager.isReplaceSounds());
        disguise.setViewSelfDisguise(configManager.isViewSelfDisguise());
        disguise.setModifyBoundingBox(configManager.isModifyBoundingBox());
        disguise.setScalePlayerToDisguise(configManager.isScaleToMobSize());
        // Das eigentliche "Reset bei Tod" steuert MorphCraft selbst über
        // general.unmorph-on-death (siehe PlayerDeathListener), daher hier
        // immer true, damit LibsDisguises uns nicht vorzeitig dazwischenfunkt.
        disguise.setKeepDisguiseOnPlayerDeath(true);

        DisguiseAPI.disguiseToAll(player, disguise);
        if (configManager.isHideNametag()) {
            nameTagService.hide(player);
        }
        return true;
    }

    public void unmorph(Player player) {
        if (DisguiseAPI.isDisguised(player)) {
            DisguiseAPI.undisguiseToAll(player);
        }
        nameTagService.restore(player);
    }

    public boolean isMorphed(Player player) {
        return DisguiseAPI.isDisguised(player);
    }

    /**
     * Liefert den DisguiseType, in den der Spieler aktuell verwandelt ist, sofern vorhanden.
     */
    public Optional<DisguiseType> getCurrentType(Player player) {
        if (!DisguiseAPI.isDisguised(player)) {
            return Optional.empty();
        }
        var disguise = DisguiseAPI.getDisguise(player);
        if (disguise == null) {
            return Optional.empty();
        }
        return Optional.of(disguise.getType());
    }
}
