package com.grimidk.formicempire.classes.interfaces.game;

import com.grimidk.formicempire.classes.entities.dynasty.Colony;
import com.grimidk.formicempire.classes.entities.dynasty.Dynasty;
import com.grimidk.formicempire.classes.infrasctructure.Engine;
import com.grimidk.formicempire.classes.infrasctructure.i18n.LanguageStrings;
import com.grimidk.formicempire.classes.infrasctructure.managers.GlossaryDiscoveryService;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameUnlocks;
import com.grimidk.formicempire.classes.interfaces.game.TutorialSpotlightOverlay.SpotlightStep;
import com.grimidk.formicempire.classes.interfaces.game.dialogs.CritterManagementDialog;
import com.grimidk.formicempire.classes.interfaces.game.dialogs.DynastyManagementDialog;
import com.grimidk.formicempire.classes.interfaces.game.dialogs.UpgradeDialog;

import javax.swing.Icon;
import java.awt.Component;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

public final class DialogTutorialCatalog {

    public record DialogTutorialPage(
            String pageId,
            String titleKey,
            String bodyKey,
            String hotkeyText,
            Icon icon,
            Supplier<Component> targetSupplier,
            BooleanSupplier unlockedCondition,
            Runnable onShow) {

        public boolean isUnlocked() {
            return unlockedCondition == null || unlockedCondition.getAsBoolean();
        }
    }

    private DialogTutorialCatalog() {
    }

    public static List<DialogTutorialPage> selectAllUnlockedPages(List<DialogTutorialPage> pages) {
        if (pages == null || pages.isEmpty()) {
            return List.of();
        }
        List<DialogTutorialPage> unlocked = new ArrayList<>();
        for (DialogTutorialPage page : pages) {
            if (page != null && page.isUnlocked()) {
                unlocked.add(page);
            }
        }
        return unlocked;
    }

    public static List<DialogTutorialPage> selectUnseenUnlockedPages(
            List<DialogTutorialPage> pages,
            GlossaryDiscoveryService glossary) {
        if (pages == null || pages.isEmpty()) {
            return List.of();
        }
        List<DialogTutorialPage> unseen = new ArrayList<>();
        for (DialogTutorialPage page : pages) {
            if (page != null && page.isUnlocked()) {
                if (glossary == null || !glossary.isTutorialSeen(page.pageId())) {
                    unseen.add(page);
                }
            }
        }
        return unseen;
    }

    public static List<String> extractPageIds(List<DialogTutorialPage> pages) {
        if (pages == null || pages.isEmpty()) {
            return List.of();
        }
        List<String> ids = new ArrayList<>(pages.size());
        for (DialogTutorialPage page : pages) {
            if (page != null && page.pageId() != null && !page.pageId().isBlank()) {
                ids.add(page.pageId());
            }
        }
        return ids;
    }

    public static List<SpotlightStep> toSpotlightSteps(List<DialogTutorialPage> pages) {
        if (pages == null || pages.isEmpty()) {
            return List.of();
        }
        List<SpotlightStep> steps = new ArrayList<>(pages.size());
        for (DialogTutorialPage page : pages) {
            if (page == null) {
                continue;
            }
            steps.add(new SpotlightStep(
                    LanguageStrings.get(page.titleKey()),
                    LanguageStrings.get(page.bodyKey()),
                    page.icon(),
                    page.hotkeyText(),
                    page.targetSupplier(),
                    null,
                    null,
                    null,
                    null,
                    null,
                    page.onShow()));
        }
        return steps;
    }

    public static List<DialogTutorialPage> forRoleManagement(
            Colony colony,
            Supplier<Component> tabsTarget,
            Supplier<Component> warHeaderTarget,
            BooleanSupplier warEconomyUnlocked) {
        if (colony == null) {
            return List.of();
        }
        return List.of(
                new DialogTutorialPage(
                        "DIALOG_ROLES_BASE",
                        LanguageStrings.DIALOG_TUT_ROLES_BASE_TITLE,
                        LanguageStrings.DIALOG_TUT_ROLES_BASE_BODY,
                        "Q - T",
                        GameConstants.CLASS_WORKER.getIcon(),
                        tabsTarget,
                        () -> true,
                        null),
                new DialogTutorialPage(
                        "DIALOG_ROLES_COMBAT",
                        LanguageStrings.DIALOG_TUT_ROLES_COMBAT_TITLE,
                        LanguageStrings.DIALOG_TUT_ROLES_COMBAT_BODY,
                        "W / E",
                        GameConstants.CLASS_SOLDIER.getIcon(),
                        tabsTarget,
                        () -> colony.hasUpgrade(GameUnlocks.TYPE_SOLDIER)
                                || colony.hasUpgrade(GameUnlocks.TYPE_MAJOR),
                        null),
                new DialogTutorialPage(
                        "DIALOG_ROLES_ROYALS",
                        LanguageStrings.DIALOG_TUT_ROLES_ROYALS_TITLE,
                        LanguageStrings.DIALOG_TUT_ROLES_ROYALS_BODY,
                        "R / T",
                        GameConstants.CLASS_QUEEN.getIcon(),
                        tabsTarget,
                        () -> colony.hasUpgrade(GameUnlocks.TYPE_PRINCESS)
                                || colony.hasUpgrade(GameUnlocks.ROLE_RESEARCHER),
                        null),
                new DialogTutorialPage(
                        "DIALOG_ROLES_WAR_ECONOMY",
                        LanguageStrings.DIALOG_TUT_ROLES_WAR_ECONOMY_TITLE,
                        LanguageStrings.DIALOG_TUT_ROLES_WAR_ECONOMY_BODY,
                        "Q - T",
                        GameConstants.ICON_STAT_MILITARY_POWER,
                        warHeaderTarget,
                        warEconomyUnlocked,
                        null)
        );
    }

