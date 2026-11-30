package com.grimidk.formicempire.classes.interfaces.game;

import com.grimidk.formicempire.classes.constants.unlocks.Synergy;
import com.grimidk.formicempire.classes.constants.unlocks.Upgrade;
import com.grimidk.formicempire.classes.infrasctructure.i18n.LanguageStrings;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameUnlocks;
import com.grimidk.formicempire.classes.interfaces.HelpPanel;

import java.util.HashMap;
import java.util.Map;

public final class TriggerTutorialCatalog {

    public enum HudTarget {
        VIEWPORT,
        COLONY_PANEL,
        WORLD_PANEL,
        ALERT_PANEL,
        MINIMAP_PANEL,
        CONTROL_BAR,
        MENU_BUTTON
    }

    public enum ActionTarget {
        NONE,
        ROLES_WORKER,
        ROLES_SOLDIER,
        ROLES_MAJOR,
        ROLES_PRINCESS,
        ROLES_QUEEN,
        HATCH_RATES,
        RESEARCH,
        BUILD,
        ASSIMILATION,
        SYNERGY,
        ABILITIES,
        HUNTS,
        DYNASTY,
        TRADE,
        DIPLOMACY,
        WARS,
        WORLD_MAP
    }

    public record GuideSpec(
            HudTarget hudTarget,
            ActionTarget actionTarget,
            int helpTabIndex,
            String hotkeyText,
            String actionLabelKey,
            boolean majorPillar) {
    }

    private static final GuideSpec DEFAULT_SPEC = new GuideSpec(
            HudTarget.MENU_BUTTON,
            ActionTarget.NONE,
            HelpPanel.TAB_EMPIRE,
            "",
            null,
            false);

    private static final GuideSpec SYNERGY_SPEC = new GuideSpec(
            HudTarget.MENU_BUTTON,
            ActionTarget.SYNERGY,
            HelpPanel.TAB_SYNERGIES,
            "O",
            LanguageStrings.MENU_SYNERGY,
            false);

    private static final Map<Upgrade, GuideSpec> BY_UPGRADE = new HashMap<>();

