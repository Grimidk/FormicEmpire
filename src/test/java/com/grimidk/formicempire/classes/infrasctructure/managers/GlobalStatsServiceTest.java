package com.grimidk.formicempire.classes.infrasctructure.managers;

import com.grimidk.formicempire.classes.entities.dynasty.Colony;
import com.grimidk.formicempire.classes.entities.dynasty.Dynasty;
import com.grimidk.formicempire.classes.entities.services.colony.ColonyStarterService;
import com.grimidk.formicempire.classes.entities.world.Hex;
import com.grimidk.formicempire.classes.infrasctructure.Engine;
import com.grimidk.formicempire.classes.infrasctructure.Savefile;
import com.grimidk.formicempire.classes.infrasctructure.World;
import com.grimidk.formicempire.classes.infrasctructure.i18n.LanguageStrings;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;
import com.grimidk.formicempire.classes.interfaces.game.dialogs.StatsDialog;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.swing.SwingUtilities;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GlobalStatsServiceTest {

    @AfterEach
    void restoreLanguage() {
        LanguageStrings.setLanguage("en");
    }

    @Test
    void playtimeClockAccumulatesPreservesRemainderAndFormatsCleanly() {
        AtomicLong nowMs = new AtomicLong(10_000L);
        GlobalStatsService service = new GlobalStatsService(nowMs::get);

        assertEquals("0s", GlobalStatsService.formatPlaytime(0L));
        assertEquals("0s", GlobalStatsService.formatPlaytime(-5L));
        assertEquals("45s", GlobalStatsService.formatPlaytime(45L));
        assertEquals("3m 5s", GlobalStatsService.formatPlaytime(185L));
        assertEquals("2h 1m 9s", GlobalStatsService.formatPlaytime(7269L));

        service.startSessionClock();
        nowMs.addAndGet(4_600L);
        assertEquals(4L, service.getTotalPlaytimeSeconds());

        service.checkpointSessionClock();
        assertTrue(service.isDirty());
        assertEquals(4L, service.getTotalPlaytimeSeconds());

        nowMs.addAndGet(1_500L);
        service.stopSessionClock();
        assertEquals(6L, service.getTotalPlaytimeSeconds());

        nowMs.addAndGet(10_000L);
        assertEquals(6L, service.getTotalPlaytimeSeconds());
    }

    @Test
    void saveManagerRoundTripsGlobalStatsAndHandlesMissingFile(@TempDir Path tempDir) {
        SaveManager saveManager = new SaveManager(tempDir.toFile());
        GlobalStatsService fresh = new GlobalStatsService();
        saveManager.loadGlobalStats(fresh);
        assertEquals(0L, fresh.snapshot().gamesStarted());

        AtomicLong nowMs = new AtomicLong(1_000L);
        GlobalStatsService outgoing = new GlobalStatsService(nowMs::get);
        outgoing.startSessionClock();
        nowMs.addAndGet(12_000L);
        outgoing.recordInGameDayPlayed();
        outgoing.recordGameStarted();
        outgoing.recordGameWon();
        outgoing.recordGameLost();
        outgoing.recordMapCreated();
        outgoing.recordColonyFounded();
        outgoing.recordWarWon();
        outgoing.recordWarLost();
        outgoing.recordHuntWon();
        outgoing.recordInvasionDefended();
        outgoing.recordSimulatorBattleRun();
        outgoing.recordDynastyPopulation(320L);
        outgoing.recordDynastyColonies(4L);

        saveManager.saveGlobalStats(outgoing);
        assertFalse(outgoing.isDirty());

        GlobalStatsService incoming = new GlobalStatsService();
        saveManager.loadGlobalStats(incoming);
        GlobalStatsService.Snapshot snap = incoming.snapshot();
        assertEquals(12L, snap.totalPlaytimeSeconds());
        assertEquals(1L, snap.totalInGameDaysPlayed());
        assertEquals(1L, snap.gamesStarted());
        assertEquals(2L, snap.gamesFinished());
        assertEquals(1L, snap.gamesWon());
        assertEquals(1L, snap.gamesLost());
        assertEquals(1L, snap.mapsCreated());
        assertEquals(1L, snap.coloniesFounded());
        assertEquals(1L, snap.warsWon());
        assertEquals(1L, snap.warsLost());
        assertEquals(1L, snap.huntsWon());
        assertEquals(1L, snap.invasionsDefended());
        assertEquals(1L, snap.simulatorBattlesRun());
        assertEquals(320L, snap.highestDynastyPopulation());
        assertEquals(4L, snap.mostColoniesHeld());
        assertFalse(incoming.isDirty());
    }

    @Test
    void syncFromWorldRecordsVictoryDefeatAndPeaksWithoutDoubleCounting() {
        Engine engine = new Engine();
        GlobalStatsService stats = engine.getGlobalStatsService();
        stats.resetAll();

        World singleDynastyWorld = createWorldWithDynasties(engine, false, false, false);
        stats.syncFromWorld(singleDynastyWorld);
        assertEquals(0L, stats.snapshot().gamesWon());
        assertEquals(0L, stats.snapshot().gamesFinished());
        assertFalse(singleDynastyWorld.isGlobalOutcomeRecorded());

        World victoryWorld = createWorldWithDynasties(engine, true, false, false);
        stats.syncFromWorld(victoryWorld);
        assertTrue(stats.snapshot().highestDynastyPopulation() > 0L);
        assertEquals(1L, stats.snapshot().mostColoniesHeld());
        assertEquals(0L, stats.snapshot().gamesWon());

        victoryWorld.getDynastys().get(1).setDefeated(true);
        stats.syncFromWorld(victoryWorld);
        assertEquals(1L, stats.snapshot().gamesWon());
        assertEquals(1L, stats.snapshot().gamesFinished());
        assertTrue(victoryWorld.isGlobalOutcomeRecorded());

        stats.syncFromWorld(victoryWorld);
        assertEquals(1L, stats.snapshot().gamesWon());
        assertEquals(1L, stats.snapshot().gamesFinished());

        World defeatWorld = createWorldWithDynasties(engine, true, false, false);
        defeatWorld.getDynastys().get(0).setDefeated(true);
        stats.syncFromWorld(defeatWorld);
        assertEquals(1L, stats.snapshot().gamesLost());
        assertEquals(2L, stats.snapshot().gamesFinished());
        assertTrue(defeatWorld.isGlobalOutcomeRecorded());

        stats.syncFromWorld(defeatWorld);
        assertEquals(1L, stats.snapshot().gamesLost());

        World spectatorWorld = createWorldWithDynasties(engine, true, true, false);
        spectatorWorld.getDynastys().get(0).setDefeated(true);
        stats.syncFromWorld(spectatorWorld);
        assertEquals(1L, stats.snapshot().gamesLost());

        World simWorld = createWorldWithDynasties(engine, true, false, true);
        simWorld.getDynastys().get(1).setDefeated(true);
        stats.syncFromWorld(simWorld);
        assertEquals(1L, stats.snapshot().gamesWon());

        Savefile outcomeSave = new Savefile(1, "Finished");
        outcomeSave.setGlobalOutcomeRecorded(true);
        World reloaded = new World();
        reloaded.loadWorld(outcomeSave);
        assertTrue(reloaded.isGlobalOutcomeRecorded());
    }

    @Test
    void statsDialogDisplaysGlobalTabAndRefreshesTranslations() throws Exception {
        Engine engine = new Engine();
        GlobalStatsService stats = engine.getGlobalStatsService();
        stats.replaceAll(new GlobalStatsService.Snapshot(
                3665L, 12L, 3L, 2L, 1L, 1L, 4L, 7L, 5L, 2L, 9L, 6L, 8L, 450L, 5L));

        World world = createWorldWithDynasties(engine, false, false, false);
        engine.setWorld(world);
        Colony playerColony = world.getDynastys().get(0).getCapital();

        SwingUtilities.invokeAndWait(() -> {
            LanguageStrings.setLanguage("en");
            StatsDialog dialog = new StatsDialog(null, playerColony, engine);
            try {
                assertEquals(StatsDialog.TAB_GLOBAL + 1, dialog.getTabCountForTest());
                dialog.selectTab(StatsDialog.TAB_GLOBAL);
                assertEquals(StatsDialog.TAB_GLOBAL, dialog.getSelectedTabIndexForTest());
                assertEquals(LanguageStrings.get(LanguageStrings.STATS_TAB_GLOBAL),
                        dialog.getTabTitleForTest(StatsDialog.TAB_GLOBAL));
                assertEquals(15, dialog.getGlobalRowCountForTest());
                assertEquals(LanguageStrings.get(LanguageStrings.STAT_GLOBAL_PLAYTIME),
                        dialog.getGlobalCellForTest(0, 1));
                assertEquals("1h 1m 5s", dialog.getGlobalCellForTest(0, 2));
                assertEquals(450L, dialog.getGlobalCellForTest(13, 2));

                LanguageStrings.setLanguage("es");
                dialog.refreshTranslations();
                assertEquals(LanguageStrings.get(LanguageStrings.STATS_TAB_GLOBAL),
                        dialog.getTabTitleForTest(StatsDialog.TAB_GLOBAL));
                assertEquals(LanguageStrings.get(LanguageStrings.COL_METRIC),
                        dialog.getGlobalHeaderForTest(1));
            } finally {
                dialog.dispose();
            }
        });
    }

    private static World createWorldWithDynasties(
            Engine engine,
            boolean withRival,
            boolean spectator,
            boolean simulationOnly) {
        World world = new World();
        world.setSpectatorMode(spectator);
        world.setSimulationOnly(simulationOnly);
        world.setEngine(engine);

        Dynasty player = new Dynasty(1, "Solari", true, GameConstants.SPECIES_OMNI);
        Colony colony = new Colony(1, "Prime", true);
        colony.setDynasty(player);
        player.addColony(colony);
        player.setCapital(colony);
        ColonyStarterService.shared().initializeNewColony(colony);

        Hex hex = new Hex();
        hex.setQ(0);
        hex.setR(0);
        hex.setBiome(GameConstants.BIOME_PLAINS);
        hex.setColony(colony);
        world.setHexes(new ArrayList<>(List.of(hex)));
        world.changeActiveHex(hex);
        world.getDynastys().add(player);

        if (withRival) {
            Dynasty rival = new Dynasty(2, "Rival", false, GameConstants.SPECIES_FIRE);
            world.getDynastys().add(rival);
        }
        return world;
    }
}