    public static List<DialogTutorialPage> forHatchRates(
            Colony colony,
            Supplier<Component> mainTarget,
            Supplier<Component> subtypeTarget) {
        if (colony == null) {
            return List.of();
        }
        return List.of(
                new DialogTutorialPage(
                        "DIALOG_HATCH_BASE",
                        LanguageStrings.DIALOG_TUT_HATCH_BASE_TITLE,
                        LanguageStrings.DIALOG_TUT_HATCH_BASE_BODY,
                        "P",
                        GameConstants.CLASS_EGG.getIcon(),
                        mainTarget,
                        () -> true,
                        null),
                new DialogTutorialPage(
                        "DIALOG_HATCH_SUBTYPES",
                        LanguageStrings.DIALOG_TUT_HATCH_SUBTYPES_TITLE,
                        LanguageStrings.DIALOG_TUT_HATCH_SUBTYPES_BODY,
                        "P",
                        GameUnlocks.ABILITY_SUBTYPE_HATCH.getIcon(),
                        subtypeTarget,
                        () -> colony.hasUpgrade(GameUnlocks.ABILITY_SUBTYPE_HATCH),
                        null)
        );
    }

    public static List<DialogTutorialPage> forUpgrades(
            Colony colony,
            Engine engine,
            Supplier<Component> tabsTarget,
            IntConsumer selectTab) {
        if (colony == null) {
            return List.of();
        }
        return List.of(
                new DialogTutorialPage(
                        "DIALOG_UPGRADES_RESEARCH",
                        LanguageStrings.DIALOG_TUT_UPGRADES_RESEARCH_TITLE,
                        LanguageStrings.DIALOG_TUT_UPGRADES_RESEARCH_BODY,
                        "Y",
                        GameUnlocks.ABILITY_RESEARCH.getIcon(),
                        tabsTarget,
                        () -> colony.hasUpgrade(GameUnlocks.ABILITY_RESEARCH)
                                || (engine != null && engine.isInfiniteResearch()),
                        selectTab != null ? () -> selectTab.accept(UpgradeDialog.TAB_RESEARCH) : null),
                new DialogTutorialPage(
                        "DIALOG_UPGRADES_BUILD",
                        LanguageStrings.DIALOG_TUT_UPGRADES_BUILD_TITLE,
                        LanguageStrings.DIALOG_TUT_UPGRADES_BUILD_BODY,
                        "U",
                        GameUnlocks.ABILITY_BUILD.getIcon(),
                        tabsTarget,
                        () -> colony.hasUpgrade(GameUnlocks.ROLE_BUILDER)
                                || colony.hasUpgrade(GameUnlocks.ABILITY_BUILD)
                                || (engine != null && engine.isInstantBuildings()),
                        selectTab != null ? () -> selectTab.accept(UpgradeDialog.TAB_BUILD) : null),
                new DialogTutorialPage(
                        "DIALOG_UPGRADES_ASSIMILATION",
                        LanguageStrings.DIALOG_TUT_UPGRADES_ASSIMILATION_TITLE,
                        LanguageStrings.DIALOG_TUT_UPGRADES_ASSIMILATION_BODY,
                        "I",
                        GameUnlocks.ABILITY_ASSIMILATION.getIcon(),
                        tabsTarget,
                        () -> GameUnlocks.shouldShowAssimilationUi(colony.getDynasty())
                                || (engine != null && engine.isAssimilateAll()),
                        selectTab != null ? () -> selectTab.accept(UpgradeDialog.TAB_ASSIMILATION) : null),
                new DialogTutorialPage(
                        "DIALOG_UPGRADES_SYNERGY",
                        LanguageStrings.DIALOG_TUT_UPGRADES_SYNERGY_TITLE,
                        LanguageStrings.DIALOG_TUT_UPGRADES_SYNERGY_BODY,
                        "O",
                        GameUnlocks.ABILITY_SYNERGY.getIcon(),
                        tabsTarget,
                        () -> colony.hasUpgrade(GameUnlocks.ABILITY_SYNERGY),
                        selectTab != null ? () -> selectTab.accept(UpgradeDialog.TAB_SYNERGY) : null)
        );
    }

