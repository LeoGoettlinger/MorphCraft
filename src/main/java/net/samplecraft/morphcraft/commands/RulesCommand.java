package net.samplecraft.morphcraft.commands;

import net.samplecraft.morphcraft.MorphCraft;

public class RulesCommand extends InfoFileCommand {

    public RulesCommand(MorphCraft plugin) {
        super(plugin, "rules.yml");
    }

    @Override
    protected boolean isEnabled() {
        return plugin.getConfigManager().isRulesCommandEnabled();
    }

    @Override
    protected String disabledMessageKey() {
        return "general.rules-disabled";
    }
}
