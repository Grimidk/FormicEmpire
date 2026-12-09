package com.grimidk.formicempire.classes.infrasctructure.managers;

import com.grimidk.formicempire.classes.constants.critter.ant.AntMod;
import com.grimidk.formicempire.classes.constants.critter.ant.AntModProfile;
import com.grimidk.formicempire.classes.constants.critter.ant.AntModSlot;
import com.grimidk.formicempire.classes.entities.world.Hex;
import com.grimidk.formicempire.classes.entities.critter.Ant;
import com.grimidk.formicempire.classes.entities.dynasty.Colony;
import com.grimidk.formicempire.classes.entities.dynasty.Dynasty;
import com.grimidk.formicempire.classes.entities.hunt.HuntExpedition;
import com.grimidk.formicempire.classes.entities.services.colony.AntModService;
import com.grimidk.formicempire.classes.entities.services.colony.ColonyHuntService;
import com.grimidk.formicempire.classes.entities.services.colony.HuntCreatureCombatService;
import com.grimidk.formicempire.classes.infrasctructure.Engine;
import com.grimidk.formicempire.classes.infrasctructure.Savefile;
import com.grimidk.formicempire.classes.infrasctructure.World;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameUnlocks;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;

import static org.junit.jupiter.api.Assertions.*;

public class SaveManagerTest {

    @Test
    public void testTradeSerializationDeserialization() throws Exception {
        Savefile.SavedTrade st = new Savefile.SavedTrade();
        st.qOrigin = 1; st.rOrigin = 1;
        st.qDest = 2; st.rDest = 2;
        st.isRecurrent = true;
        st.isBilateral = true;
        st.methodId = GameConstants.METHOD_AIR.getId();
        st.isActive = true;
        st.totalHours = 100;
        st.remainingHours = 50;
        st.isReturning = true;

        st.load.put(GameConstants.RESOURCE_PLANT.getId(), 10.0);
        st.returnLoad.put(GameConstants.RESOURCE_MEAT.getId(), 20.0);
        st.transport.put(GameConstants.CLASS_WORKER.getId(), 5);

        // Pending fields
        st.hasPendingUpdate = true;
        st.pendingRecurrent = false;
        st.pendingIsBilateral = false;
        st.pendingMethodId = GameConstants.METHOD_LAND.getId();
        st.pendingLoad.put(GameConstants.RESOURCE_WATER.getId(), 30.0);
        st.pendingReturnLoad.put(GameConstants.RESOURCE_FUNGI.getId(), 40.0); 
        st.pendingTransport.put(GameConstants.CLASS_SOLDIER.getId(), 10);

        List<Savefile.SavedTrade> list = new ArrayList<>();
        list.add(st);

        // 2. Serialize using SaveCodec
        String json = SaveCodec.toJson(list.toArray(new Savefile.SavedTrade[0]));

        // 3. Verify JSON contains new fields
        assertTrue(json.contains("\"isBilateral\":true"), "JSON should contain isBilateral");
        assertTrue(json.contains("\"returnLoad\":"), "JSON should contain returnLoad");
        assertTrue(json.contains("\"pendingIsBilateral\":false"), "JSON should contain pendingIsBilateral");
        assertTrue(json.contains("\"pendingReturnLoad\":"), "JSON should contain pendingReturnLoad");

        // 4. Deserialize using SaveCodec
        Savefile.SavedTrade[] deserializedArr = SaveCodec.fromJson(json, Savefile.SavedTrade[].class);

        assertEquals(1, deserializedArr.length);
        Savefile.SavedTrade result = deserializedArr[0];

        // 5. Verify values
        assertTrue(result.isBilateral);
        assertEquals(20.0, result.returnLoad.get(GameConstants.RESOURCE_MEAT.getId()));
        
        assertTrue(result.hasPendingUpdate);
        assertFalse(result.pendingIsBilateral);
        assertEquals(40.0, result.pendingReturnLoad.get(GameConstants.RESOURCE_FUNGI.getId()));
    }

