package net.samplecraft.morphcraft.commands;

import net.samplecraft.morphcraft.MorphCraft;

public class ReadmeCommand extends InfoFileCommand {

    public ReadmeCommand(MorphCraft plugin) {
        super(plugin, "tutorial.yml");
    }

    @Override
    protected boolean isEnabled() {
        return plugin.getConfigManager().isReadmeCommandEnabled();
    }

    @Override
    protected String disabledMessageKey() {
        return "general.readme-disabled";
    }
}
