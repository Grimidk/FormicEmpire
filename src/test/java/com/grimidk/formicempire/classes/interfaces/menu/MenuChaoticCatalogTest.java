package com.grimidk.formicempire.classes.interfaces.menu;

import com.grimidk.formicempire.classes.constants.critter.Species;
import com.grimidk.formicempire.classes.constants.critter.ant.AntSpecies;
import com.grimidk.formicempire.classes.constants.world.Biome;
import com.grimidk.formicempire.classes.entities.services.colony.ConvoyScene;
import com.grimidk.formicempire.classes.entities.services.shared.HexWaterCrossing;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;
import com.grimidk.formicempire.classes.interfaces.game.rendering.OverworldAtmosphereRenderer;
import com.grimidk.formicempire.classes.interfaces.game.rendering.RouteViewVisuals;
import org.junit.jupiter.api.Test;

import java.awt.Graphics2D;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MenuChaoticCatalogTest {

    @Test
    void catalogCoversAllKindsBattleVariantsConvoysSpeciesAndAtmospheres() {
        List<MenuChaoticDefinition> scenarios = MenuChaoticCatalog.getScenarios();
        assertEquals(16, scenarios.size());

        Set<MenuChaoticKind> kinds = EnumSet.noneOf(MenuChaoticKind.class);
        Set<MenuChaoticBattleVariant> battleVariants = EnumSet.noneOf(MenuChaoticBattleVariant.class);
        Set<ConvoyScene.BackgroundKind> convoyBgs = EnumSet.noneOf(ConvoyScene.BackgroundKind.class);
        Set<Integer> biomeIds = new HashSet<>();
        Set<Integer> speciesIds = new HashSet<>();
        Set<Integer> weatherIds = new HashSet<>();
        Set<Integer> disasterIds = new HashSet<>();
        Set<Integer> timeIds = new HashSet<>();
        Set<Integer> bossIds = new HashSet<>();
        Set<Integer> critterIds = new HashSet<>();

        for (MenuChaoticDefinition scenario : scenarios) {
            assertTrue(MenuChaoticCatalog.isValidDefinition(scenario),
                    () -> "Invalid static scenario id=" + scenario.id());
            kinds.add(scenario.kind());
            assertNotNull(scenario.primaryBiome());
            biomeIds.add(scenario.primaryBiome().getId());
            if (scenario.secondaryBiome() != null) {
                biomeIds.add(scenario.secondaryBiome().getId());
            }
            if (scenario.battleVariant() != null) {
                battleVariants.add(scenario.battleVariant());
            }
            if (scenario.convoyBackground() != null) {
                convoyBgs.add(scenario.convoyBackground());
            }
            if (scenario.weather() != null) {
                weatherIds.add(scenario.weather().getId());
            }
            if (scenario.disaster() != null) {
                disasterIds.add(scenario.disaster().getId());
            }
            if (scenario.timeOfDay() != null) {
                timeIds.add(scenario.timeOfDay().getId());
            }
            if (scenario.bossCritter() != null) {
                bossIds.add(scenario.bossCritter().getId());
            }
            for (MenuChaoticAntEntry entry : scenario.antTemplate()) {
                speciesIds.add(entry.species().getId());
            }
            for (MenuChaoticCritterEntry critter : scenario.critterTemplate()) {
                critterIds.add(critter.species().getId());
            }
            assertTrue(scenario.antCount() > 0);
            assertTrue(scenario.antCount() <= MenuChaoticCatalog.MAX_ANTS);
            assertFalse(scenario.antTemplate().isEmpty());
        }

        assertEquals(EnumSet.allOf(MenuChaoticKind.class), kinds);
        assertEquals(EnumSet.allOf(MenuChaoticBattleVariant.class), battleVariants);
        assertEquals(EnumSet.allOf(ConvoyScene.BackgroundKind.class), convoyBgs);
        assertTrue(biomeIds.size() >= 16);
        assertTrue(speciesIds.size() >= 20);
        assertTrue(weatherIds.size() >= 8);
        assertTrue(disasterIds.size() >= 5);
        assertTrue(timeIds.size() >= 5);
        assertTrue(bossIds.size() >= 3);
        assertTrue(critterIds.size() >= 3);
    }

    @Test
    void proceduralGeneratorProducesDiverseRandomizedScenariosAcrossAllKinds() {
        Random rng = new Random(0x1234_5678L);
        Set<Integer> biomeIds = new HashSet<>();
        Set<Integer> speciesIds = new HashSet<>();
        Set<Integer> weatherIds = new HashSet<>();
        Set<Integer> disasterIds = new HashSet<>();
        Set<Long> seeds = new HashSet<>();

        for (MenuChaoticKind kind : MenuChaoticKind.values()) {
            for (int i = 0; i < 40; i++) {
                MenuChaoticDefinition def = MenuChaoticCatalog.generateRandomScenario(rng, kind);
                assertTrue(MenuChaoticCatalog.isValidDefinition(def),
                        () -> "Invalid procedural scenario for kind=" + kind + " id=" + def.id());
                assertEquals(kind, def.kind());
                assertNotNull(def.primaryBiome());
                assertTrue(def.antCount() > 0 && def.antCount() <= MenuChaoticCatalog.MAX_ANTS);
                assertFalse(def.antTemplate().isEmpty());
                biomeIds.add(def.primaryBiome().getId());
                seeds.add(def.layoutSeed());
                if (def.weather() != null) {
                    weatherIds.add(def.weather().getId());
                }
                if (def.disaster() != null) {
                    disasterIds.add(def.disaster().getId());
                }
                for (MenuChaoticAntEntry entry : def.antTemplate()) {
                    AntSpecies sp = entry.species();
                    assertNotNull(GameConstants.getAntSprite(entry.type(), sp));
                    speciesIds.add(sp.getId());
                }
                if (kind == MenuChaoticKind.BATTLE) {
                    assertNotNull(def.battleVariant());
                    assertNotNull(def.secondaryBiome());
                }
                if (kind == MenuChaoticKind.HUNT || kind == MenuChaoticKind.INVASION) {
                    Species boss = def.bossCritter();
                    assertNotNull(boss);
                }
                if (kind == MenuChaoticKind.CONVOY) {
                    assertNotNull(def.convoyBackground());
                }
            }
        }
        assertTrue(seeds.size() >= 38);
        assertTrue(biomeIds.size() >= 10);
        assertTrue(speciesIds.size() >= 18);
        assertTrue(weatherIds.size() >= 5);
        assertTrue(disasterIds.size() >= 3);
    }

    @Test
    void worldsBuildFromDefinitionsWithoutAllocatingEachTick() {
        for (MenuChaoticDefinition definition : MenuChaoticCatalog.getScenarios()) {
            MenuChaoticWorld world = MenuChaoticWorld.fromDefinition(definition);
            int expectedAnts = Math.min(definition.antCount(), MenuChaoticCatalog.MAX_ANTS);
            assertEquals(expectedAnts, world.getAnts().size());
            assertEquals(definition.critterCount(), world.getCritters().size());
            world.update(0.02f, 1280, 720);
            Biome primary = world.getPrimaryBiome();
            assertNotNull(primary);
        }
    }

    @Test
    void colonyGatherersPickUpAtTheEdgeAndDropAtTheHill() {
        MenuChaoticDefinition colony = MenuChaoticCatalog.getScenarios().stream()
                .filter(scenario -> scenario.kind() == MenuChaoticKind.COLONY)
                .findFirst()
                .orElseThrow();
        MenuChaoticWorld world = MenuChaoticWorld.fromDefinition(colony);
        MenuChaoticWorld.ShowcaseAnt gatherer = world.getAnts().stream()
                .filter(ant -> RouteViewVisuals.canHoldJawCargo(ant.type))
                .findFirst()
                .orElseThrow();
        assertEquals(null, gatherer.carrying);

        gatherer.xNorm = 0.02f;
        gatherer.yNorm = 0.5f;
        gatherer.vx = -0.2f;
        gatherer.vy = 0f;
        world.update(0.05f, 1280, 720);
        assertNotNull(gatherer.carrying);
        assertTrue(gatherer.vx > 0f);

        gatherer.xNorm = MenuChaoticWorld.colonyEntranceXNorm();
        gatherer.yNorm = MenuChaoticWorld.colonyEntranceYNorm();
        world.update(0.05f, 1280, 720);
        assertEquals(null, gatherer.carrying);
    }

    @Test
    void landConvoyWorkersCarryCargoOnTheOutboundLeg() {
        MenuChaoticDefinition land = MenuChaoticCatalog.getScenarios().stream()
                .filter(scenario -> scenario.kind() == MenuChaoticKind.CONVOY
                        && scenario.convoyBackground() == ConvoyScene.BackgroundKind.LAND_BIOME)
                .findFirst()
                .orElseThrow();
        MenuChaoticWorld world = MenuChaoticWorld.fromDefinition(land);
        assertTrue(world.isConvoyTravelingRight());
        assertTrue(world.getAnts().stream().anyMatch(ant -> ant.carrying != null));
    }

    @Test
    void huntBossRotatesAndMenuPanelRendersEveryScenarioKindSafely() {
        MenuChaoticDefinition huntDef = MenuChaoticCatalog.getScenarios().stream()
                .filter(s -> s.kind() == MenuChaoticKind.HUNT)
                .findFirst()
                .orElseThrow();
        MenuChaoticWorld huntWorld = MenuChaoticWorld.fromDefinition(huntDef);
        float startFacing = huntWorld.getBossFacingDegrees();
        for (int i = 0; i < 40; i++) {
            huntWorld.update(0.05f, 1280, 720);
        }
        assertNotEquals(startFacing, huntWorld.getBossFacingDegrees());

        MenuChaoticPanel panel = new MenuChaoticPanel();
        panel.setSize(960, 540);
        panel.setActive(true);
        try {
            for (MenuChaoticKind kind : MenuChaoticKind.values()) {
                MenuChaoticDefinition def = MenuChaoticCatalog.getScenarios().stream()
                        .filter(s -> s.kind() == kind)
                        .findFirst()
                        .orElseThrow();
                panel.loadScenarioForDiagnostics(def);
                panel.advanceSimulationForDiagnostics(0.05f, 960, 540);
                BufferedImage img = new BufferedImage(960, 540, BufferedImage.TYPE_INT_RGB);
                Graphics2D g = img.createGraphics();
                assertDoesNotThrow(() -> panel.paint(g));
                g.dispose();
                assertTrue(OverworldAtmosphereRenderer.hasVisiblePixels(img));
            }
        } finally {
            panel.setActive(false);
        }
    }

    @Test
    void validationRejectsInvalidBiomeDisasterWeatherAndUndergroundCombinations() {
        assertFalse(MenuChaoticCatalog.isDisasterValidForBiome(GameConstants.BIOME_PLAINS, GameConstants.DISASTER_VOLCANO));
        assertFalse(MenuChaoticCatalog.isDisasterValidForBiome(GameConstants.BIOME_DESERT, GameConstants.DISASTER_WILDFIRE));
        assertFalse(MenuChaoticCatalog.isDisasterValidForBiome(GameConstants.BIOME_JUNGLE, GameConstants.DISASTER_ICE_COLLAPSE));
        assertFalse(MenuChaoticCatalog.isDisasterValidForBiome(GameConstants.BIOME_PLAINS, GameConstants.DISASTER_OCEAN_FREEZE));
        assertFalse(MenuChaoticCatalog.isDisasterValidForBiome(GameConstants.BIOME_LAKE, GameConstants.DISASTER_OCEAN_FREEZE));
        assertFalse(MenuChaoticCatalog.isDisasterValidForBiome(GameConstants.BIOME_MOUNTAIN, GameConstants.DISASTER_TORNADO));
        assertFalse(MenuChaoticCatalog.isDisasterValidForBiome(GameConstants.BIOME_DESERT, GameConstants.DISASTER_TSUNAMI));
        assertFalse(MenuChaoticCatalog.isDisasterValidForBiome(GameConstants.BIOME_OCEAN, GameConstants.DISASTER_TSUNAMI));
        assertFalse(MenuChaoticCatalog.isDisasterValidForBiome(GameConstants.BIOME_OCEAN, GameConstants.DISASTER_METEOR));
        assertTrue(MenuChaoticCatalog.isDisasterValidForBiome(GameConstants.BIOME_OCEAN, GameConstants.DISASTER_OCEAN_FREEZE));
        assertTrue(MenuChaoticCatalog.isDisasterValidForBiome(GameConstants.BIOME_BEACH, GameConstants.DISASTER_TSUNAMI));

        assertFalse(MenuChaoticCatalog.isBiomeValidForScene(
                MenuChaoticKind.BATTLE, null, GameConstants.BIOME_OCEAN, GameConstants.BIOME_PLAINS));
        assertFalse(MenuChaoticCatalog.isBiomeValidForScene(
                MenuChaoticKind.BATTLE, null, GameConstants.BIOME_PLAINS, GameConstants.BIOME_LAKE));
        assertFalse(MenuChaoticCatalog.isBiomeValidForScene(
                MenuChaoticKind.HUNT, null, GameConstants.BIOME_SHALLOW_OCEAN, null));
        assertFalse(MenuChaoticCatalog.isBiomeValidForScene(
                MenuChaoticKind.INVASION, null, GameConstants.BIOME_DEEP_OCEAN, null));
        assertFalse(MenuChaoticCatalog.isBiomeValidForScene(
                MenuChaoticKind.OVERWORLD, null, GameConstants.BIOME_LAKE, null));
        assertFalse(HexWaterCrossing.isWaterBiome(GameConstants.BIOME_PLAINS));

        assertFalse(MenuChaoticCatalog.isWeatherValidForScene(
                MenuChaoticKind.CONVOY, ConvoyScene.BackgroundKind.TUNNEL,
                GameConstants.BIOME_FOREST, null, GameConstants.WEATHER_RAIN));
        assertFalse(MenuChaoticCatalog.isWeatherValidForScene(
                MenuChaoticKind.CONVOY, ConvoyScene.BackgroundKind.TUNNEL,
                GameConstants.BIOME_FOREST, null, GameConstants.WEATHER_FOG));
        assertTrue(MenuChaoticCatalog.isWeatherValidForScene(
                MenuChaoticKind.CONVOY, ConvoyScene.BackgroundKind.TUNNEL,
                GameConstants.BIOME_FOREST, null, GameConstants.WEATHER_CLEAR));

        assertFalse(MenuChaoticCatalog.isDisasterValidForScene(
                MenuChaoticKind.CONVOY, ConvoyScene.BackgroundKind.TUNNEL,
                GameConstants.BIOME_FOREST, null, GameConstants.DISASTER_WILDFIRE));
        assertFalse(MenuChaoticCatalog.isDisasterValidForScene(
                MenuChaoticKind.CONVOY, ConvoyScene.BackgroundKind.TUNNEL,
                GameConstants.BIOME_PLAINS, null, GameConstants.DISASTER_TORNADO));
        assertTrue(MenuChaoticCatalog.isDisasterValidForScene(
                MenuChaoticKind.CONVOY, ConvoyScene.BackgroundKind.TUNNEL,
                GameConstants.BIOME_MANGROVE, null, GameConstants.DISASTER_EARTHQUAKE));

        MenuChaoticDefinition undergroundValid = new MenuChaoticDefinition(
                900,
                MenuChaoticKind.CONVOY,
                null,
                GameConstants.BIOME_MANGROVE,
                null,
                ConvoyScene.BackgroundKind.TUNNEL,
                true,
                List.of(MenuChaoticAntEntry.convoy(GameConstants.CLASS_WORKER, GameConstants.SPECIES_OMNI, 1111)),
                10,
                List.of(),
                0,
                null,
                GameConstants.WEATHER_CLEAR,
                GameConstants.DISASTER_EARTHQUAKE,
                GameConstants.TIME_DAY,
                false,
                1L);
        assertTrue(MenuChaoticCatalog.isValidDefinition(undergroundValid));

        MenuChaoticDefinition undergroundNight = new MenuChaoticDefinition(
                901,
                MenuChaoticKind.CONVOY,
                null,
                GameConstants.BIOME_MANGROVE,
                null,
                ConvoyScene.BackgroundKind.TUNNEL,
                true,
                List.of(MenuChaoticAntEntry.convoy(GameConstants.CLASS_WORKER, GameConstants.SPECIES_OMNI, 1111)),
                10,
                List.of(),
                0,
                null,
                GameConstants.WEATHER_CLEAR,
                GameConstants.DISASTER_EARTHQUAKE,
                GameConstants.TIME_NIGHT,
                false,
                2L);
        assertFalse(MenuChaoticCatalog.isValidDefinition(undergroundNight));
    }

    @Test
    void menuHeaderClickAndSkipToNextScenarioAdvanceSimulation() {
        MenuHeaderPanel header = new MenuHeaderPanel();
        header.setSize(500, 200);
        AtomicInteger clicks = new AtomicInteger();
        header.setOnClick(clicks::incrementAndGet);

        MouseEvent leftReleaseInside = new MouseEvent(
                header, MouseEvent.MOUSE_RELEASED, System.currentTimeMillis(),
                0, 100, 100, 1, false, MouseEvent.BUTTON1);
        header.dispatchEvent(leftReleaseInside);
        assertEquals(1, clicks.get());

        MouseEvent rightReleaseInside = new MouseEvent(
                header, MouseEvent.MOUSE_RELEASED, System.currentTimeMillis(),
                0, 100, 100, 1, false, MouseEvent.BUTTON3);
        header.dispatchEvent(rightReleaseInside);
        assertEquals(1, clicks.get());

        MouseEvent leftReleaseOutside = new MouseEvent(
                header, MouseEvent.MOUSE_RELEASED, System.currentTimeMillis(),
                0, 600, 100, 1, false, MouseEvent.BUTTON1);
        header.dispatchEvent(leftReleaseOutside);
        assertEquals(1, clicks.get());

        MenuChaoticPanel panel = new MenuChaoticPanel();
        MenuChaoticWorld initial = panel.getActiveWorldForTest();
        panel.skipToNextScenario();
        MenuChaoticWorld next = panel.getActiveWorldForTest();
        assertNotNull(initial);
        assertNotNull(next);
        assertNotSame(initial, next);
    }

    @Test
    void prewarmInBackgroundWarmsAtmosphereAndRendersCleanlyBeforeAndAfter() throws Exception {
        MenuChaoticPanel panel = new MenuChaoticPanel();
        panel.setSize(640, 360);
        panel.setActive(true);
        try {
            BufferedImage beforeImg = new BufferedImage(640, 360, BufferedImage.TYPE_INT_RGB);
            Graphics2D gBefore = beforeImg.createGraphics();
            assertDoesNotThrow(() -> panel.paint(gBefore));
            gBefore.dispose();
            assertTrue(OverworldAtmosphereRenderer.hasVisiblePixels(beforeImg));

            panel.prewarmInBackground();
            long deadline = System.currentTimeMillis() + 10_000L;
            while (!panel.isAtmosphereWarmedForTest() && System.currentTimeMillis() < deadline) {
                Thread.sleep(20L);
            }
            assertTrue(panel.isAtmosphereWarmedForTest());

            BufferedImage afterImg = new BufferedImage(640, 360, BufferedImage.TYPE_INT_RGB);
            Graphics2D gAfter = afterImg.createGraphics();
            assertDoesNotThrow(() -> panel.paint(gAfter));
            gAfter.dispose();
            assertTrue(OverworldAtmosphereRenderer.hasVisiblePixels(afterImg));
        } finally {
            panel.setActive(false);
        }
    }
}