    @Test
    void modHatchRatesFlatRoundTripThroughColonyJson() throws Exception {
        Savefile.SavedColony sc = new Savefile.SavedColony();
        sc.id = 1;
        sc.name = "ModRates";
        Colony live = new Colony(1, "ModRates", true);
        live.setModHatchRate(GameConstants.CLASS_WORKER, AntModSlot.HEAD, 2, 25f);
        live.setModHatchRate(GameConstants.CLASS_WORKER, AntModSlot.HEAD, AntMod.DIGIT_NONE, 75f);
        live.setModHatchRate(GameConstants.CLASS_SOLDIER, AntModSlot.ABDOMEN, 3, 40f);
        live.setModHatchRate(GameConstants.CLASS_SOLDIER, AntModSlot.ABDOMEN, AntMod.DIGIT_NONE, 60f);
        sc.modHatchRatesFlat = AntModService.flattenModRates(live.getModHatchRates());

        String json = SaveCodec.toJson(sc);
        String workerHeadKey = GameConstants.CLASS_WORKER.getNameKey() + "|HEAD|2";
        assertTrue(json.contains("\"" + workerHeadKey + "\":"),
                "serialized colony should keep pipe keys in modHatchRatesFlat");

        Savefile.SavedColony loaded = SaveCodec.fromJson(json, Savefile.SavedColony.class);
        assertEquals(25.0, loaded.modHatchRatesFlat.get(workerHeadKey));
        assertEquals(40.0, loaded.modHatchRatesFlat.get(
                GameConstants.CLASS_SOLDIER.getNameKey() + "|ABDOMEN|3"));

        Colony colony = new Colony(loaded);
        assertEquals(25f, colony.getModHatchRate(GameConstants.CLASS_WORKER, AntModSlot.HEAD, 2));
        assertEquals(75f, colony.getModHatchRate(
                GameConstants.CLASS_WORKER, AntModSlot.HEAD, AntMod.DIGIT_NONE));
        assertEquals(40f, colony.getModHatchRate(GameConstants.CLASS_SOLDIER, AntModSlot.ABDOMEN, 3));
        assertEquals(60f, colony.getModHatchRate(
                GameConstants.CLASS_SOLDIER, AntModSlot.ABDOMEN, AntMod.DIGIT_NONE));
    }

    @Test
    void colonySymbioticMitesRoundTripThroughJson() throws Exception {
        Savefile.SavedColony sc = new Savefile.SavedColony();
        sc.id = 1;
        sc.name = "Test";
        sc.symbioticMites = 7;
        sc.aphids = 3;
        sc.dermestids = 2;

        String json = SaveCodec.toJson(sc);
        assertTrue(json.contains("\"symbioticMites\":7"));

        Savefile.SavedColony loaded = SaveCodec.fromJson(json, Savefile.SavedColony.class);
        assertEquals(7, loaded.symbioticMites);

        Dynasty dynasty = new Dynasty(1, "Test", true, GameConstants.SPECIES_OMNI);
        dynasty.unlockUpgrade(GameUnlocks.ROLE_CATCHER);
        Colony colony = new Colony(loaded);
        dynasty.addColony(colony);
        assertEquals(7, colony.getSymbioticMites());
    }

    @Test
    void colonyKnownHuntTargetsRoundTripThroughJson() throws Exception {
        Savefile.SavedColony sc = new Savefile.SavedColony();
        sc.id = 1;
        sc.name = "HuntColony";
        sc.nextHuntTargetId = 4;
        sc.knownHuntTargets.add(new Savefile.SavedHuntTarget(
                2,
                GameConstants.TYPE_COCKROACH.getId(),
                120,
                80,
                15,
                0));
        sc.knownHuntTargets.add(new Savefile.SavedHuntTarget(
                3,
                GameConstants.TYPE_COCKROACH.getId(),
                140,
                90,
                18,
                22));

        String json = SaveCodec.toJson(sc);
        assertTrue(json.contains("\"nextHuntTargetId\":4"));
        assertTrue(json.contains("\"knownHuntTargets\":"));

        Savefile.SavedColony loaded = SaveCodec.fromJson(json, Savefile.SavedColony.class);
        assertEquals(4, loaded.nextHuntTargetId);
        assertEquals(2, loaded.knownHuntTargets.size());
        assertEquals(120, loaded.knownHuntTargets.get(0).overworldX);
        assertEquals(22, loaded.knownHuntTargets.get(1).escapeWorldDay);

        Colony colony = new Colony(loaded);
        assertEquals(4, colony.getNextHuntTargetIdSeed());
        assertEquals(2, colony.getKnownHuntTargets().size());
        assertEquals(GameConstants.TYPE_COCKROACH, colony.getKnownHuntTargets().get(0).getSpecies());
        assertEquals(140, colony.getKnownHuntTargets().get(1).getOverworldX());
    }