    public static List<DialogTutorialPage> forAbilities(
            Colony colony,
            Supplier<Component> listTarget) {
        if (colony == null) {
            return List.of();
        }
        return List.of(
                new DialogTutorialPage(
                        "DIALOG_ABILITIES_BASE",
                        LanguageStrings.DIALOG_TUT_ABILITIES_BASE_TITLE,
                        LanguageStrings.DIALOG_TUT_ABILITIES_BASE_BODY,
                        "C",
                        GameUnlocks.ABILITY_ABILITY.getIcon(),
                        listTarget,
                        () -> true,
                        null),
                new DialogTutorialPage(
                        "DIALOG_ABILITIES_BUFFS",
                        LanguageStrings.DIALOG_TUT_ABILITIES_BUFFS_TITLE,
                        LanguageStrings.DIALOG_TUT_ABILITIES_BUFFS_BODY,
                        "C",
                        GameUnlocks.ABILITY_PHEROMONE_STORM.getIcon(),
                        listTarget,
                        () -> colony.hasUpgrade(GameUnlocks.ABILITY_PHEROMONE_STORM)
                                || colony.hasUpgrade(GameUnlocks.ABILITY_CREATINE_DIET),
                        null)
        );
    }

    public static List<DialogTutorialPage> forCritterManagement(
            Colony colony,
            Supplier<Component> tabsTarget,
            IntConsumer selectTab) {
        if (colony == null) {
            return List.of();
        }
        return List.of(
                new DialogTutorialPage(
                        "DIALOG_CRITTERS_BASE",
                        LanguageStrings.DIALOG_TUT_CRITTERS_BASE_TITLE,
                        LanguageStrings.DIALOG_TUT_CRITTERS_BASE_BODY,
                        "H",
                        GameConstants.ROLE_SCOUT.getIcon(),
                        tabsTarget,
                        () -> true,
                        selectTab != null ? () -> selectTab.accept(CritterManagementDialog.TAB_HUNTS) : null),
                new DialogTutorialPage(
                        "DIALOG_CRITTERS_INVASIONS",
                        LanguageStrings.DIALOG_TUT_CRITTERS_INVASIONS_TITLE,
                        LanguageStrings.DIALOG_TUT_CRITTERS_INVASIONS_BODY,
                        "H",
                        GameConstants.ICON_ATTACK,
                        tabsTarget,
                        () -> hasActiveInvasions(colony),
                        selectTab != null ? () -> selectTab.accept(CritterManagementDialog.TAB_INVASIONS) : null),
                new DialogTutorialPage(
                        "DIALOG_CRITTERS_PETS",
                        LanguageStrings.DIALOG_TUT_CRITTERS_PETS_TITLE,
                        LanguageStrings.DIALOG_TUT_CRITTERS_PETS_BODY,
                        "H",
                        GameConstants.ICON_APHID,
                        tabsTarget,
                        () -> colony.hasUpgrade(GameUnlocks.ROLE_RANCHER)
                                || colony.hasUpgrade(GameUnlocks.ABILITY_CATCH_SYMBIOTIC_MITE)
                                || colony.hasUpgrade(GameUnlocks.ABILITY_CATCH_DERMESTID)
                                || colony.hasUpgrade(GameUnlocks.ABILITY_PARASITIC_MITE_ALERT),
                        selectTab != null ? () -> selectTab.accept(CritterManagementDialog.TAB_PETS) : null)
        );
    }

