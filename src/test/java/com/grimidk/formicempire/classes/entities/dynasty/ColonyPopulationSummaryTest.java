package com.grimidk.formicempire.classes.entities.dynasty;

import com.grimidk.formicempire.classes.constants.critter.ant.AntClass;
import com.grimidk.formicempire.classes.constants.critter.ant.AntModProfile;
import com.grimidk.formicempire.classes.entities.critter.Ant;
import com.grimidk.formicempire.classes.entities.services.colony.AntModService;
import com.grimidk.formicempire.classes.entities.services.colony.ColonyJobRules;
import com.grimidk.formicempire.classes.entities.services.colony.ColonyLabourService;
import com.grimidk.formicempire.classes.entities.services.colony.ColonyMilitaryService;
import com.grimidk.formicempire.classes.entities.services.colony.ColonyPopulationService;
import com.grimidk.formicempire.classes.entities.services.dynasty.DynastyStatService;
import com.grimidk.formicempire.classes.entities.services.world.WorldDisasterService;
import com.grimidk.formicempire.classes.entities.world.Hex;
import com.grimidk.formicempire.classes.infrasctructure.Engine;
import com.grimidk.formicempire.classes.infrasctructure.Savefile;
import com.grimidk.formicempire.classes.infrasctructure.World;
import com.grimidk.formicempire.classes.infrasctructure.managers.SaveManager;
import com.grimidk.formicempire.classes.infrasctructure.managers.TradeManager;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameUnlocks;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ColonyPopulationSummaryTest {

    @Test
    void summarizedLifecycleMatchesCoreMechanicsWithoutMaterializing() {
        Dynasty dynasty = new Dynasty(1, "SummaryDyn", false, GameConstants.SPECIES_OMNI);
        dynasty.unlockUpgrade(GameUnlocks.TYPE_EGG);
        dynasty.unlockUpgrade(GameUnlocks.ROLE_LAYER);
        dynasty.unlockUpgrade(GameUnlocks.ROLE_NURSE);
        dynasty.unlockUpgrade(GameUnlocks.ROLE_GRAVER);
        dynasty.unlockUpgrade(GameUnlocks.TYPE_SOLDIER);
        dynasty.unlockUpgrade(GameUnlocks.TYPE_PRINCESS);
        dynasty.unlockUpgrade(GameUnlocks.ROLE_BREEDER);
        dynasty.unlockUpgrade(GameUnlocks.ASSIMILATED_MULTIQUEEN);

        Colony colony = new Colony(1, "CohortNest", false);
        dynasty.addColony(colony);
        colony.unlockBuilding(GameUnlocks.BUILDING_COMPOSTER);
        colony.unlockBuilding(GameUnlocks.ROYAL_CHAMBER_2);

        Ant queen = new Ant(colony, GameConstants.CLASS_QUEEN);
        queen.setAge(10);
        colony.getQueens().add(queen);
        colony.setPeaceAssignedRoleCount(GameConstants.ROLE_LAYER, 1);
        colony.setPeaceAssignedRoleCount(GameConstants.ROLE_NURSE, 20);
        colony.setPeaceAssignedRoleCount(GameConstants.ROLE_GRAVER, 2);

        for (int i = 0; i < 10; i++) {
            Ant w = AntModService.createAnt(colony, GameConstants.CLASS_WORKER, AntModProfile.of(2, 1, 1, 1));
            w.setAge(5);
            colony.getWorkers().add(w);
        }
        for (int i = 0; i < 4; i++) {
            Ant s = new Ant(colony, GameConstants.CLASS_SOLDIER);
            s.setAge(12);
            colony.getSoldiers().add(s);
        }

        int materializedConsumption = colony.getStatsService().getTotalConsumption(colony);
        double materializedAvgWorkerAge = colony.getAverageAntAge(GameConstants.CLASS_WORKER);
        int materializedPower = ColonyMilitaryService.computeMilitaryPower(colony);

        assertTrue(colony.summarizePopulationIfEligible());
        assertTrue(colony.isPopulationSummarized());
        assertFalse(colony.getWorkers() instanceof CopyOnWriteArrayList<?>);
        assertEquals(15, colony.getAntTotal());
        assertEquals(materializedConsumption, colony.getTotalConsumption());
        assertEquals(materializedAvgWorkerAge, colony.getAverageAntAge(GameConstants.CLASS_WORKER), 0.0001);
        ColonyMilitaryService.refreshColonyMilitaryPower(colony);
        assertEquals(materializedPower, colony.getMilitaryPower());
        assertTrue(colony.isPopulationSummarized());

        ColonyJobRules.applyHourlyLaying(colony);
        assertTrue(colony.getEggs().size() > 0);
        assertTrue(colony.isPopulationSummarized());

        ColonyPopulationService pop = colony.getPopulationService();
        int growth = colony.getStatsService().getGrowthTime(colony);
        for (int d = 0; d < growth; d++) {
            pop.runAging(colony);
            pop.runHatching(colony);
        }
        assertTrue(colony.getLarvae().size() > 0 || colony.getPupae().size() > 0 || colony.getWorkers().size() > 10);
        assertTrue(colony.isPopulationSummarized());

        colony.getPopulationSummary().addAnts(GameConstants.CLASS_WORKER, 5, 100_000, AntModProfile.STANDARD_CODE);
        int beforeDeaths = colony.getTotalDeaths();
        pop.runAging(colony);
        assertEquals(beforeDeaths + 5, colony.getTotalDeaths());
        assertEquals(5, colony.getDeadAnts().size());
        assertTrue(colony.isPopulationSummarized());

        ColonyJobRules.applyDailyComposting(colony);
        assertEquals(0, colony.getDeadAnts().size());
        assertTrue(colony.getMushrooms() > 0);
        assertTrue(colony.isPopulationSummarized());

        colony.getPopulationSummary().addAnts(GameConstants.CLASS_DRONE, 2, 10, AntModProfile.STANDARD_CODE);
        colony.getPopulationSummary().addAnts(GameConstants.CLASS_PRINCESS, 2, 10, AntModProfile.of(2, 1, 1, 1).getCode());
        assertTrue(ColonyLabourService.meetsNuptialRequirements(colony));
        new ColonyLabourService().runNuptial(colony, null, null);
        assertEquals(0, colony.getDrones().size());
        assertEquals(0, colony.getPrincesses().size());
        assertEquals(3, colony.getQueens().size());
        assertTrue(colony.isPopulationSummarized());
    }

    @Test
    void cohortTradeReservationAndMaterializeRebindingWorkTogether() {
        World world = new World();
        Dynasty dynasty = new Dynasty(1, "TradeDyn", false, GameConstants.SPECIES_OMNI);
        TradeManager tradeManager = new TradeManager();
        dynasty.bindTradeManager(tradeManager);
        world.registerDynasty(dynasty);
        Colony origin = new Colony(1, "Origin", false);
        Colony dest = new Colony(2, "Dest", false);
        dynasty.addColony(origin);
        dynasty.addColony(dest);
        origin.setMushrooms(500);
        origin.getWorkers().add(new Ant(origin, GameConstants.CLASS_WORKER));
        origin.getWorkers().add(new Ant(origin, GameConstants.CLASS_WORKER));
        origin.getWorkers().add(new Ant(origin, GameConstants.CLASS_WORKER));
        origin.getQueens().add(new Ant(origin, GameConstants.CLASS_QUEEN));

        Hex h1 = new Hex(GameConstants.BIOME_PLAINS, origin, null, null, null, null, null, null);
        h1.setQ(0);
        h1.setR(0);
        Hex h2 = new Hex(GameConstants.BIOME_PLAINS, dest, null, null, null, null, null, null);
        h2.setQ(1);
        h2.setR(0);
        origin.setHostHex(h1);
        dest.setHostHex(h2);

        Trade trade = new Trade(
                h1, h2,
                Map.of(GameConstants.RESOURCE_FUNGI, 50.0),
                null,
                Map.of(GameConstants.CLASS_WORKER, 2),
                false, false, GameConstants.METHOD_LAND);
        tradeManager.addTrade(trade);

        assertTrue(origin.summarizePopulationIfEligible());
        assertTrue(trade.startTrip());
        assertTrue(origin.isPopulationSummarized());
        assertEquals(2, origin.getPopulationSummary().getOnTradeCount(GameConstants.CLASS_WORKER));
        assertEquals(1, origin.getPopulationSummary().getAvailableForTrade(GameConstants.CLASS_WORKER));
        assertTrue(trade.hasSufficientLiveEscorts());

        origin.setActive(true);
        assertFalse(origin.isPopulationSummarized());
        assertTrue(origin.getWorkers() instanceof CopyOnWriteArrayList<?>);
        assertEquals(2, trade.getAntsOnTrip().size());
        assertTrue(trade.getAntsOnTrip().stream().allMatch(Ant::isOnTrade));

        while (trade.isActive()) {
            trade.tick();
        }
        assertEquals(0, trade.getAntsOnTrip().size());
        origin.setActive(false);
        assertTrue(origin.isPopulationSummarized());
    }

    @Test
    void saveAndLoadKeepsInactiveColonySummarizedWithExactAgeAndModFidelity(@TempDir Path tempDir) throws Exception {
        World world = new World();
        Dynasty playerDynasty = new Dynasty(1, "PlayerDyn", true, GameConstants.SPECIES_OMNI);
        world.registerDynasty(playerDynasty);
        Colony playerColony = new Colony(1, "PlayerNest", true);
        playerDynasty.addColony(playerColony);
        playerColony.setAge(10);
        playerColony.getQueens().add(new Ant(playerColony, GameConstants.CLASS_QUEEN));

        Dynasty dynasty = new Dynasty(2, "SaveDyn", false, GameConstants.SPECIES_OMNI);
        world.registerDynasty(dynasty);
        Colony colony = new Colony(2, "SavedCohort", false);
        dynasty.addColony(colony);
        colony.setAge(10);

        Ant q = new Ant(colony, GameConstants.CLASS_QUEEN);
        q.setAge(45);
        colony.getQueens().add(q);

        Ant w1 = AntModService.createAnt(colony, GameConstants.CLASS_WORKER, AntModProfile.standard());
        w1.setAge(15);
        Ant w2 = AntModService.createAnt(colony, GameConstants.CLASS_WORKER, AntModProfile.of(2, 1, 1, 1));
        w2.setAge(30);
        colony.getWorkers().add(w1);
        colony.getWorkers().add(w2);

        Hex playerHex = new Hex(GameConstants.BIOME_PLAINS, playerColony, null, null, null, null, null, null);
        playerHex.setQ(0);
        playerHex.setR(0);
        Hex hex = new Hex(GameConstants.BIOME_PLAINS, colony, null, null, null, null, null, null);
        hex.setQ(1);
        hex.setR(0);
        world.setHexes(new java.util.ArrayList<>(List.of(playerHex, hex)));
        world.changeActiveHex(playerHex);
        colony.setActive(false);
        assertTrue(colony.summarizePopulationIfEligible());

        SaveManager saveManager = new SaveManager(tempDir.toFile());
        saveManager.saveWorldToSlotUser(world, 1, "cohort");
        assertTrue(colony.isPopulationSummarized());

        Savefile loaded = saveManager.loadSlot(1);
        World restored = new World();
        restored.loadWorld(loaded);
        Colony restoredColony = restored.findDynastyById(2).getColonies().get(0);
        assertTrue(restoredColony.isPopulationSummarized());
        assertEquals(2, restoredColony.getWorkers().size());
        assertEquals(22.5, restoredColony.getAverageAntAge(GameConstants.CLASS_WORKER), 0.0001);

        assertEquals(15, restoredColony.getWorkers().get(0).getAge());
        assertFalse(restoredColony.isPopulationSummarized());
        assertEquals(30, restoredColony.getWorkers().get(1).getAge());
    }

    @Test
    void parallelDailyExecutionAcrossManyDynastiesSucceeds() {
        Engine engine = new Engine();
        Colony starter = new Colony(1, "Capital", true);
        World world = new World();
        world.setEngine(engine);
        world.generateWorld(GameConstants.BIOME_PLAINS, 64, 32, starter, "Parallel", null);
        engine.setWorld(world);

        for (int i = 0; i < 10; i++) {
            world.runDay();
        }

        int summarized = 0;
        for (Hex hex : world.getColonizedHexes()) {
            if (hex != null && hex.getColony() != null && hex.getColony().isPopulationSummarized()) {
                summarized++;
            }
        }
        assertTrue(summarized > 0);
        engine.shutdown();
    }

    @Test
    void recurrentTradeReSummarizesAndDisasterStatsSampleStaySummarized() {
        World world = new World();
        Dynasty dynA = new Dynasty(1, "DynA", false, GameConstants.SPECIES_OMNI);
        Dynasty dynB = new Dynasty(2, "DynB", false, GameConstants.SPECIES_OMNI);
        TradeManager tm = new TradeManager();
        dynA.bindTradeManager(tm);
        dynB.bindTradeManager(tm);
        world.registerDynasty(dynA);
        world.registerDynasty(dynB);

        Colony cA = new Colony(1, "A", false);
        Colony cB = new Colony(2, "B", false);
        dynA.addColony(cA);
        dynB.addColony(cB);
        cA.setMushrooms(500);
        for (int i = 0; i < 50; i++) {
            Ant w = AntModService.createAnt(cA, GameConstants.CLASS_WORKER, AntModProfile.of(2, 1, 1, 1));
            w.setAge(8);
            cA.getWorkers().add(w);
            Ant d = new Ant(cA, GameConstants.CLASS_DRONE);
            d.setAge(6);
            cA.getDrones().add(d);
        }
        cA.getQueens().add(new Ant(cA, GameConstants.CLASS_QUEEN));
        cB.getQueens().add(new Ant(cB, GameConstants.CLASS_QUEEN));

        Hex hA = new Hex(GameConstants.BIOME_PLAINS, cA, null, null, null, null, null, null);
        hA.setQ(0);
        hA.setR(0);
        Hex hB = new Hex(GameConstants.BIOME_PLAINS, cB, null, null, null, null, null, null);
        hB.setQ(1);
        hB.setR(0);
        cA.setHostHex(hA);
        cB.setHostHex(hB);
        world.setHexes(new java.util.ArrayList<>(List.of(hA, hB)));

        Trade recurrent = new Trade(
                hA, hB,
                Map.of(GameConstants.RESOURCE_FUNGI, 10.0),
                null,
                Map.of(GameConstants.CLASS_WORKER, 2),
                true, false, GameConstants.METHOD_LAND);
        tm.addTrade(recurrent);

        assertTrue(cA.summarizePopulationIfEligible());
        assertTrue(recurrent.startTrip());
        assertTrue(cA.isPopulationSummarized());

        cA.setActive(true);
        assertFalse(cA.isPopulationSummarized());
        assertEquals(2, recurrent.getAntsOnTrip().size());

        cA.setActive(false);
        assertTrue(cA.isPopulationSummarized());
        assertEquals(0, recurrent.getAntsOnTrip().size());
        assertEquals(2, cA.getPopulationSummary().getOnTradeCount(GameConstants.CLASS_WORKER));
        assertTrue(recurrent.hasSufficientLiveEscorts());

        AntModProfile sampled = AntModService.sampleProfileFromDynasty(dynA, GameConstants.CLASS_WORKER);
        assertEquals(AntModProfile.of(2, 1, 1, 1), sampled);
        assertTrue(cA.isPopulationSummarized());

        int killed = WorldDisasterService.killOutsideWorkingAnts(cA, 0.25);
        assertTrue(killed > 0);
        assertTrue(cA.isPopulationSummarized());

        DynastyStatService statService = new DynastyStatService();
        assertTrue(statService.getAverageAntAge(dynA, GameConstants.CLASS_WORKER) > 0.0);
        assertTrue(statService.getAverageAntAge(dynA) > 0.0);
        assertTrue(cA.isPopulationSummarized());

        dynB.discoverHex(hA);
        dynA.discoverHex(hB);
        dynA.adjustDiplomaticReputation(dynB.getId(), 100);
        dynB.adjustDiplomaticReputation(dynA.getId(), 100);
        assertTrue(dynA.getDiplomacyService().offerGeneticExchange(dynB, world));
        assertTrue(cA.isPopulationSummarized());
        recurrent.cancel();
    }
}