    @Test
    void colonyActiveHuntExpeditionRoundTripThroughJson() throws Exception {
        Savefile.SavedColony sc = new Savefile.SavedColony();
        sc.id = 1;
        sc.name = "HuntExpeditionColony";
        sc.nextHuntTargetId = 3;
        sc.knownHuntTargets.add(new Savefile.SavedHuntTarget(
                2,
                GameConstants.TYPE_COCKROACH.getId(),
                120,
                80,
                15,
                0));
        Savefile.SavedHuntExpedition expedition = new Savefile.SavedHuntExpedition(
                2,
                "FIGHTING",
                0f,
                6f,
                420f,
                9,
                1);
        expedition.party.add(new Savefile.SavedHuntPartyMember(
                GameConstants.CLASS_SOLDIER.getId(),
                AntModProfile.STANDARD_CODE,
                GameConstants.ROLE_HUNTER.getId(),
                0,
                100,
                75f,
                100f));
        sc.activeHuntExpeditions.add(expedition);
        sc.activeHuntExpedition = expedition;

        String json = SaveCodec.toJson(sc);
        assertTrue(json.contains("\"activeHuntExpeditions\":"));
        assertTrue(json.contains("\"activeHuntExpedition\":"));
        assertTrue(json.contains("\"phase\":\"FIGHTING\""));

        Savefile.SavedColony loaded = SaveCodec.fromJson(json, Savefile.SavedColony.class);
        assertEquals(1, loaded.activeHuntExpeditions.size());
        assertEquals(2, loaded.activeHuntExpeditions.get(0).targetId);
        assertEquals("FIGHTING", loaded.activeHuntExpeditions.get(0).phase);
        assertEquals(420f, loaded.activeHuntExpeditions.get(0).bugHealth, 0.01f);
        assertEquals(1, loaded.activeHuntExpeditions.get(0).party.size());
        assertNotNull(loaded.activeHuntExpedition);
        assertEquals(2, loaded.activeHuntExpedition.targetId);

        Colony colony = new Colony(1, "HuntExpeditionColony", true);
        colony.setNextHuntTargetIdSeed(loaded.nextHuntTargetId);
        colony.getKnownHuntTargets().addAll(
                loaded.knownHuntTargets.stream()
                        .map(target -> new com.grimidk.formicempire.classes.entities.hunt.KnownHuntTarget(
                                target.id,
                                target.speciesId,
                                target.overworldX,
                                target.overworldY,
                                target.discoveredWorldDay,
                                target.escapeWorldDay))
                        .toList());
        Ant soldier = AntModService.createAnt(colony, GameConstants.CLASS_SOLDIER, AntModProfile.standard());
        soldier.setRole(GameConstants.ROLE_HUNTER);
        colony.getSoldiers().add(soldier);
        ColonyHuntService.restoreExpeditionsFromSave(colony, loaded);
        assertEquals(1, colony.getActiveHuntExpeditions().size());
        assertEquals(HuntExpedition.Phase.FIGHTING, colony.getHuntExpeditionForTarget(2).getPhase());
        assertEquals(1, colony.getHuntExpeditionForTarget(2).getParty().size());
        assertNotNull(HuntCreatureCombatService.getState(colony, 2));
        assertEquals(420f, HuntCreatureCombatService.getState(colony, 2).getBugHealth(), 0.01f);
        assertEquals(1, HuntCreatureCombatService.getState(colony, 2).livingHunters().size());
    }