    public static List<DialogTutorialPage> forDynasty(
            Dynasty dynasty,
            Engine engine,
            Supplier<Component> tabsTarget,
            IntConsumer selectTab) {
        if (dynasty == null) {
            return List.of();
        }
        return List.of(
                new DialogTutorialPage(
                        "DIALOG_DYNASTY_BASE",
                        LanguageStrings.DIALOG_TUT_DYNASTY_BASE_TITLE,
                        LanguageStrings.DIALOG_TUT_DYNASTY_BASE_BODY,
                        "A / D",
                        GameUnlocks.ABILITY_DYNASTY.getIcon(),
                        tabsTarget,
                        () -> true,
                        selectTab != null ? () -> selectTab.accept(DynastyManagementDialog.TAB_OVERVIEW) : null),
                new DialogTutorialPage(
                        "DIALOG_DYNASTY_TRADE",
                        LanguageStrings.DIALOG_TUT_DYNASTY_TRADE_TITLE,
                        LanguageStrings.DIALOG_TUT_DYNASTY_TRADE_BODY,
                        "S",
                        GameConstants.ICON_TRADE,
                        tabsTarget,
                        () -> dynasty.hasUpgrade(GameUnlocks.ABILITY_TRADE),
                        selectTab != null ? () -> selectTab.accept(DynastyManagementDialog.TAB_TRADE) : null),
                new DialogTutorialPage(
                        "DIALOG_DYNASTY_AUTOMATION",
                        LanguageStrings.DIALOG_TUT_DYNASTY_AUTOMATION_TITLE,
                        LanguageStrings.DIALOG_TUT_DYNASTY_AUTOMATION_BODY,
                        "A",
                        GameConstants.ICON_AUTOMATION,
                        tabsTarget,
                        () -> dynasty.hasUpgrade(GameUnlocks.ABILITY_AUTOMATION)
                                || dynasty.hasUpgrade(GameUnlocks.ABILITY_MANAGEMENT),
                        selectTab != null ? () -> selectTab.accept(DynastyManagementDialog.TAB_OVERVIEW) : null),
                new DialogTutorialPage(
                        "DIALOG_DYNASTY_WARS",
                        LanguageStrings.DIALOG_TUT_DYNASTY_WARS_TITLE,
                        LanguageStrings.DIALOG_TUT_DYNASTY_WARS_BODY,
                        "F",
                        GameConstants.ICON_STAT_MILITARY_POWER,
                        tabsTarget,
                        () -> dynasty.isAtWar()
                                || (engine != null && engine.getWorld() != null
                                && engine.getWorld().getWarService().hasWarHistoryForDynasty(dynasty.getId())),
                        selectTab != null ? () -> selectTab.accept(DynastyManagementDialog.TAB_WARS) : null)
        );
    }

    public static List<DialogTutorialPage> forWorldMap(
            Supplier<Dynasty> playerDynastySupplier,
            Supplier<Component> mapTarget,
            Supplier<Component> legendTarget) {
        return List.of(
                new DialogTutorialPage(
                        "DIALOG_MAP_BASE",
                        LanguageStrings.DIALOG_TUT_MAP_BASE_TITLE,
                        LanguageStrings.DIALOG_TUT_MAP_BASE_BODY,
                        "M",
                        GameConstants.ROLE_EXPLORER.getIcon(),
                        mapTarget,
                        () -> true,
                        null),
                new DialogTutorialPage(
                        "DIALOG_MAP_EXPANSION",
                        LanguageStrings.DIALOG_TUT_MAP_EXPANSION_TITLE,
                        LanguageStrings.DIALOG_TUT_MAP_EXPANSION_BODY,
                        "M",
                        GameUnlocks.ABILITY_SPREAD.getIcon(),
                        legendTarget,
                        () -> {
                            Dynasty d = playerDynastySupplier != null ? playerDynastySupplier.get() : null;
                            return d != null && (d.hasUpgrade(GameUnlocks.ABILITY_SPREAD)
                                    || d.hasUpgrade(GameUnlocks.ABILITY_SPREAD_2));
                        },
                        null),
                new DialogTutorialPage(
                        "DIALOG_MAP_TUNNELS",
                        LanguageStrings.DIALOG_TUT_MAP_TUNNELS_TITLE,
                        LanguageStrings.DIALOG_TUT_MAP_TUNNELS_BODY,
                        "M",
                        GameUnlocks.ABILITY_TUNNELS.getIcon(),
                        mapTarget,
                        () -> {
                            Dynasty d = playerDynastySupplier != null ? playerDynastySupplier.get() : null;
                            return d != null && d.hasUpgrade(GameUnlocks.ABILITY_TUNNELS);
                        },
                        null)
        );
    }

    public static List<DialogTutorialPage> forStats(Supplier<Component> tabsTarget) {
        return List.of(
                new DialogTutorialPage(
                        "DIALOG_STATS_BASE",
                        LanguageStrings.DIALOG_TUT_STATS_BASE_TITLE,
                        LanguageStrings.DIALOG_TUT_STATS_BASE_BODY,
                        "X",
                        GameConstants.ICON_STAT_POPULATION,
                        tabsTarget,
                        () -> true,
                        null)
        );
    }

    private static boolean hasActiveInvasions(Colony colony) {
        if (colony == null) {
            return false;
        }
        if (!colony.getInvasionAlerts().isEmpty()) {
            return true;
        }
        if (colony.getDynasty() != null) {
            Colony capital = colony.getDynasty().getCapital();
            return capital != null && !capital.getInvasionAlerts().isEmpty();
        }
        return false;
    }
}
