package com.grimidk.formicempire.classes.infrasctructure.maps;

import com.grimidk.formicempire.classes.constants.critter.ant.AntSpecies;
import com.grimidk.formicempire.classes.entities.dynasty.Colony;
import com.grimidk.formicempire.classes.entities.dynasty.Dynasty;
import com.grimidk.formicempire.classes.entities.services.dynasty.DynastyNamingService;
import com.grimidk.formicempire.classes.entities.world.FaultLine;
import com.grimidk.formicempire.classes.entities.world.GeographicFeature;
import com.grimidk.formicempire.classes.entities.world.Hex;
import com.grimidk.formicempire.classes.infrasctructure.Savefile;
import com.grimidk.formicempire.classes.infrasctructure.World;
import com.grimidk.formicempire.classes.infrasctructure.i18n.LanguageStrings;
import com.grimidk.formicempire.classes.infrasctructure.managers.SaveManager;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;
import com.grimidk.formicempire.classes.interfaces.game.dialogs.GeneratedMapPreviewDialog;
import com.grimidk.formicempire.classes.interfaces.game.dialogs.WorldBuilderDialog;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SavedMapServiceTest {

    @Test
    void createAndRoundTripMapData(@TempDir Path tempDir) throws IOException {
        World world = new World();
        world.setWorldWidth(6);
        world.setWorldHeight(4);
        world.setHasIceCaps(true);
        world.setIceCapPolarLimit(0.4);
        world.setContinentalLandPercentage(0.5);
        world.setTargetContinentCount(2);
        world.setMinIslandCount(1);
        world.setTectonicPlateCount(4);

        ArrayList<Hex> hexList = new ArrayList<>();
        HashMap<String, Hex> hexMap = new HashMap<>();
        for (int r = 0; r < 4; r++) {
            for (int q = 0; q < 6; q++) {
                Hex h = new Hex();
                h.setQ(q);
                h.setR(r);
                h.setBiome((q % 2 == 0) ? GameConstants.BIOME_PLAINS : GameConstants.BIOME_OCEAN);
                h.setElevation(q + r);
                h.setHydrology(q * 2);
                h.setContinentId((q < 3) ? 1 : 2);
                h.setIsland(q == 5);
                h.setCoastal(q == 2);
                h.setRiverEdge(0, true);
                hexList.add(h);
                hexMap.put(q + "," + r, h);
            }
        }
        world.setHexes(hexList);
        world.linkNeighbors(hexMap);

        SavedMapData data = SavedMapService.createSavedMapData(world, "TestMap");
        assertEquals("TestMap", data.mapName);
        assertEquals(6, data.worldWidth);
        assertEquals(4, data.worldHeight);
        assertEquals(24, data.hexes.size());

        File tempFile = tempDir.resolve("test_map.json").toFile();
        com.google.gson.Gson gson = new com.google.gson.Gson();
        try (java.io.Writer writer = new java.io.FileWriter(tempFile, java.nio.charset.StandardCharsets.UTF_8)) {
            gson.toJson(data, writer);
        }

        SavedMapData loaded = SavedMapService.loadMapData(tempFile);
        assertNotNull(loaded);
        assertEquals("TestMap", loaded.mapName);
        assertEquals(24, loaded.hexes.size());
        assertEquals(world.getHexAt(0, 0).getElevation(), loaded.hexes.get(0).elevation);
        assertEquals(world.getHexAt(0, 0).getHydrology(), loaded.hexes.get(0).hydrology);

        World reconstructed = SavedMapService.buildWorldFromMapData(loaded);
        assertNotNull(reconstructed);
        assertEquals(6, reconstructed.getWorldWidth());
        assertEquals(4, reconstructed.getWorldHeight());
        assertEquals(24, reconstructed.getHexes().size());

        Hex h0 = reconstructed.getHexAt(0, 0);
        assertNotNull(h0);
        assertEquals(GameConstants.BIOME_PLAINS.getId(), h0.getBiome().getId());
        assertEquals(0, h0.getElevation());
        assertEquals(0, h0.getHydrology());
        assertTrue(h0.hasRiverEdge(0));

        Hex h1 = reconstructed.getHexAt(1, 0);
        assertNotNull(h1);
        assertEquals(GameConstants.BIOME_OCEAN.getId(), h1.getBiome().getId());
        assertEquals(1, h1.getElevation());
        assertEquals(2, h1.getHydrology());

        Savefile savefile = new Savefile(1, "TestSave");
        SavedMapService.populateSavefileFromMapData(savefile, loaded);
        assertEquals(6, savefile.getWorldWidth());
        assertEquals(4, savefile.getWorldHeight());
        assertEquals(24, savefile.getWorldHexes().size());
        assertEquals(0, savefile.getWorldHexes().get(0).elevation);
        assertEquals(0, savefile.getWorldHexes().get(0).hydrology);
        assertTrue(savefile.getDynastys().isEmpty());
        assertTrue(savefile.getColonies().isEmpty());
    }

    @Test
    void roundTripsPlacedDynastiesAndColonies() {
        World world = new World();
        world.initializeBlankGrid(8, 4, false, 0);

        Dynasty playerDyn = new Dynasty(1, GameConstants.SPECIES_OMNI.getName(), LanguageStrings.DYNASTY_TITLE_DYNASTY, true, GameConstants.SPECIES_OMNI);
        Colony playerCap = new Colony(1, "Omni Capital", true);
        playerCap.setDynasty(playerDyn);
        playerDyn.addColony(playerCap);
        playerDyn.setCapital(playerCap);

        Colony playerOutpost = new Colony(2, "Omni Outpost", true);
        playerOutpost.setDynasty(playerDyn);
        playerDyn.addColony(playerOutpost);
        world.registerDynasty(playerDyn);

        Dynasty aiDyn = new Dynasty(2, GameConstants.SPECIES_LEAFCUTTER.getName(), LanguageStrings.DYNASTY_TITLE_DYNASTY, false, GameConstants.SPECIES_LEAFCUTTER);
        Colony aiCap = new Colony(3, "Leafcutter Capital", false);
        aiCap.setDynasty(aiDyn);
        aiDyn.addColony(aiCap);
        aiDyn.setCapital(aiCap);
        world.registerDynasty(aiDyn);

        Hex h1 = world.findHex(0, 0);
        Hex h2 = world.findHex(1, 0);
        Hex h3 = world.findHex(-1, 0);
        assertNotNull(h1);
        assertNotNull(h2);
        assertNotNull(h3);
        h1.setColony(playerCap);
        h2.setColony(playerOutpost);
        h3.setColony(aiCap);

        SavedMapData mapData = SavedMapService.createSavedMapData(world, "DynastyMap");
        World rebuilt = SavedMapService.buildWorldFromMapData(mapData);
        assertEquals(2, rebuilt.getDynastys().size());

        Hex rh1 = rebuilt.findHex(0, 0);
        Hex rh2 = rebuilt.findHex(1, 0);
        Hex rh3 = rebuilt.findHex(-1, 0);
        assertNotNull(rh1.getColony());
        assertNotNull(rh2.getColony());
        assertNotNull(rh3.getColony());
        assertTrue(rh1.getColony().isPlayer());
        assertTrue(rh1.getColony().isCapital());
        assertEquals("Omni Capital", rh1.getColony().getName());
        assertEquals(GameConstants.SPECIES_OMNI.getId(), rh1.getColony().getDynasty().getSpecies().getId());

        assertTrue(rh2.getColony().isPlayer());
        assertFalse(rh2.getColony().isCapital());
        assertEquals("Omni Outpost", rh2.getColony().getName());

        assertFalse(rh3.getColony().isPlayer());
        assertTrue(rh3.getColony().isCapital());
        assertEquals("Leafcutter Capital", rh3.getColony().getName());
        assertEquals(GameConstants.SPECIES_LEAFCUTTER.getId(), rh3.getColony().getDynasty().getSpecies().getId());

        Savefile savefile = new Savefile(1, "DynastySave");
        SavedMapService.populateSavefileFromMapData(savefile, mapData);
        assertEquals(2, savefile.getDynastys().size());
        assertEquals(3, savefile.getColonies().size());

        Savefile.SavedDynasty savedPlayerDyn = savefile.getDynastys().stream()
                .filter(d -> d.isPlayer)
                .findFirst().orElse(null);
        assertNotNull(savedPlayerDyn);
        assertEquals(GameConstants.SPECIES_OMNI.getId(), savedPlayerDyn.speciesId);

        Savefile.SavedDynasty savedAiDyn = savefile.getDynastys().stream()
                .filter(d -> !d.isPlayer)
                .findFirst().orElse(null);
        assertNotNull(savedAiDyn);
        assertEquals(GameConstants.SPECIES_LEAFCUTTER.getId(), savedAiDyn.speciesId);
    }

    @Test
    void inferLastStageAndBuilderStagePersistence(@TempDir Path tempDir) throws IOException {
        World world = new World();
        world.initializeBlankGrid(8, 4, false, 0);
        assertEquals(0, SavedMapService.inferLastStage(null, world));

        Hex h = world.findHex(0, 0);
        assertNotNull(h);
        h.setPlateId(1);
        assertEquals(1, SavedMapService.inferLastStage(null, world));

        h.setElevation(5);
        h.setBiome(GameConstants.BIOME_PLAINS);
        assertEquals(2, SavedMapService.inferLastStage(null, world));

        h.setBiome(GameConstants.BIOME_FOREST);
        assertEquals(3, SavedMapService.inferLastStage(null, world));

        GeographicFeature gf = new GeographicFeature(1, GeographicFeature.FeatureType.REGION, "Heartland");
        gf.addHex(h);
        world.addGeographicFeature(gf);
        assertEquals(4, SavedMapService.inferLastStage(null, world));

        Dynasty playerDyn = new Dynasty(1, GameConstants.SPECIES_OMNI.getName(), LanguageStrings.DYNASTY_TITLE_DYNASTY, true, GameConstants.SPECIES_OMNI);
        Colony cap = new Colony(1, "Capital", true);
        cap.setDynasty(playerDyn);
        playerDyn.addColony(cap);
        playerDyn.setCapital(cap);
        world.registerDynasty(playerDyn);
        h.setColony(cap);
        assertEquals(5, SavedMapService.inferLastStage(null, world));

        SavedMapData explicitData = SavedMapService.createSavedMapData(world, "ExplicitStageMap", 2);
        File file = tempDir.resolve("explicit_stage.json").toFile();
        com.google.gson.Gson gson = new com.google.gson.Gson();
        try (java.io.Writer writer = new java.io.FileWriter(file, java.nio.charset.StandardCharsets.UTF_8)) {
            gson.toJson(explicitData, writer);
        }
        SavedMapData loaded = SavedMapService.loadMapData(file);
        assertEquals(Integer.valueOf(2), loaded.builderStage);
        assertEquals(2, SavedMapService.inferLastStage(loaded, SavedMapService.buildWorldFromMapData(loaded)));
    }

    @Test
    void bundledEarthMapsLoadValidSmallAndHugeWorldsWithSplitLabelsAndBiogeographicSpecies() throws IOException {
        SavedMapService.ensureBundledMapsInstalled();

        File smallInstalled = new File(SavedMapService.getSavedMapsDirectory(), "Small Earth.json");
        assertTrue(smallInstalled.isFile());
        SavedMapData smallData = SavedMapService.loadMapData(smallInstalled);
        assertNotNull(smallData);
        assertEquals("Small Earth", smallData.mapName);
        assertEquals(128, smallData.worldWidth);
        assertEquals(64, smallData.worldHeight);
        World smallWorld = SavedMapService.buildWorldFromMapData(smallData);
        assertEquals(8192, smallWorld.getHexes().size());
        assertEquals(5, SavedMapService.inferLastStage(smallData, smallWorld));
        assertEquals(GameConstants.getWorldSpawnableNpcSpecies().size(), smallWorld.getDynastys().size());

        File installed = new File(SavedMapService.getSavedMapsDirectory(), "Earth.json");
        assertTrue(installed.isFile());

        SavedMapData data = SavedMapService.loadMapData(installed);
        assertNotNull(data);
        assertEquals("Earth", data.mapName);
        assertEquals(256, data.worldWidth);
        assertEquals(128, data.worldHeight);

        World world = SavedMapService.buildWorldFromMapData(data);
        assertEquals(32768, world.getHexes().size());
        assertEquals(5, SavedMapService.inferLastStage(data, world));
        assertTrue(world.getDynastys().size() >= GameConstants.getWorldSpawnableNpcSpecies().size() * 2);
        Map<AntSpecies, Integer> speciesCounts = new HashMap<>();
        for (Dynasty d : world.getDynastys()) {
            if (d != null && !d.isPlayer() && d.getSpecies() != null) {
                speciesCounts.merge(d.getSpecies(), 1, Integer::sum);
            }
        }
        for (AntSpecies s : GameConstants.getWorldSpawnableNpcSpecies()) {
            assertTrue(speciesCounts.getOrDefault(s, 0) >= 2,
                    "Huge Earth map must contain at least 2 dynasties for " + s.getName());
        }
        assertTrue(world.getDynastys().stream().noneMatch(Dynasty::isPlayer));
        assertTrue(world.getContinentCount() >= 4);
        assertTrue(world.getIslandCount() >= 15);
        assertFalse(world.getFaultLines().isEmpty());

        boolean hasPeak = false;
        boolean hasRiver = false;
        boolean hasCoastal = false;
        boolean hasSavanna = false;
        for (Hex h : world.getHexes()) {
            if (h == null) continue;
            if (h.getBiome() == GameConstants.BIOME_PEAK) {
                hasPeak = true;
            }
            if (h.getBiome() == GameConstants.BIOME_SAVANNA) {
                hasSavanna = true;
            }
            if (h.getRiverEdgeCount() > 0) {
                hasRiver = true;
            }
            if (h.isCoastal()) {
                hasCoastal = true;
            }
        }
        assertTrue(hasPeak);
        assertTrue(hasSavanna);
        assertTrue(hasRiver);
        assertTrue(hasCoastal);

        boolean checkedTransantarctic = false;
        Set<String> featureNames = new HashSet<>();
        boolean hasSea = false;
        boolean hasRegion = false;
        for (GeographicFeature gf : world.getGeographicFeatures()) {
            featureNames.add(gf.getName());
            if (gf.getType() == GeographicFeature.FeatureType.SEA) {
                hasSea = true;
            }
            if (gf.getType() == GeographicFeature.FeatureType.REGION) {
                hasRegion = true;
            }
            if ("Transantarctic Mountains".equals(gf.getName())) {
                checkedTransantarctic = true;
                assertTrue(gf.size() < 120, "Transantarctic Mountains should exclude flat ice cap hexes, size=" + gf.size());
            }
            if (gf.getType() == GeographicFeature.FeatureType.PENINSULA) {
                assertFalse(gf.getName() != null && gf.getName().matches(".*\\(\\d+[NS],\\s*\\d+[EW]\\)$"),
                        "Unexpected auto-numbered peninsula: " + gf.getName());
            }
        }
        assertTrue(checkedTransantarctic);
        assertTrue(hasSea);
        assertTrue(hasRegion);
        assertTrue(featureNames.contains("Europe"));
        assertTrue(featureNames.contains("Africa"));
        assertTrue(featureNames.contains("Asia"));
        assertTrue(featureNames.contains("Pacific Ocean"));
        assertTrue(featureNames.contains("Atlantic Ocean"));
        assertTrue(featureNames.contains("Indian Ocean"));
        assertFalse(featureNames.contains("Afro-Eurasia"));
        assertFalse(featureNames.contains("World Ocean"));

        Savefile newGameSave = new Savefile(1, "TerraTest");
        newGameSave.setStarterBiomeId(GameConstants.BIOME_PLAINS.getId());
        newGameSave.setStarterDietId(GameConstants.DIET_FUNGIVOROUS.getId());
        SavedMapService.populateSavefileFromMapData(newGameSave, data);
        assertFalse(newGameSave.getGeographicFeatures().isEmpty());

        World playableWorld = new World();
        playableWorld.loadWorld(newGameSave);
        assertTrue(playableWorld.getDynastys().stream().anyMatch(Dynasty::isPlayer));
        assertEquals(world.getDynastys().size() + 1, playableWorld.getDynastys().size());
        assertFalse(playableWorld.getGeographicFeatures().isEmpty());
    }

    @Test
    void seededDynastiesPreserveNonDefaultTitlesAndRandomizeMissingTitles() {
        World editorWorld = new World();
        editorWorld.initializeBlankGrid(8, 4, false, 0);

        DynastyNamingService namingService = new DynastyNamingService();
        Set<String> generatedTitleKeys = new HashSet<>();
        for (int i = 0; i < 30; i++) {
            World sampleWorld = new World();
            sampleWorld.initializeBlankGrid(4, 2, false, 0);
            Dynasty created = WorldBuilderDialog.createEditorDynasty(
                    sampleWorld, GameConstants.SPECIES_FIRE, false, namingService);
            generatedTitleKeys.add(created.getTitleKey());
        }
        assertTrue(generatedTitleKeys.size() > 1);

        Dynasty playerDyn = new Dynasty(1, "Solar Empire", LanguageStrings.DYNASTY_TITLE_EMPIRE, true, GameConstants.SPECIES_OMNI);
        playerDyn.setThemeBase("Solar");
        Colony playerCap = new Colony(1, "Solar Prime", true);
        playerCap.setDynasty(playerDyn);
        playerCap.setCapital(true);
        playerDyn.addColony(playerCap);
        playerDyn.setCapital(playerCap);
        editorWorld.registerDynasty(playerDyn);

        Dynasty aiOne = new Dynasty(2, "Crimson Technocracy", LanguageStrings.DYNASTY_TITLE_TECHNOCRACY, false, GameConstants.SPECIES_FIRE);
        aiOne.setThemeBase("Crimson");
        Colony aiOneCap = new Colony(2, "Crimson Prime", false);
        aiOneCap.setDynasty(aiOne);
        aiOneCap.setCapital(true);
        aiOne.addColony(aiOneCap);
        aiOne.setCapital(aiOneCap);
        editorWorld.registerDynasty(aiOne);

        Dynasty aiTwo = new Dynasty(3, "Amber Union", LanguageStrings.DYNASTY_TITLE_UNION, false, GameConstants.SPECIES_FIRE);
        aiTwo.setThemeBase("Amber");
        Colony aiTwoCap = new Colony(3, "Amber Prime", false);
        aiTwoCap.setDynasty(aiTwo);
        aiTwoCap.setCapital(true);
        aiTwo.addColony(aiTwoCap);
        aiTwo.setCapital(aiTwoCap);
        editorWorld.registerDynasty(aiTwo);

        editorWorld.findHex(0, 0).setColony(playerCap);
        editorWorld.findHex(1, 0).setColony(aiOneCap);
        editorWorld.findHex(2, 0).setColony(aiTwoCap);

        SavedMapData data = SavedMapService.createSavedMapData(editorWorld, "TitledMap");
        World rebuilt = SavedMapService.buildWorldFromMapData(data);
        assertEquals(3, rebuilt.getDynastys().size());
        assertEquals(LanguageStrings.DYNASTY_TITLE_EMPIRE, rebuilt.findHex(0, 0).getColony().getDynasty().getTitleKey());
        assertEquals(LanguageStrings.DYNASTY_TITLE_TECHNOCRACY, rebuilt.findHex(1, 0).getColony().getDynasty().getTitleKey());
        assertEquals(LanguageStrings.DYNASTY_TITLE_UNION, rebuilt.findHex(2, 0).getColony().getDynasty().getTitleKey());

        Savefile savefile = new Savefile(1, "Solar");
        savefile.setPlayerDynastyTitleId(GameConstants.getDynastyTitleByKey(LanguageStrings.DYNASTY_TITLE_EMPIRE).getId());
        SavedMapService.populateSavefileFromMapData(savefile, data);
        assertEquals(3, savefile.getDynastys().size());
        assertTrue(savefile.getDynastys().stream().anyMatch(d -> !d.isPlayer && LanguageStrings.DYNASTY_TITLE_TECHNOCRACY.equals(d.titleKey)));
        assertTrue(savefile.getDynastys().stream().anyMatch(d -> !d.isPlayer && LanguageStrings.DYNASTY_TITLE_UNION.equals(d.titleKey)));

        Set<String> legacyTitles = new HashSet<>();
        for (int i = 0; i < 30; i++) {
            SavedMapData legacyData = new SavedMapData();
            legacyData.worldWidth = 4;
            legacyData.worldHeight = 2;
            for (int r = 0; r < 2; r++) {
                for (int q = 0; q < 4; q++) {
                    SavedMapData.SavedMapHex sh = new SavedMapData.SavedMapHex();
                    sh.q = q;
                    sh.r = r;
                    sh.biomeId = GameConstants.BIOME_PLAINS.getId();
                    if (q == 0 && r == 0) {
                        sh.dynastySpeciesId = GameConstants.SPECIES_FIRE.getId();
                        sh.isPlayerColony = false;
                        sh.isCapitalColony = true;
                        sh.colonyName = "Legacy Fire";
                    }
                    legacyData.hexes.add(sh);
                }
            }
            World legacyRebuilt = SavedMapService.buildWorldFromMapData(legacyData);
            legacyTitles.add(legacyRebuilt.findHex(0, 0).getColony().getDynasty().getTitleKey());
        }
        assertTrue(legacyTitles.size() > 1);
    }

    @Test
    void populateSavefileFromMapDataPreservesFaultVarietyAcrossLoadAndResave(@TempDir Path tempDir) throws IOException {
        SavedMapService.ensureBundledMapsInstalled();
        File installed = new File(SavedMapService.getSavedMapsDirectory(), "Earth.json");
        SavedMapData data = SavedMapService.loadMapData(installed);
        assertNotNull(data);

        Savefile newGameSave = new Savefile(1, "FaultTest");
        newGameSave.setStarterBiomeId(GameConstants.BIOME_PLAINS.getId());
        newGameSave.setStarterDietId(GameConstants.DIET_FUNGIVOROUS.getId());
        SavedMapService.populateSavefileFromMapData(newGameSave, data);

        World playable = new World();
        playable.loadWorld(newGameSave);

        Set<FaultLine.FaultType> seenTypes = EnumSet.noneOf(FaultLine.FaultType.class);
        for (FaultLine fl : playable.getFaultLines()) {
            seenTypes.add(fl.getType());
        }
        assertEquals(EnumSet.allOf(FaultLine.FaultType.class), seenTypes);
        assertEquals(FaultLine.FaultType.CONVERGENT, playable.getFaultTypeBetweenPlates(9, 11));
        assertEquals(FaultLine.FaultType.DIVERGENT, playable.getFaultTypeBetweenPlates(4, 9));
        assertEquals(FaultLine.FaultType.TRANSFORM, playable.getFaultTypeBetweenPlates(1, 8));

        SaveManager saveManager = new SaveManager(tempDir.toFile());
        saveManager.saveWorldToSlotUser(playable, 1);
        Savefile reloadedSave = saveManager.loadSlot(1);
        assertNotNull(reloadedSave);

        World reloadedWorld = new World();
        reloadedWorld.loadWorld(reloadedSave);
        Set<FaultLine.FaultType> reloadedTypes = EnumSet.noneOf(FaultLine.FaultType.class);
        for (FaultLine fl : reloadedWorld.getFaultLines()) {
            reloadedTypes.add(fl.getType());
        }
        assertEquals(EnumSet.allOf(FaultLine.FaultType.class), reloadedTypes);
        assertEquals(FaultLine.FaultType.CONVERGENT, reloadedWorld.getFaultTypeBetweenPlates(9, 11));
        assertEquals(FaultLine.FaultType.DIVERGENT, reloadedWorld.getFaultTypeBetweenPlates(4, 9));
        assertEquals(FaultLine.FaultType.TRANSFORM, reloadedWorld.getFaultTypeBetweenPlates(1, 8));
    }

    @Test
    void loadWorldAppliesCustomGenerationParamsOnFreshRectangularSave() {
        Savefile save = new Savefile(1, "ParamWorld");
        save.setWorldWidth(64);
        save.setWorldHeight(32);
        save.setStarterBiomeId(GameConstants.BIOME_PLAINS.getId());
        save.setStarterDietId(GameConstants.DIET_FUNGIVOROUS.getId());
        save.setWorldGenerationParams(2, 5, 0.30, false, 1.0, 4);

        World world = new World();
        world.loadWorld(save);

        assertEquals(64, world.getWorldWidth());
        assertEquals(32, world.getWorldHeight());
        assertEquals(64 * 32, world.getHexes().size());
        assertFalse(world.hasIceCaps());
        assertTrue(world.getIceCaps().isEmpty());
        assertEquals(2, world.getTargetContinentCount());
        assertEquals(5, world.getMinIslandCount());
        assertEquals(0.30, world.getContinentalLandPercentage(), 0.0001);
        assertEquals(4, world.getTectonicPlateCount());
    }

    @Test
    void resolveUniqueGeneratedMapNameProtectsBundledAndDeduplicates(@TempDir Path tempDir) throws IOException {
        File dir = tempDir.toFile();
        assertEquals("Earth Map", SavedMapService.resolveUniqueGeneratedMapName("Earth", dir));
        assertEquals("Small Earth Map", SavedMapService.resolveUniqueGeneratedMapName("Small Earth", dir));
        assertEquals("Generated Map", SavedMapService.resolveUniqueGeneratedMapName("   ", dir));

        File first = new File(dir, "MyWorld.json");
        assertTrue(first.createNewFile());
        assertEquals("MyWorld (2)", SavedMapService.resolveUniqueGeneratedMapName("MyWorld", dir));

        File second = new File(dir, "MyWorld (2).json");
        assertTrue(second.createNewFile());
        assertEquals("MyWorld (3)", SavedMapService.resolveUniqueGeneratedMapName("MyWorld", dir));
    }

    @Test
    void acceptedPreviewWorldPopulatesSavefileAndSpawnsDynastiesOnLoad() {
        World preview = GeneratedMapPreviewDialog.WorldGenConfig.generatePreviewWorld(
                new GeneratedMapPreviewDialog.WorldGenConfig(32, 2, 4, 30, 12, 4),
                "PreviewSeed");
        assertTrue(preview.getDynastys().isEmpty());

        SavedMapData mapData = SavedMapService.createSavedMapData(preview, "PreviewSeed");
        Savefile normalSave = new Savefile(1, "PreviewPlayer");
        normalSave.setStarterBiomeId(GameConstants.BIOME_PLAINS.getId());
        normalSave.setStarterDietId(GameConstants.DIET_FUNGIVOROUS.getId());
        SavedMapService.populateSavefileFromMapData(normalSave, mapData);

        World loadedNormal = new World();
        loadedNormal.loadWorld(normalSave);
        assertEquals(64, loadedNormal.getWorldWidth());
        assertEquals(32, loadedNormal.getWorldHeight());
        assertTrue(loadedNormal.getDynastys().stream().anyMatch(Dynasty::isPlayer));
        assertTrue(loadedNormal.getDynastys().size() > 1);
        assertEquals(preview.findHex(0, 0).getBiome(), loadedNormal.findHex(0, 0).getBiome());

        Savefile spectatorSave = new Savefile(2, "Spectator");
        spectatorSave.setSpectatorMode(true);
        SavedMapService.populateSavefileFromMapData(spectatorSave, mapData);
        World loadedSpectator = new World();
        loadedSpectator.loadWorld(spectatorSave);
        assertTrue(loadedSpectator.isSpectatorMode());
        assertTrue(loadedSpectator.getDynastys().stream().noneMatch(Dynasty::isPlayer));
        assertFalse(loadedSpectator.getDynastys().isEmpty());
    }

    @Test
    void loadMapDataReadsLegacyUncompressedAndCompressedBitmaskIdentically(@TempDir Path tempDir) throws IOException {
        String legacyJson = "{"
                + "\"mapName\":\"LegacyTest\","
                + "\"createdAt\":123456789,"
                + "\"worldWidth\":4,\"worldHeight\":2,"
                + "\"hexes\":["
                + "{\"q\":0,\"r\":0,\"biomeId\":1,\"elevation\":4,\"hydrology\":2,\"timeOffset\":-1,\"weatherId\":2,"
                + "\"continentId\":1,\"island\":false,\"waterDistance\":1,\"coastal\":true,"
                + "\"riverEdges\":[true,false,true,false,false,true],\"plateId\":3,"
                + "\"faultType\":\"CONVERGENT\",\"faultIntensity\":2},"
                + "{\"q\":1,\"r\":0,\"biomeId\":3,\"elevation\":2,\"riverEdges\":[false,false,false,false,false,false]}"
                + "]"
                + "}";
        File legacyFile = tempDir.resolve("legacy.json").toFile();
        Files.writeString(legacyFile.toPath(), legacyJson, StandardCharsets.UTF_8);

        SavedMapData fromLegacy = SavedMapService.loadMapData(legacyFile);
        assertNotNull(fromLegacy);
        assertEquals(2, fromLegacy.hexes.size());
        SavedMapData.SavedMapHex lh0 = fromLegacy.hexes.get(0);
        assertTrue(lh0.riverEdges[0]);
        assertFalse(lh0.riverEdges[1]);
        assertTrue(lh0.riverEdges[2]);
        assertTrue(lh0.riverEdges[5]);
        assertEquals("CONVERGENT", lh0.faultType);
        assertEquals(2, lh0.faultIntensity);

        File compressedFile = tempDir.resolve("compact.json").toFile();
        SavedMapService.writeCompressedMapFile(fromLegacy, compressedFile);
        assertTrue(compressedFile.length() > 0);
        byte[] prefix = Files.readAllBytes(compressedFile.toPath());
        assertEquals((byte) 0x1f, prefix[0]);
        assertEquals((byte) 0x8b, prefix[1]);

        SavedMapData fromCompressed = SavedMapService.loadMapData(compressedFile);
        assertNotNull(fromCompressed);
        assertEquals(fromLegacy.mapName, fromCompressed.mapName);
        assertEquals(fromLegacy.createdAt, fromCompressed.createdAt);
        assertEquals(fromLegacy.hexes.size(), fromCompressed.hexes.size());
        SavedMapData.SavedMapHex ch0 = fromCompressed.hexes.get(0);
        assertEquals(lh0.q, ch0.q);
        assertEquals(lh0.r, ch0.r);
        assertEquals(lh0.biomeId, ch0.biomeId);
        assertEquals(lh0.elevation, ch0.elevation);
        assertEquals(lh0.coastal, ch0.coastal);
        assertEquals(lh0.plateId, ch0.plateId);
        assertEquals(lh0.faultType, ch0.faultType);
        assertEquals(lh0.faultIntensity, ch0.faultIntensity);
        for (int i = 0; i < 6; i++) {
            assertEquals(lh0.riverEdges[i], ch0.riverEdges[i]);
        }

        SavedMapService.ensureBundledMapsInstalled();
        SavedMapService.ensureBundledMapsInstalled();
    }
}