    @Test
    void warArrayDeserializationPreservesSecondRecord() throws Exception {
        Savefile.SavedWar first = new Savefile.SavedWar();
        first.id = 1;
        first.dynastyIdA = 1;
        first.dynastyIdB = 2;
        first.startedWorldMonth = 10;
        first.declaredByDynastyId = 1;
        first.displayName = "First War";
        first.endedWorldMonth = 12;
        first.winnerDynastyId = 1;
        first.conclusionKey = "WAR_CONCLUSION_PEACE_TREATY";
        first.dynastyNameA = "Alpha Dynasty";
        first.dynastyNameB = "Beta Dynasty";
        first.winnerDynastyName = "Alpha Dynasty";

        Savefile.SavedWar second = new Savefile.SavedWar();
        second.id = 2;
        second.dynastyIdA = 1;
        second.dynastyIdB = 15;
        second.startedWorldMonth = 47;
        second.declaredByDynastyId = 1;
        second.displayName = "First Grim - Vine War";
        second.endedWorldMonth = 47;
        second.winnerDynastyId = 1;
        second.conclusionKey = "WAR_CONCLUSION_ABSOLUTE_VICTORY";
        second.dynastyNameA = "Grim Dynasty";
        second.dynastyNameB = "Vine Dynasty";
        second.winnerDynastyName = "Grim Dynasty";

        String json = SaveCodec.toJson(new Savefile.SavedWar[]{first, second});
        Savefile.SavedWar[] loaded = SaveCodec.fromJson(json, Savefile.SavedWar[].class);

        assertEquals(2, loaded.length);
        assertEquals("First Grim - Vine War", loaded[1].displayName);
        assertEquals(15, loaded[1].dynastyIdB);
        assertEquals(1, loaded[1].winnerDynastyId);
    }

    @Test
    void rebellionWarFlagSurvivesWarJsonRoundTrip() throws Exception {
        Savefile.SavedWar war = new Savefile.SavedWar();
        war.id = 9;
        war.dynastyIdA = 1;
        war.dynastyIdB = 2;
        war.startedWorldMonth = 3;
        war.declaredByDynastyId = 1;
        war.displayName = "First Crystal Rebellion";
        war.militaryPowerAtStartA = 100;
        war.militaryPowerAtStartB = 80;
        war.rebellionWar = true;

        String json = SaveCodec.toJson(new Savefile.SavedWar[]{war});
        Savefile.SavedWar[] loaded = SaveCodec.fromJson(json, Savefile.SavedWar[].class);

        assertEquals(1, loaded.length);
        assertTrue(loaded[0].rebellionWar);
        assertEquals("First Crystal Rebellion", loaded[0].displayName);
    }

    @Test
    void rebellionDynastyFieldsSurviveDynastyJsonRoundTrip() throws Exception {
        String json = "{"
                + "\"id\":5,"
                + "\"name\":\"Crystal Dynasty\","
                + "\"titleKey\":\"DYNASTY_TITLE_DYNASTY\","
                + "\"isPlayer\":true,"
                + "\"isDefeated\":false,"
                + "\"rank\":\"Ant\","
                + "\"speciesId\":1,"
                + "\"originDynastyId\":0,"
                + "\"activeRebellionDynastyId\":12,"
                + "\"pendingRebellionResponseFromId\":12"
                + "}";

        Savefile.SavedDynasty loaded = SaveCodec.fromJson(json, Savefile.SavedDynasty.class);

        assertEquals(12, loaded.activeRebellionDynastyId);
        assertEquals(12, loaded.pendingRebellionResponseFromId);
        assertEquals(0, loaded.originDynastyId);
    }

