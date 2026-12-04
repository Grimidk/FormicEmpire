package com.grimidk.formicempire.classes.infrasctructure.managers;

import com.grimidk.formicempire.classes.constants.misc.ResourceType;
import com.grimidk.formicempire.classes.entities.dynasty.Colony;
import com.grimidk.formicempire.classes.entities.dynasty.Dynasty;
import com.grimidk.formicempire.classes.entities.hunt.KnownHuntTarget;
import com.grimidk.formicempire.classes.entities.invasion.InvasionAlert;
import com.grimidk.formicempire.classes.entities.world.Hex;
import com.grimidk.formicempire.classes.infrasctructure.Engine;
import com.grimidk.formicempire.classes.infrasctructure.World;
import com.grimidk.formicempire.classes.infrasctructure.managers.GlossaryDiscoveryService.Category;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameUnlocks;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GlossaryDiscoveryServiceTest {

    @Test
    void starterDefaultsAndNonStartersMatchExpectedVisibility() {
        GlossaryDiscoveryService service = new GlossaryDiscoveryService();

        assertTrue(service.isDiscovered(Category.ANT_SPECIES, GameConstants.SPECIES_OMNI.getId()));
        assertFalse(service.isDiscovered(Category.ANT_SPECIES, GameConstants.SPECIES_LEAFCUTTER.getId()));

        assertTrue(service.isDiscovered(Category.ANT_CLASS, GameConstants.CLASS_EGG.getId()));
        assertTrue(service.isDiscovered(Category.ANT_CLASS, GameConstants.CLASS_WORKER.getId()));
        assertFalse(service.isDiscovered(Category.ANT_CLASS, GameConstants.CLASS_SOLDIER.getId()));

        assertTrue(service.isDiscovered(Category.ANT_ROLE, GameConstants.ROLE_FORAGER.getId()));
        assertFalse(service.isDiscovered(Category.ANT_ROLE, GameConstants.ROLE_HUNTER.getId()));

        assertTrue(service.isDiscovered(Category.RANK, GameConstants.RANK_COLONY.getId()));
        assertFalse(service.isDiscovered(Category.RANK, GameConstants.RANK_EMPIRE.getId()));

        assertTrue(service.isDiscovered(Category.RESOURCE, GameConstants.RESOURCE_PLANT.getId()));
        assertFalse(service.isDiscovered(Category.RESOURCE, GameConstants.RESOURCE_RESIN.getId()));

        assertTrue(service.isDiscovered(Category.WEATHER, GameConstants.WEATHER_CLEAR.getId()));
        assertTrue(service.isDiscovered(Category.WEATHER, GameConstants.WEATHER_RAIN.getId()));
        assertFalse(service.isDiscovered(Category.WEATHER, GameConstants.WEATHER_SNOW.getId()));

        assertTrue(service.isDiscovered(Category.BUILDING, GameUnlocks.ROYAL_CHAMBER_0.getId()));
        assertFalse(service.isDiscovered(Category.BUILDING, GameUnlocks.ROYAL_CHAMBER_1.getId()));
    }

    @Test
    void discoverIsIdempotentTracksVersionAndClearAllPreservesStarters() {
        GlossaryDiscoveryService service = new GlossaryDiscoveryService();
        service.clearDirty();
        long initialVersion = service.getVersion();

        assertTrue(service.discover(Category.ANT_SPECIES, GameConstants.SPECIES_LEAFCUTTER.getId()));
        assertTrue(service.isDirty());
        assertEquals(initialVersion + 1L, service.getVersion());

        assertFalse(service.discover(Category.ANT_SPECIES, GameConstants.SPECIES_LEAFCUTTER.getId()));
        assertEquals(initialVersion + 1L, service.getVersion());

        assertTrue(service.isDiscovered(Category.ANT_SPECIES, GameConstants.SPECIES_LEAFCUTTER.getId()));
        assertTrue(service.isDiscovered(Category.RANK, GameConstants.RANK_EMPIRE.getId(), true));

        service.clearAll();
        assertTrue(service.isDirty());
        assertFalse(service.isDiscovered(Category.ANT_SPECIES, GameConstants.SPECIES_LEAFCUTTER.getId()));
        assertTrue(service.isDiscovered(Category.ANT_SPECIES, GameConstants.SPECIES_OMNI.getId()));
        assertTrue(service.isDiscovered(Category.RANK, GameConstants.RANK_EMPIRE.getId(), true));
    }

    @Test
    void saveManagerRoundTripsGlossaryAndNonTaintingSettings(@TempDir Path tempDir) {
        SaveManager saveManager = new SaveManager(tempDir.toFile());
        GlossaryDiscoveryService outgoing = new GlossaryDiscoveryService();
        outgoing.discover(Category.ANT_SPECIES, GameConstants.SPECIES_LEAFCUTTER.getId());
        outgoing.discover(Category.BIOME, GameConstants.BIOME_TAIGA.getId());
        outgoing.discover(Category.DISASTER, GameConstants.DISASTER_EARTHQUAKE.getId());
        outgoing.discover(Category.SYNERGY, GameUnlocks.getSynergies().get(0).getId());
        saveManager.saveGlossaryDiscoveries(outgoing);
        assertFalse(outgoing.isDirty());

        GlossaryDiscoveryService incoming = new GlossaryDiscoveryService();
        saveManager.loadGlossaryDiscoveries(incoming);
        assertTrue(incoming.isDiscovered(Category.ANT_SPECIES, GameConstants.SPECIES_LEAFCUTTER.getId()));
        assertTrue(incoming.isDiscovered(Category.BIOME, GameConstants.BIOME_TAIGA.getId()));
        assertTrue(incoming.isDiscovered(Category.DISASTER, GameConstants.DISASTER_EARTHQUAKE.getId()));
        assertTrue(incoming.isDiscovered(Category.SYNERGY, GameUnlocks.getSynergies().get(0).getId()));
        assertFalse(incoming.isDiscovered(Category.RANK, GameConstants.RANK_EMPIRE.getId()));

        Engine savedEngine = new Engine();
        savedEngine.setFreeAbilities(false);
        savedEngine.setInfiniteResearch(false);
        savedEngine.setInstantBuildings(false);
        savedEngine.setAssimilateAll(false);
        savedEngine.setEasyConquering(false);
        savedEngine.setInstantIntegration(false);
        savedEngine.setCheatFogOfWarToggle(false);
        savedEngine.setCheatRevealMap(false);
        savedEngine.setSkipTutorials(true);
        savedEngine.setCheatRevealGlossary(true);
        assertFalse(savedEngine.hasAchievementTaintingSandbox());

        saveManager.saveSettings(savedEngine);

        Engine loadedEngine = new Engine();
        loadedEngine.setSkipTutorials(false);
        loadedEngine.setCheatRevealGlossary(false);
        saveManager.loadSettings(loadedEngine);
        assertTrue(loadedEngine.isSkipTutorials());
        assertTrue(loadedEngine.isCheatRevealGlossary());
    }

    @Test
    void seenDialogTutorialsPersistInGlossaryJsonAndDoNotAffectTotals(@TempDir Path tempDir) throws Exception {
        SaveManager saveManager = new SaveManager(tempDir.toFile());
        GlossaryDiscoveryService outgoing = new GlossaryDiscoveryService();
        int totalBefore = outgoing.countDiscoverableTotal();
        int discoveredBefore = outgoing.countDiscoveredTotal(false);

        assertFalse(outgoing.isTutorialSeen("DIALOG_ROLES_BASE"));
        assertTrue(outgoing.markTutorialSeen("DIALOG_ROLES_BASE"));
        assertFalse(outgoing.markTutorialSeen("DIALOG_ROLES_BASE"));
        assertTrue(outgoing.markTutorialsSeen(java.util.List.of("DIALOG_HATCH_BASE", "DIALOG_STATS_BASE")));
        assertEquals(totalBefore, outgoing.countDiscoverableTotal());
        assertEquals(discoveredBefore, outgoing.countDiscoveredTotal(false));

        saveManager.saveGlossaryDiscoveries(outgoing);
        assertFalse(outgoing.isDirty());

        GlossaryDiscoveryService incoming = new GlossaryDiscoveryService();
        saveManager.loadGlossaryDiscoveries(incoming);
        assertTrue(incoming.isTutorialSeen("DIALOG_ROLES_BASE"));
        assertTrue(incoming.isTutorialSeen("DIALOG_HATCH_BASE"));
        assertTrue(incoming.isTutorialSeen("DIALOG_STATS_BASE"));
        assertFalse(incoming.isTutorialSeen("DIALOG_MAP_BASE"));

        incoming.clearAll();
        assertFalse(incoming.isTutorialSeen("DIALOG_ROLES_BASE"));

        Path legacyFile = tempDir.resolve("glossary.json");
        Files.writeString(
                legacyFile,
                "{\"antSpecies\":[2],\"upgrades\":[1,2]}",
                StandardCharsets.UTF_8);
        GlossaryDiscoveryService legacyLoaded = new GlossaryDiscoveryService();
        legacyLoaded.markTutorialSeen("SHOULD_CLEAR");
        saveManager.loadGlossaryDiscoveries(legacyLoaded);
        assertTrue(legacyLoaded.isDiscovered(Category.ANT_SPECIES, 2));
        assertFalse(legacyLoaded.isTutorialSeen("SHOULD_CLEAR"));
    }

    @Test
    void syncFromWorldDiscoversPlayerEntitiesWorldFeaturesAndThreats() {
        Engine engine = new Engine();
        World world = new World();
        Colony starterColony = new Colony(1, "SyncColony", true);
        world.generateRectangularWorld(GameConstants.BIOME_PLAINS, starterColony, "SyncWorld", null, 12, 6, true);
        engine.setWorld(world);

        Dynasty player = null;
        for (Dynasty d : world.getDynastys()) {
            if (d != null && d.isPlayer()) {
                player = d;
                break;
            }
        }
        assertNotNull(player);
        Colony capital = player.getCapital();
        assertNotNull(capital);

        GlossaryDiscoveryService service = engine.getGlossaryDiscoveryService();
        service.clearAll();

        player.setSpecies(GameConstants.SPECIES_LEAFCUTTER);
        player.setRank(GameConstants.RANK_DUCHY);
        player.unlockUpgrade(GameUnlocks.TYPE_SOLDIER);
        player.completeAssimilation(GameConstants.SPECIES_LEAFCUTTER.getAssimilation());
        capital.unlockBuilding(GameUnlocks.ROYAL_CHAMBER_1);
        capital.applyLoyaltyModifier(GameConstants.LOYALTY_MODIFIER_CAPITAL, 10);
        capital.getKnownHuntTargets().add(new KnownHuntTarget(
                901, GameConstants.TYPE_SPIDER.getId(), 0, 0, 1, 10));
        capital.getInvasionAlerts().add(new InvasionAlert(
                902, GameConstants.TYPE_SPIDER.getId(), InvasionAlert.Scope.COLONY, capital.getId(), 100));

        Hex capitalHex = world.getActiveHex();
        if (capitalHex == null && !world.getHexes().isEmpty()) {
            capitalHex = world.getHexes().get(0);
            player.discoverHex(capitalHex);
        }
        assertNotNull(capitalHex);
        capitalHex.setBiome(GameConstants.BIOME_TAIGA);
        capitalHex.setLocalWeather(GameConstants.WEATHER_SNOW);
        capitalHex.setDisasterType(GameConstants.DISASTER_EARTHQUAKE);

        service.syncFromWorld(world);

        assertTrue(service.isDiscovered(Category.ANT_SPECIES, GameConstants.SPECIES_LEAFCUTTER.getId()));
        assertTrue(service.isDiscovered(Category.RANK, GameConstants.RANK_DUCHY.getId()));
        assertTrue(service.isDiscovered(Category.UPGRADE, GameUnlocks.TYPE_SOLDIER.getId()));
        assertTrue(service.isDiscovered(Category.ANT_CLASS, GameConstants.CLASS_SOLDIER.getId()));
        assertTrue(service.isDiscovered(Category.ASSIMILATION, GameConstants.SPECIES_LEAFCUTTER.getAssimilation().getId()));
        assertTrue(service.isDiscovered(Category.BUILDING, GameUnlocks.ROYAL_CHAMBER_1.getId()));
        assertTrue(service.isDiscovered(Category.LOYALTY_MODIFIER, GameConstants.LOYALTY_MODIFIER_CAPITAL.getId()));
        assertTrue(service.isDiscovered(Category.CRITTER_SPECIES, GameConstants.TYPE_SPIDER.getId()));
        assertTrue(service.isDiscovered(Category.BIOME, GameConstants.BIOME_TAIGA.getId()));
        assertTrue(service.isDiscovered(Category.WEATHER, GameConstants.WEATHER_SNOW.getId()));
        assertTrue(service.isDiscovered(Category.DISASTER, GameConstants.DISASTER_EARTHQUAKE.getId()));

        for (ResourceType r : GameConstants.getResources()) {
            if (r == GameConstants.RESOURCE_PLANT) {
                assertTrue(service.isDiscovered(Category.RESOURCE, r.getId()));
            }
        }
        engine.setWorld(null);
    }

    @Test
    void discoverAllMarksEveryDiscoverableEntryAndRoundTrips(@TempDir Path tempDir) {
        GlossaryDiscoveryService service = new GlossaryDiscoveryService();
        service.clearDirty();

        assertTrue(service.discoverAll());
        assertTrue(service.isDirty());
        assertEquals(service.countDiscoverableTotal(), service.countDiscoveredTotal(false));
        assertFalse(service.discoverAll());
        assertTrue(service.snapshotSeenTutorials().isEmpty());

        SaveManager saveManager = new SaveManager(tempDir.toFile());
        saveManager.saveGlossaryDiscoveries(service);
        assertFalse(service.isDirty());

        GlossaryDiscoveryService incoming = new GlossaryDiscoveryService();
        saveManager.loadGlossaryDiscoveries(incoming);
        assertEquals(incoming.countDiscoverableTotal(), incoming.countDiscoveredTotal(false));
    }
}
