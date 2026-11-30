package com.grimidk.formicempire.classes.interfaces.game;

import com.grimidk.formicempire.classes.entities.dynasty.Colony;
import com.grimidk.formicempire.classes.entities.dynasty.Dynasty;
import com.grimidk.formicempire.classes.infrasctructure.Engine;
import com.grimidk.formicempire.classes.infrasctructure.i18n.translations.EnglishTranslation;
import com.grimidk.formicempire.classes.infrasctructure.i18n.translations.FrenchTranslation;
import com.grimidk.formicempire.classes.infrasctructure.i18n.translations.PortugueseTranslation;
import com.grimidk.formicempire.classes.infrasctructure.i18n.translations.SpanishTranslation;
import com.grimidk.formicempire.classes.infrasctructure.managers.GlossaryDiscoveryService;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameUnlocks;
import com.grimidk.formicempire.classes.interfaces.game.DialogTutorialCatalog.DialogTutorialPage;

import org.junit.jupiter.api.Test;

import javax.swing.JPanel;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DialogTutorialCatalogTest {

    @Test
    void upgradeDialogTutorialsAppearOnlyOncePerUnlockedPageAndReplayAllUnlocked() {
        Dynasty dynasty = new Dynasty(1, "Test", false, null);
        Colony colony = new Colony(1, "Capital", true);
        colony.setDynasty(dynasty);
        Engine engine = new Engine();
        engine.setInfiniteResearch(false);
        engine.setInstantBuildings(false);
        engine.setAssimilateAll(false);
        GlossaryDiscoveryService glossary = engine.getGlossaryDiscoveryService();
        glossary.clearAll();
        JPanel dummy = new JPanel();
        List<Integer> selectedTabs = new ArrayList<>();

        colony.unlockUpgrade(GameUnlocks.ABILITY_RESEARCH);
        List<DialogTutorialPage> pages = DialogTutorialCatalog.forUpgrades(colony, engine, () -> dummy, selectedTabs::add);

        List<DialogTutorialPage> firstOpen = DialogTutorialCatalog.selectUnseenUnlockedPages(pages, glossary);
        assertEquals(List.of("DIALOG_UPGRADES_RESEARCH"), DialogTutorialCatalog.extractPageIds(firstOpen));

        glossary.markTutorialsSeen(DialogTutorialCatalog.extractPageIds(firstOpen));
        assertTrue(DialogTutorialCatalog.selectUnseenUnlockedPages(pages, glossary).isEmpty());

        colony.unlockUpgrade(GameUnlocks.ABILITY_BUILD);
        List<DialogTutorialPage> secondOpen = DialogTutorialCatalog.selectUnseenUnlockedPages(pages, glossary);
        assertEquals(List.of("DIALOG_UPGRADES_BUILD"), DialogTutorialCatalog.extractPageIds(secondOpen));

        List<DialogTutorialPage> replayAll = DialogTutorialCatalog.selectAllUnlockedPages(pages);
        assertEquals(
                List.of("DIALOG_UPGRADES_RESEARCH", "DIALOG_UPGRADES_BUILD"),
                DialogTutorialCatalog.extractPageIds(replayAll));
    }

    @Test
    void hatchAndDynastyTutorialsFilterIncrementallyOnFeatureUnlock() {
        Dynasty dynasty = new Dynasty(1, "Test", true, GameConstants.SPECIES_OMNI);
        Colony colony = new Colony(1, "Capital", true);
        colony.setDynasty(dynasty);
        Engine engine = new Engine();
        GlossaryDiscoveryService glossary = new GlossaryDiscoveryService();
        JPanel dummy = new JPanel();

        List<DialogTutorialPage> hatchPages = DialogTutorialCatalog.forHatchRates(colony, () -> dummy, () -> dummy);
        List<DialogTutorialPage> hatchInitial = DialogTutorialCatalog.selectUnseenUnlockedPages(hatchPages, glossary);
        assertEquals(List.of("DIALOG_HATCH_BASE"), DialogTutorialCatalog.extractPageIds(hatchInitial));

        glossary.markTutorialsSeen(DialogTutorialCatalog.extractPageIds(hatchInitial));
        dynasty.unlockUpgrade(GameUnlocks.ABILITY_SUBTYPE_HATCH);
        List<DialogTutorialPage> hatchAfterUnlock = DialogTutorialCatalog.selectUnseenUnlockedPages(hatchPages, glossary);
        assertEquals(List.of("DIALOG_HATCH_SUBTYPES"), DialogTutorialCatalog.extractPageIds(hatchAfterUnlock));

        List<DialogTutorialPage> dynastyPages = DialogTutorialCatalog.forDynasty(dynasty, engine, () -> dummy, null);
        List<DialogTutorialPage> dynastyInitial = DialogTutorialCatalog.selectUnseenUnlockedPages(dynastyPages, glossary);
        assertEquals(List.of("DIALOG_DYNASTY_BASE"), DialogTutorialCatalog.extractPageIds(dynastyInitial));

        glossary.markTutorialsSeen(DialogTutorialCatalog.extractPageIds(dynastyInitial));
        dynasty.unlockUpgrade(GameUnlocks.ABILITY_TRADE);
        dynasty.unlockUpgrade(GameUnlocks.ABILITY_AUTOMATION);
        List<DialogTutorialPage> dynastyAfter = DialogTutorialCatalog.selectUnseenUnlockedPages(dynastyPages, glossary);
        assertEquals(
                List.of("DIALOG_DYNASTY_TRADE", "DIALOG_DYNASTY_AUTOMATION"),
                DialogTutorialCatalog.extractPageIds(dynastyAfter));
    }

    @Test
    void allDialogTutorialCatalogKeysResolveAcrossSupportedLocales() {
        Dynasty dynasty = new Dynasty(1, "Test", true, GameConstants.SPECIES_OMNI);
        Colony colony = new Colony(1, "Capital", true);
        colony.setDynasty(dynasty);
        Engine engine = new Engine();
        JPanel dummy = new JPanel();

        List<DialogTutorialPage> all = new ArrayList<>();
        all.addAll(DialogTutorialCatalog.forRoleManagement(colony, () -> dummy, () -> dummy, () -> true));
        all.addAll(DialogTutorialCatalog.forHatchRates(colony, () -> dummy, () -> dummy));
        all.addAll(DialogTutorialCatalog.forUpgrades(colony, engine, () -> dummy, null));
        all.addAll(DialogTutorialCatalog.forAbilities(colony, () -> dummy));
        all.addAll(DialogTutorialCatalog.forCritterManagement(colony, () -> dummy, null));
        all.addAll(DialogTutorialCatalog.forDynasty(dynasty, engine, () -> dummy, null));
        all.addAll(DialogTutorialCatalog.forWorldMap(() -> dynasty, () -> dummy, () -> dummy));
        all.addAll(DialogTutorialCatalog.forStats(() -> dummy));

        List<Map<String, String>> locales = List.of(
                new EnglishTranslation().getStrings(),
                new SpanishTranslation().getStrings(),
                new PortugueseTranslation().getStrings(),
                new FrenchTranslation().getStrings()
        );
        for (Map<String, String> map : locales) {
            for (DialogTutorialPage page : all) {
                String title = map.get(page.titleKey());
                String body = map.get(page.bodyKey());
                assertNotNull(title, "Missing title for " + page.pageId());
                assertNotNull(body, "Missing body for " + page.pageId());
                assertFalse(title.isBlank(), "Blank title for " + page.pageId());
                assertFalse(body.isBlank(), "Blank body for " + page.pageId());
            }
        }
    }
}