    @Test
    void automatedSubtypeRatesAppearInColonyJson() throws Exception {
        Dynasty dynasty = new Dynasty(1, "Test", true, GameConstants.SPECIES_OMNI);
        dynasty.unlockUpgrade(GameUnlocks.TYPE_WORKER);
        dynasty.unlockUpgrade(GameUnlocks.TYPE_SOLDIER);
        dynasty.unlockUpgrade(GameUnlocks.TYPE_MAJOR);
        dynasty.unlockUpgrade(GameUnlocks.TYPE_PRINCESS);
        dynasty.unlockUpgrade(GameUnlocks.ASSIMILATED_HONEYPOT);
        dynasty.unlockUpgrade(GameUnlocks.ASSIMILATED_TRAPJAW);
        dynasty.unlockUpgrade(GameUnlocks.ASSIMILATED_DOORHEAD);
        dynasty.unlockUpgrade(GameUnlocks.ASSIMILATED_STINGING);
        Colony colony = new Colony(1, "C", true);
        dynasty.addColony(colony);
        colony.setAutomationEnabled(true);
        colony.setMushrooms(15000);
        colony.setWater(2500);
        colony.getPopulationService().runHatching(colony);

        assertTrue(colony.getModHatchRate(GameConstants.CLASS_WORKER, AntModSlot.ABDOMEN, 3) > 0f,
                "automation should set honeypot worker rate before save");

        Savefile.SavedColony sc = new Savefile.SavedColony();
        sc.id = 1;
        sc.name = "C";
        sc.modHatchRatesFlat = AntModService.flattenModRates(colony.getModHatchRates());

        String json = SaveCodec.toJson(sc);
        String honeypotKey = GameConstants.CLASS_WORKER.getNameKey() + "|ABDOMEN|3";
        assertTrue(json.contains("\"" + honeypotKey + "\":"), json);

        Savefile.SavedColony loaded = SaveCodec.fromJson(json, Savefile.SavedColony.class);
        Colony restored = new Colony(loaded);
        assertEquals(50f, restored.getModHatchRate(GameConstants.CLASS_WORKER, AntModSlot.ABDOMEN, 3));
    }

    @Test
    void playerSaveSummaryUsesActiveOrCapitalNotLastSatellite() throws Exception {
        World world = new World();
        Engine engine = new Engine();
        world.setEngine(engine);

        Dynasty dynasty = new Dynasty(1, "Test", true, GameConstants.SPECIES_OMNI);
        dynasty.getStarterService().initializeDynasty(dynasty);

        Colony capital = new Colony(1, "Capital", true);
        capital.setCapital(true);
        dynasty.setCapital(capital);
        dynasty.addColony(capital);
        capital.setDynasty(dynasty);
        capital.setActive(true);
        for (int i = 0; i < 50; i++) {
            capital.getWorkers().add(new Ant(capital, GameConstants.CLASS_WORKER));
        }

        Colony satellite = new Colony(2, "Satellite", true);
        dynasty.addColony(satellite);
        satellite.setDynasty(dynasty);
        satellite.setActive(false);
        satellite.getQueens().add(new Ant(satellite, GameConstants.CLASS_QUEEN));

        Hex capitalHex = new Hex();
        capitalHex.setQ(0);
        capitalHex.setR(0);
        capitalHex.setColony(capital);
        Hex satelliteHex = new Hex();
        satelliteHex.setQ(1);
        satelliteHex.setR(0);
        satelliteHex.setColony(satellite);

        world.registerDynasty(dynasty);
        world.getHexes().add(capitalHex);
        world.getHexes().add(satelliteHex);

        Savefile save = new Savefile(1, "test");
        SaveManager saveManager = new SaveManager();
        Method populate = SaveManager.class.getDeclaredMethod(
                "populateSavefileFromGame", Savefile.class, World.class, Engine.class);
        populate.setAccessible(true);
        populate.invoke(saveManager, save, world, engine);

        assertEquals(capital.getId(), save.getColonyId());
        assertEquals(capital.getName(), save.getColonyName());
        assertTrue(save.getTotalAnts() > satellite.getAntTotal());
        assertTrue(save.getWorkers() > 0);
    }