    static {
        GuideSpec workerRole = new GuideSpec(
                HudTarget.COLONY_PANEL, ActionTarget.ROLES_WORKER, HelpPanel.TAB_ANT_ROLES, "Q", LanguageStrings.MENU_ROLES, true);
        GuideSpec soldierRole = new GuideSpec(
                HudTarget.COLONY_PANEL, ActionTarget.ROLES_SOLDIER, HelpPanel.TAB_ANT_ROLES, "W", LanguageStrings.MENU_ROLES, false);
        GuideSpec majorRole = new GuideSpec(
                HudTarget.COLONY_PANEL, ActionTarget.ROLES_MAJOR, HelpPanel.TAB_ANT_ROLES, "E", LanguageStrings.MENU_ROLES, false);
        GuideSpec princessRole = new GuideSpec(
                HudTarget.COLONY_PANEL, ActionTarget.ROLES_PRINCESS, HelpPanel.TAB_ANT_ROLES, "R", LanguageStrings.MENU_ROLES, false);
        GuideSpec queenRole = new GuideSpec(
                HudTarget.COLONY_PANEL, ActionTarget.ROLES_QUEEN, HelpPanel.TAB_ANT_ROLES, "T", LanguageStrings.MENU_ROLES, true);
        GuideSpec abilitiesSpec = new GuideSpec(
                HudTarget.COLONY_PANEL, ActionTarget.ABILITIES, HelpPanel.TAB_EMPIRE, "C", LanguageStrings.MENU_ABILITIES, true);
        GuideSpec dynastySpec = new GuideSpec(
                HudTarget.MENU_BUTTON, ActionTarget.DYNASTY, HelpPanel.TAB_EMPIRE, "A", LanguageStrings.MENU_DYNASTY, true);
        GuideSpec tradeSpec = new GuideSpec(
                HudTarget.MENU_BUTTON, ActionTarget.TRADE, HelpPanel.TAB_EMPIRE, "S", LanguageStrings.MENU_TRADE, true);
        GuideSpec diplomacySpec = new GuideSpec(
                HudTarget.MENU_BUTTON, ActionTarget.DIPLOMACY, HelpPanel.TAB_EMPIRE, "D", LanguageStrings.MENU_DIPLOMACY, false);
        GuideSpec huntsSpec = new GuideSpec(
                HudTarget.MENU_BUTTON, ActionTarget.HUNTS, HelpPanel.TAB_BUGS, "H", LanguageStrings.MENU_CRITTER_MANAGEMENT, true);
        GuideSpec worldMapSpec = new GuideSpec(
                HudTarget.MINIMAP_PANEL, ActionTarget.WORLD_MAP, HelpPanel.TAB_EMPIRE, "M", LanguageStrings.MENU_WORLD_MAP, false);

        BY_UPGRADE.put(GameUnlocks.ROLE_RESEARCHER, queenRole);
        BY_UPGRADE.put(GameUnlocks.ROLE_GRAVER, workerRole);
        BY_UPGRADE.put(GameUnlocks.ROLE_SCOUT, new GuideSpec(
                HudTarget.MENU_BUTTON, ActionTarget.ROLES_WORKER, HelpPanel.TAB_BUGS, "Q / H", LanguageStrings.MENU_ROLES, true));
        BY_UPGRADE.put(GameUnlocks.ROLE_HUNTER, soldierRole);
        BY_UPGRADE.put(GameUnlocks.ROLE_WARRIOR, soldierRole);
        BY_UPGRADE.put(GameUnlocks.ROLE_MILITIA, soldierRole);
        BY_UPGRADE.put(GameUnlocks.ROLE_MINER, soldierRole);
        BY_UPGRADE.put(GameUnlocks.ROLE_POLICE, new GuideSpec(
                HudTarget.COLONY_PANEL, ActionTarget.ROLES_SOLDIER, HelpPanel.TAB_ANT_ROLES, "W", LanguageStrings.MENU_ROLES, true));
        BY_UPGRADE.put(GameUnlocks.ROLE_BRUTE, majorRole);
        BY_UPGRADE.put(GameUnlocks.ROLE_CRANE, majorRole);
        BY_UPGRADE.put(GameUnlocks.ROLE_CARRIER, majorRole);
        BY_UPGRADE.put(GameUnlocks.ROLE_BREEDER, princessRole);
        BY_UPGRADE.put(GameUnlocks.ROLE_EXPLORER, princessRole);
        BY_UPGRADE.put(GameUnlocks.ROLE_AIR_SUPPORT, new GuideSpec(
                HudTarget.COLONY_PANEL, ActionTarget.ROLES_PRINCESS, HelpPanel.TAB_COMBAT, "R", LanguageStrings.MENU_ROLES, false));
        BY_UPGRADE.put(GameUnlocks.ROLE_COMMANDER, new GuideSpec(
                HudTarget.COLONY_PANEL, ActionTarget.ROLES_QUEEN, HelpPanel.TAB_COMBAT, "T", LanguageStrings.MENU_ROLES, false));
        BY_UPGRADE.put(GameUnlocks.ROLE_COURIER, workerRole);
        BY_UPGRADE.put(GameUnlocks.ROLE_BORER, soldierRole);

        BY_UPGRADE.put(GameUnlocks.ABILITY_RESEARCH, new GuideSpec(
                HudTarget.MENU_BUTTON, ActionTarget.RESEARCH, HelpPanel.TAB_UPGRADES, "Y", LanguageStrings.MENU_RESEARCH, true));
        BY_UPGRADE.put(GameUnlocks.ABILITY_BUILD, new GuideSpec(
                HudTarget.MENU_BUTTON, ActionTarget.BUILD, HelpPanel.TAB_BUILDINGS, "U", LanguageStrings.MENU_BUILD, true));
        BY_UPGRADE.put(GameUnlocks.ABILITY_ASSIMILATION, new GuideSpec(
                HudTarget.MENU_BUTTON, ActionTarget.ASSIMILATION, HelpPanel.TAB_SPECIES, "I", LanguageStrings.MENU_ASSIMILATION, true));
        BY_UPGRADE.put(GameUnlocks.ABILITY_SYNERGY, SYNERGY_SPEC);
        BY_UPGRADE.put(GameUnlocks.ABILITY_ABILITY, abilitiesSpec);
        BY_UPGRADE.put(GameUnlocks.ABILITY_MASS_FLIGHT, abilitiesSpec);
        BY_UPGRADE.put(GameUnlocks.ABILITY_PARASITIC_MITE_ALERT, new GuideSpec(
                HudTarget.ALERT_PANEL, ActionTarget.ABILITIES, HelpPanel.TAB_BUGS, "C", LanguageStrings.MENU_ABILITIES, false));
        BY_UPGRADE.put(GameUnlocks.ABILITY_CATCH_SYMBIOTIC_MITE, abilitiesSpec);
        BY_UPGRADE.put(GameUnlocks.ABILITY_HUNTS, huntsSpec);
        BY_UPGRADE.put(GameUnlocks.ABILITY_SPREAD, worldMapSpec);
        BY_UPGRADE.put(GameUnlocks.ABILITY_SPREAD_2, worldMapSpec);
        BY_UPGRADE.put(GameUnlocks.ABILITY_DYNASTY, dynastySpec);
        BY_UPGRADE.put(GameUnlocks.ABILITY_MANAGEMENT, dynastySpec);
        BY_UPGRADE.put(GameUnlocks.ABILITY_AUTOMATION, dynastySpec);
        BY_UPGRADE.put(GameUnlocks.ABILITY_AUTO_TUNNELS, diplomacySpec);
        BY_UPGRADE.put(GameUnlocks.ABILITY_AUTO_DIPLOMACY, diplomacySpec);
        BY_UPGRADE.put(GameUnlocks.ABILITY_AUTO_LOGISTICS, tradeSpec);
        BY_UPGRADE.put(GameUnlocks.ABILITY_TRADE, tradeSpec);
        BY_UPGRADE.put(GameUnlocks.ABILITY_BILATERAL_TRADE, tradeSpec);
        BY_UPGRADE.put(GameUnlocks.ABILITY_OMNIVORE, new GuideSpec(
                HudTarget.COLONY_PANEL, ActionTarget.BUILD, HelpPanel.TAB_WORLD, "U", LanguageStrings.MENU_BUILD, true));
        BY_UPGRADE.put(GameUnlocks.ABILITY_CLONING, new GuideSpec(
                HudTarget.COLONY_PANEL, ActionTarget.ASSIMILATION, HelpPanel.TAB_SPECIES, "I", LanguageStrings.MENU_ASSIMILATION, false));
        BY_UPGRADE.put(GameUnlocks.ABILITY_SUBTYPE_HATCH, new GuideSpec(
                HudTarget.MENU_BUTTON, ActionTarget.HATCH_RATES, HelpPanel.TAB_TYPES, "P", LanguageStrings.MENU_HATCH_RATES, true));
    }

    private TriggerTutorialCatalog() {
    }

    public static GuideSpec resolve(Upgrade upgrade) {
        if (upgrade == null) {
            return DEFAULT_SPEC;
        }
        return BY_UPGRADE.getOrDefault(upgrade, DEFAULT_SPEC);
    }

    public static GuideSpec resolveSynergy(Synergy synergy) {
        return SYNERGY_SPEC;
    }

    public static String formatActionLabel(GuideSpec spec) {
        if (spec == null || spec.actionLabelKey() == null || spec.actionTarget() == ActionTarget.NONE) {
            return null;
        }
        String featureName = LanguageStrings.get(spec.actionLabelKey());
        if (spec.hotkeyText() != null && !spec.hotkeyText().isEmpty() && !featureName.contains("(")) {
            return LanguageStrings.format(LanguageStrings.SPOTLIGHT_OPEN_ACTION_KEY_FMT, featureName, spec.hotkeyText());
        }
        return LanguageStrings.format(LanguageStrings.SPOTLIGHT_OPEN_ACTION_FMT, featureName);
    }

    public static String unlockAlertKey(ActionTarget target) {
        if (target == null || target == ActionTarget.NONE) {
            return null;
        }
        return "UNLOCK:" + target.name();
    }
}