    @Test
    void antAgeCountsRoundTripThroughColonyJson() throws Exception {
        Savefile.SavedColony sc = new Savefile.SavedColony();
        sc.id = 1;
        sc.name = "AgeColony";
        sc.workers = 3;
        sc.soldiers = 2;
        sc.workerAges.put("15", 2);
        sc.workerAges.put("30", 1);
        sc.soldierAges.put("50", 2);

        String json = SaveCodec.toJson(sc);
        assertTrue(json.contains("\"workerAges\":"));
        assertTrue(json.contains("\"soldierAges\":"));

        Savefile.SavedColony loaded = SaveCodec.fromJson(json, Savefile.SavedColony.class);

        assertEquals(2, loaded.workerAges.get("15"));
        assertEquals(1, loaded.workerAges.get("30"));
        assertEquals(2, loaded.soldierAges.get("50"));

        Colony colony = new Colony(loaded);
        assertEquals(3, colony.getWorkers().size());
        assertEquals(2, colony.getSoldiers().size());
        assertEquals(15, colony.getWorkers().get(0).getAge());
        assertEquals(15, colony.getWorkers().get(1).getAge());
        assertEquals(30, colony.getWorkers().get(2).getAge());
        assertEquals(50, colony.getSoldiers().get(0).getAge());
        assertEquals(50, colony.getSoldiers().get(1).getAge());
        assertEquals(20.0, colony.getAverageAntAge(GameConstants.CLASS_WORKER), 0.0001);
        assertEquals(50.0, colony.getAverageAntAge(GameConstants.CLASS_SOLDIER), 0.0001);
    }

    @Test
    void colonyWithoutQueenOnLoadGetsFreeQueenAndZeroDays() {
        Savefile.SavedColony sc = new Savefile.SavedColony();
        sc.id = 1;
        sc.name = "QueenlessColony";
        sc.queens = 0;
        sc.daysWithoutQueen = 6;
        sc.workers = 10;

        Colony colony = new Colony(sc);
        assertEquals(1, colony.getQueens().size());
        assertEquals(0, colony.getDaysWithoutQueen());
        assertEquals(GameConstants.CLASS_QUEEN, colony.getQueens().get(0).getAntClass());
    }

    @Test
    void isPlayerDynastyAboutToDieWithoutQueenDetection() {
        Dynasty playerDynasty = new Dynasty(1, "PlayerDynasty", true, GameConstants.SPECIES_OMNI);
        Colony colony = new Colony(1, "PlayerCapital", true);
        playerDynasty.addColony(colony);
        colony.setDynasty(playerDynasty);

        colony.getQueens().clear();
        colony.setDaysWithoutQueen(0);
        assertTrue(SaveManager.isDynastyAboutToDieWithoutQueen(playerDynasty));

        Ant queen = new Ant(colony, GameConstants.CLASS_QUEEN);
        colony.getQueens().add(queen);
        assertFalse(SaveManager.isDynastyAboutToDieWithoutQueen(playerDynasty));

        colony.getQueens().clear();
        colony.setDaysWithoutQueen(6);
        assertTrue(SaveManager.isDynastyAboutToDieWithoutQueen(playerDynasty));
    }

    @Test
    void savedHexDisasterFieldsRoundTripThroughHexJson() throws Exception {
        Savefile.SavedHex sh = new Savefile.SavedHex(2, -1, GameConstants.BIOME_BURNT_FOREST.getId(), false, 1, 1);
        sh.disasterTypeId = GameConstants.DISASTER_WILDFIRE.getId();
        sh.disasterAgeHours = 7;

        List<Savefile.SavedHex> input = new ArrayList<>();
        input.add(sh);

        String json = SaveCodec.toJson(input.toArray(new Savefile.SavedHex[0]));

        assertTrue(json.contains("\"disasterTypeId\":" + GameConstants.DISASTER_WILDFIRE.getId()));
        assertTrue(json.contains("\"disasterAgeHours\":7"));

        Savefile.SavedHex[] loaded = SaveCodec.fromJson(json, Savefile.SavedHex[].class);

        assertEquals(1, loaded.length);
        assertEquals(GameConstants.DISASTER_WILDFIRE.getId(), loaded[0].disasterTypeId);
        assertEquals(7, loaded[0].disasterAgeHours);
    }

    @Test
    void saveAutosaveWritesReadableFileAsynchronously(@TempDir Path tempDir) throws Exception {
        Engine engine = new Engine();
        World world = new World();
        world.setEngine(engine);
        world.setSaveSlotId(1);
        world.setYear(2);
        world.setMonth(4);
        world.setDay(9);

        Dynasty player = new Dynasty(1, "AsyncDyn", true, GameConstants.SPECIES_OMNI);
        Colony capital = new Colony(1, "AsyncCap", true);
        player.addColony(capital);
        player.setCapital(capital);
        capital.setDynasty(player);
        capital.getQueens().add(new Ant(capital, GameConstants.CLASS_QUEEN));

        Hex hex = new Hex(GameConstants.BIOME_PLAINS, capital, null, null, null, null, null, null);
        hex.setQ(0);
        hex.setR(0);
        world.setHexes(new ArrayList<>(List.of(hex)));
        world.registerDynasty(player);

        SaveManager manager = new SaveManager(tempDir.toFile());
        manager.saveAutosave(world, engine);

        Field execField = SaveManager.class.getDeclaredField("SHARED_EXECUTOR");
        execField.setAccessible(true);
        ExecutorService executor = (ExecutorService) execField.get(null);
        executor.submit(() -> {}).get();

        File autosaveFile = manager.getSlotFile(1, "autosave");
        assertTrue(autosaveFile.exists());
        assertTrue(autosaveFile.length() > 0);
        Savefile loaded = SaveCodec.read(autosaveFile);
        assertNotNull(loaded);
        assertEquals(1, loaded.getId());
        assertEquals(2, loaded.getYear());
        assertEquals(4, loaded.getMonth());
        assertEquals(9, loaded.getDay());
    }

    @Test
    public void testLastPlayedSlotIdPersistsAndClampsOutOfRange(@TempDir Path tempDir) {
        SaveManager manager = new SaveManager(tempDir.toFile());
        Engine writer = new Engine();
        writer.setLastPlayedSlotId(7);
        manager.saveSettings(writer);

        Engine reader = new Engine();
        reader.setLastPlayedSlotId(0);
        manager.loadSettings(reader);
        assertEquals(7, reader.getLastPlayedSlotId());

        reader.setLastPlayedSlotId(-1);
        assertEquals(0, reader.getLastPlayedSlotId());
        reader.setLastPlayedSlotId(0);
        assertEquals(0, reader.getLastPlayedSlotId());
        reader.setLastPlayedSlotId(SaveManager.MAX_SAVE_SLOTS + 1);
        assertEquals(0, reader.getLastPlayedSlotId());
    }

    @Test
    public void testHasAnySaveSlotAndResolveContinueSlotId(@TempDir Path tempDir) throws Exception {
        SaveManager manager = new SaveManager(tempDir.toFile());
        assertFalse(manager.hasAnySaveSlot());
        assertEquals(0, manager.resolveContinueSlotId(0));
        assertEquals(0, manager.resolveContinueSlotId(3));

        Savefile slot10 = new Savefile(SaveManager.MAX_SAVE_SLOTS, "Tenth");
        manager.saveUserSlot(slot10);
        assertTrue(manager.hasAnySaveSlot());
        assertEquals(SaveManager.MAX_SAVE_SLOTS, manager.resolveContinueSlotId(0));

        Thread.sleep(15);
        Savefile slot4 = new Savefile(4, "Fourth");
        manager.saveUserSlot(slot4);

        assertEquals(SaveManager.MAX_SAVE_SLOTS, manager.resolveContinueSlotId(SaveManager.MAX_SAVE_SLOTS));
        assertEquals(4, manager.resolveContinueSlotId(0));
        assertEquals(4, manager.resolveContinueSlotId(2));

        manager.deleteSlot(4);
        assertEquals(SaveManager.MAX_SAVE_SLOTS, manager.resolveContinueSlotId(4));
    }

    @Test
    public void testAutoSaveGeneratedMapsDefaultsTrueAndPersists(@TempDir Path tempDir) {
        Engine defaults = new Engine();
        assertTrue(defaults.isAutoSaveGeneratedMaps());

        SaveManager manager = new SaveManager(tempDir.toFile());
        Engine writer = new Engine();
        writer.setAutoSaveGeneratedMaps(false);
        manager.saveSettings(writer);

        Engine reader = new Engine();
        assertTrue(reader.isAutoSaveGeneratedMaps());
        manager.loadSettings(reader);
        assertFalse(reader.isAutoSaveGeneratedMaps());
    }
}
