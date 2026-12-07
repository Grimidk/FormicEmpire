package com.grimidk.formicempire.classes.entities.services.dynasty;

import com.grimidk.formicempire.classes.constants.dynasty.AiPersonality;
import com.grimidk.formicempire.classes.constants.unlocks.Upgrade;
import com.grimidk.formicempire.classes.entities.critter.Ant;
import com.grimidk.formicempire.classes.entities.dynasty.Colony;
import com.grimidk.formicempire.classes.entities.dynasty.Dynasty;
import com.grimidk.formicempire.classes.entities.services.colony.ColonyAutomationService;
import com.grimidk.formicempire.classes.entities.services.colony.ColonyStarterService;
import com.grimidk.formicempire.classes.entities.world.Hex;
import com.grimidk.formicempire.classes.infrasctructure.Engine;
import com.grimidk.formicempire.classes.infrasctructure.World;
import com.grimidk.formicempire.classes.infrasctructure.managers.TradeManager;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameNumbers;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameUnlocks;
import com.grimidk.formicempire.classes.infrasctructure.util.GameRandom;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AiReworkSimulationTest {

    private Engine engine;

    @AfterEach
    void tearDown() {
        GameRandom.clearTestDoubles();
        if (engine != null) {
            engine.setWorld(null);
            engine = null;
        }
    }

    @Test
    void extraFarmerNeedsNeverReturnsNegativeOrWipesFarmers() {
        Dynasty dynasty = new Dynasty(1, "Fung", false, GameConstants.SPECIES_OMNI);
        new DynastyStarterService().initializeDynasty(dynasty);
        Colony colony = new Colony(1, "FungCap", false);
        dynasty.addColony(colony);
        ColonyStarterService.shared().initializeNewColony(colony);
        ColonyStarterService.shared().matureColony(colony);
        colony.unlockBuilding(GameUnlocks.MUSHROOM_CHAMBER_0);
        colony.setMushrooms(50);

        for (int i = 0; i < 400; i++) {
            colony.getWorkers().add(new Ant(colony, GameConstants.CLASS_WORKER));
        }

        ColonyAutomationService automation = new ColonyAutomationService();
        automation.runAutomation(colony);

        assertTrue(colony.getAssignedRoleCount(GameConstants.ROLE_FARMER) >= 20,
                "Expected fungivorous colony with low mushroom stores to retain at least 5% farmers");
    }

    @Test
    void warEconomySustainsWaterForagersEmergencyGraversAndEmergencyScouts() {
        Dynasty dynasty = new Dynasty(1, "War", false, GameConstants.SPECIES_ARMY);
        new DynastyStarterService().initializeDynasty(dynasty);
        dynasty.unlockUpgrade(GameUnlocks.ROLE_SCOUT);
        dynasty.unlockUpgrade(GameUnlocks.ROLE_GRAVER);
        dynasty.unlockUpgrade(GameUnlocks.ROLE_MILITIA);
        dynasty.unlockUpgrade(GameUnlocks.ROLE_WARRIOR);

        Dynasty enemy = new Dynasty(2, "Enemy", false, GameConstants.SPECIES_OMNI);
        dynasty.addDiplomaticModifierKey(enemy.getId(), GameConstants.DIPLO_MODIFIER_WAR.getNameKey());

        Colony colony = new Colony(1, "WarCap", false);
        dynasty.addColony(colony);
        colony.setDynasty(dynasty);
        colony.setAutomationEnabled(true);
        colony.setAge(7);
        colony.getQueens().add(new Ant(colony, GameConstants.CLASS_QUEEN));

        for (int i = 0; i < 400; i++) {
            colony.getWorkers().add(new Ant(colony, GameConstants.CLASS_WORKER));
        }
        for (int i = 0; i < 60; i++) {
            colony.getSoldiers().add(new Ant(colony, GameConstants.CLASS_SOLDIER));
        }
        for (int i = 0; i < 120; i++) {
            colony.getDeadAnts().add(new Ant(colony, GameConstants.CLASS_DEAD));
        }

        ColonyAutomationService automation = new ColonyAutomationService();
        automation.runAutomation(colony);

        assertTrue(colony.getAssignedRoleCount(GameConstants.ROLE_FORAGER) > 4,
                "War economy must keep enough foragers to supply drinking water");
        assertTrue(colony.getAssignedRoleCount(GameConstants.ROLE_GRAVER) >= 1,
                "War economy must keep emergency gravers when corpses pile up");
        assertTrue(colony.getAssignedRoleCount(GameConstants.ROLE_SCOUT) >= 2,
                "War economy must keep emergency scouts when critical food or water sources are missing");
        assertTrue(colony.getAssignedRoleCount(GameConstants.ROLE_MILITIA) > 0,
                "Surplus workers during war should still fill militia");
    }

    @Test
    void foragerSplitPrioritizesCriticalWaterAndCarnivoreWater() {
        Dynasty carnDynasty = new Dynasty(1, "Carn", false, GameConstants.SPECIES_BULLDOG);
        new DynastyStarterService().initializeDynasty(carnDynasty);
        Colony colony = new Colony(1, "CarnCap", false);
        carnDynasty.addColony(colony);
        ColonyStarterService.shared().initializeNewColony(colony);
        colony.unlockBuilding(GameUnlocks.PLANT_CHAMBER_0);
        colony.unlockBuilding(GameUnlocks.WATER_RESERVOIR_1);
        for (int i = 0; i < 100; i++) {
            colony.getWorkers().add(new Ant(colony, GameConstants.CLASS_WORKER));
        }

        colony.setPlants(0);
        colony.setWater(50);
        float[] criticalSplit = colony.getStatsService().getForagerSplit(colony);
        assertEquals(0.9f, criticalSplit[1], 1e-4f);

        colony.setWater(1000);
        float[] carnivoreWaterSplit = colony.getStatsService().getForagerSplit(colony);
        assertEquals(0.8f, carnivoreWaterSplit[1], 1e-4f);
    }

    @Test
    void adaptiveHatchRatesBoostSoldiersForCarnivoresAndWar() {
        Dynasty fungDynasty = new Dynasty(1, "Fung", false, GameConstants.SPECIES_OMNI);
        fungDynasty.unlockUpgrade(GameUnlocks.TYPE_SOLDIER);
        Colony fungColony = new Colony(1, "FungCap", false);
        fungDynasty.addColony(fungColony);
        fungColony.setAutomationEnabled(true);
        fungColony.setCapital(true);
        fungColony.runHatching();
        float fungSoldierRate = fungColony.getHatchRateSoldier();

        Dynasty carnDynasty = new Dynasty(2, "Carn", false, GameConstants.SPECIES_ARMY);
        new DynastyStarterService().initializeDynasty(carnDynasty);
        Colony carnColony = new Colony(2, "CarnCap", false);
        carnDynasty.addColony(carnColony);
        carnColony.setAutomationEnabled(true);
        carnColony.setCapital(true);
        carnColony.unlockBuilding(GameUnlocks.MEAT_CHAMBER_0);
        carnColony.setProtein(10);
        carnColony.runHatching();
        float carnPeaceRate = carnColony.getHatchRateSoldier();
        assertTrue(carnPeaceRate > fungSoldierRate,
                "Carnivore colony with scarce hunters/meat should hatch more soldiers than fungivore");

        carnDynasty.addDiplomaticModifierKey(fungDynasty.getId(), GameConstants.DIPLO_MODIFIER_WAR.getNameKey());
        carnColony.runHatching();
        assertTrue(carnColony.getHatchRateSoldier() > carnPeaceRate,
                "Active war should further raise soldier hatch rate");
    }

    @Test
    void researchPrioritiesNeverDeadlockOnExpensiveUpgradeAndCoverAllAbilities() {
        Dynasty dynasty = new Dynasty(1, "Smart", false, GameConstants.SPECIES_TRAPJAW);
        new DynastyStarterService().initializeDynasty(dynasty);
        dynasty.setAiPersonality(AiPersonality.PACIFIST);
        dynasty.unlockUpgrade(GameUnlocks.ABILITY_RESEARCH);
        dynasty.unlockUpgrade(GameUnlocks.ROLE_RESEARCHER);
        dynasty.unlockUpgrade(GameUnlocks.ROLE_BUILDER);
        dynasty.unlockUpgrade(GameUnlocks.TYPE_EGG);
        dynasty.unlockUpgrade(GameUnlocks.STAT_RESEARCH_1);
        dynasty.unlockUpgrade(GameUnlocks.TYPE_PRINCESS);
        dynasty.unlockUpgrade(GameUnlocks.ROLE_ASSISTANT);
        dynasty.unlockUpgrade(GameUnlocks.STAT_LOGISTICS_1);
        dynasty.unlockUpgrade(GameUnlocks.ROLE_RANCHER);
        dynasty.unlockUpgrade(GameUnlocks.STAT_RESEARCH_2);
        dynasty.unlockUpgrade(GameUnlocks.ABILITY_RESIN);
        dynasty.unlockUpgrade(GameUnlocks.STAT_THIRST_1);
        dynasty.unlockUpgrade(GameUnlocks.ABILITY_ABILITY);
        dynasty.setRank(GameConstants.RANK_KINGDOM);

        List<Upgrade> list = DynastyAiPriorities.researchPriority(dynasty);
        assertTrue(list.contains(GameUnlocks.ABILITY_PHEROMONE_STORM));
        assertTrue(list.contains(GameUnlocks.ABILITY_CREATINE_DIET));
        assertTrue(list.contains(GameUnlocks.STAT_CARNIVORY_2));
        assertTrue(list.contains(GameUnlocks.STAT_CARNIVORY_3));
        assertTrue(list.contains(GameUnlocks.ABILITY_BRIDGES));

        dynasty.addResearchPoints(2500);
        Upgrade purchased = DynastyAiPriorities.tryPurchaseNextUpgrade(dynasty);
        assertNotNull(purchased, "AI should opportunistically buy an affordable useful upgrade instead of deadlocking");
        assertTrue(purchased.getCost() <= 2500);
    }

    @Test
    void contextAwareBuildingPriorityRushesWaterInDryColonyAndMeatForCarnivores() {
        World world = new World();
        Dynasty dynasty = new Dynasty(1, "DesertCarn", false, GameConstants.SPECIES_MARICOPA);
        new DynastyStarterService().initializeDynasty(dynasty);
        dynasty.setOwningWorld(world);

        Colony colony = new Colony(1, "DryCap", false);
        dynasty.addColony(colony);
        colony.setDynasty(dynasty);
        colony.unlockBuilding(GameUnlocks.WATER_RESERVOIR_0);
        colony.setWater(10);

        Hex dryHex = new Hex(GameConstants.BIOME_DESERT, colony, null, null, null, null, null, null);
        dryHex.setQ(0);
        dryHex.setR(0);
        world.getHexes().add(dryHex);
        world.markColonizedHexIndexDirty();

        assertTrue(
                DynastyAiPriorities.buildingPriorityScore(colony, GameUnlocks.WATER_RESERVOIR_1)
                        < DynastyAiPriorities.buildingPriorityScore(colony, GameUnlocks.EGG_CHAMBER_1));
        assertTrue(
                DynastyAiPriorities.buildingPriorityScore(colony, GameUnlocks.MEAT_CHAMBER_1)
                        < DynastyAiPriorities.buildingPriorityScore(colony, GameUnlocks.EGG_CHAMBER_1));
    }

    @Test
    void dynastyAiStartsTunnelsBridgesStormCreatineFrontierFlightAndSmartAssimilation() {
        World world = new World();
        TradeManager tradeManager = new TradeManager();
        Dynasty dynasty = new Dynasty(1, "FullAI", false, GameConstants.SPECIES_BULLDOG);
        new DynastyStarterService().initializeDynasty(dynasty);
        dynasty.setOwningWorld(world);
        world.getDynastys().add(dynasty);

        dynasty.unlockUpgrade(GameUnlocks.TYPE_PRINCESS);
        dynasty.unlockUpgrade(GameUnlocks.TYPE_QUEEN);
        dynasty.unlockUpgrade(GameUnlocks.TYPE_MAJOR);
        dynasty.unlockUpgrade(GameUnlocks.ROLE_RESEARCHER);
        dynasty.unlockUpgrade(GameUnlocks.ROLE_BREEDER);
        dynasty.unlockUpgrade(GameUnlocks.ROLE_BORER);
        dynasty.unlockUpgrade(GameUnlocks.ABILITY_TUNNELS);
        dynasty.unlockUpgrade(GameUnlocks.ABILITY_ABILITY);
        dynasty.unlockUpgrade(GameUnlocks.ABILITY_PHEROMONE_STORM);
        dynasty.unlockUpgrade(GameUnlocks.ABILITY_CREATINE_DIET);
        dynasty.unlockUpgrade(GameUnlocks.ABILITY_FORCED_FLIGHT);
        dynasty.unlockUpgrade(GameUnlocks.ABILITY_SPREAD);
        dynasty.unlockUpgrade(GameUnlocks.ABILITY_SPREAD_2);
        dynasty.unlockUpgrade(GameUnlocks.ABILITY_ASSIMILATION);
        dynasty.unlockUpgrade(GameUnlocks.ASSIMILATED_ASSIMILATION);
        dynasty.unlockUpgrade(GameUnlocks.ASSIMILATED_RAFTING);
        dynasty.unlockUpgrade(GameUnlocks.ABILITY_BRIDGES);
        dynasty.setRank(GameConstants.RANK_SUPER);

        Colony cap = new Colony(1, "Cap", false);
        dynasty.addColony(cap);
        dynasty.setCapital(cap);
        cap.setDynasty(dynasty);
        cap.setAge(10);
        cap.setCapital(true);
        cap.setAutomationEnabled(true);
        cap.unlockBuilding(GameUnlocks.MEAT_CHAMBER_1);
        cap.unlockBuilding(GameUnlocks.SYRUP_RESERVOIR_1);
        cap.setProtein(400);
        cap.setSyrups(1000);
        cap.addResearchPoints(20000);
        cap.getQueens().add(new Ant(cap, GameConstants.CLASS_QUEEN));
        cap.getMajors().add(new Ant(cap, GameConstants.CLASS_MAJOR));
        cap.getWorkers().add(new Ant(cap, GameConstants.CLASS_WORKER));

        Colony sat = new Colony(2, "Sat", false);
        dynasty.addColony(sat);
        sat.setDynasty(dynasty);
        sat.setAge(10);
        sat.setAutomationEnabled(true);
        sat.setLoyalty(30);
        sat.unlockBuilding(GameUnlocks.MEAT_CHAMBER_0);
        sat.unlockBuilding(GameUnlocks.SYRUP_RESERVOIR_1);
        sat.unlockBuilding(GameUnlocks.WATER_RESERVOIR_1);
        sat.setWater(1000);
        sat.setSyrups(1000);
        sat.setProtein(200);
        sat.addResearchPoints(20000);
        sat.getQueens().add(new Ant(sat, GameConstants.CLASS_QUEEN));
        sat.getDrones().add(new Ant(sat, GameConstants.CLASS_DRONE));
        Ant satPrincess = new Ant(sat, GameConstants.CLASS_PRINCESS);
        satPrincess.setRole(GameConstants.ROLE_BREEDER);
        sat.getPrincesses().add(satPrincess);
        sat.setPeaceAssignedRoleCount(GameConstants.ROLE_BREEDER, 1);
        sat.getWorkers().add(new Ant(sat, GameConstants.CLASS_WORKER));

        Colony islandSat = new Colony(3, "IslandSat", false);
        dynasty.addColony(islandSat);
        islandSat.setDynasty(dynasty);
        islandSat.setAge(10);
        islandSat.getQueens().add(new Ant(islandSat, GameConstants.CLASS_QUEEN));

        Hex hCap = new Hex(GameConstants.BIOME_PLAINS, cap, null, null, null, null, null, null);
        Hex hSat = new Hex(GameConstants.BIOME_PLAINS, sat, null, null, null, null, null, null);
        Hex hEmpty = new Hex(GameConstants.BIOME_PLAINS, null, null, null, null, null, null, null);
        Hex hWater = new Hex(GameConstants.BIOME_LAKE, null, null, null, null, null, null, null);
        Hex hIsland = new Hex(GameConstants.BIOME_PLAINS, islandSat, null, null, null, null, null, null);

        hCap.setQ(0);
        hCap.setR(0);
        hSat.setQ(0);
        hSat.setR(1);
        hEmpty.setQ(0);
        hEmpty.setR(2);
        hWater.setQ(1);
        hWater.setR(0);
        hIsland.setQ(2);
        hIsland.setR(0);

        hCap.setSouth(hSat);
        hSat.setNorth(hCap);
        hSat.setSouth(hEmpty);
        hEmpty.setNorth(hSat);
        hCap.setSouthEast(hWater);
        hWater.setNorthWest(hCap);
        hWater.setSouthEast(hIsland);
        hIsland.setNorthWest(hWater);

        world.getHexes().addAll(List.of(hCap, hSat, hEmpty, hWater, hIsland));
        world.markColonizedHexIndexDirty();

        dynasty.absorbSpecies(GameConstants.SPECIES_TRAPJAW.getId());
        dynasty.absorbSpecies(GameConstants.SPECIES_PHARAOH.getId());
        dynasty.absorbSpecies(GameConstants.SPECIES_FLOODPLAIN.getId());

        DynastyAiService aiService = new DynastyAiService();
        aiService.runDailyAi(dynasty, world, tradeManager);

        assertEquals(1, dynasty.getTunnels().size(), "AI should initiate a tunnel project across adjacent colonies");
        assertEquals(1, dynasty.getBridges().size(), "AI should initiate a bridge project across water when bridged colony exists");
        assertTrue(sat.isPheromoneStormActive(), "AI should activate Pheromone Storm on low-loyalty satellite colonies");
        assertTrue(cap.isCreatineDietActive(), "AI should activate Creatine Diet on food-stressed carnivore colony");
        assertEquals(GameUnlocks.ASSIMILATION_PHARAOH, dynasty.getCurrentAssimilation(),
                "AI should prioritize high-value multiqueen assimilation over arbitrary species order");
        assertTrue(dynasty.getColonies().size() >= 4,
                "AI should use frontier Forced Flight from a satellite when capital has no empty land neighbor");
    }

    @Test
    void npcQueenSoftCapShiftsSurplusLayingToResearchAndResumesAfterLosses() {
        Dynasty dynasty = new Dynasty(1, "PopCap", false, GameConstants.SPECIES_OMNI);
        new DynastyStarterService().initializeDynasty(dynasty);
        dynasty.unlockUpgrade(GameUnlocks.ROLE_RESEARCHER);
        dynasty.unlockUpgrade(GameUnlocks.ROLE_LAYER);
        dynasty.unlockUpgrade(GameUnlocks.TYPE_PRINCESS);

        Colony cap = new Colony(1, "Cap", false);
        dynasty.addColony(cap);
        cap.setDynasty(dynasty);
        cap.setCapital(true);
        cap.setAutomationEnabled(true);
        cap.setAge(7);
        cap.unlockBuilding(GameUnlocks.WATER_RESERVOIR_2);
        cap.unlockBuilding(GameUnlocks.EGG_CHAMBER_1);
        cap.setWater(5000);
        cap.setMushrooms(5000);
        cap.getQueens().add(new Ant(cap, GameConstants.CLASS_QUEEN));
        cap.getDrones().add(new Ant(cap, GameConstants.CLASS_DRONE));
        cap.getPrincesses().add(new Ant(cap, GameConstants.CLASS_PRINCESS));

        for (int i = 0; i < 10100; i++) {
            cap.getWorkers().add(new Ant(cap, GameConstants.CLASS_WORKER));
        }
        ColonyAutomationService automation = new ColonyAutomationService();
        automation.runAutomation(cap);
        assertEquals(0, cap.getAssignedRoleCount(GameConstants.ROLE_LAYER),
                "Oversized NPC colony with healthy replacement reserve should pause laying");
        assertEquals(1, cap.getAssignedRoleCount(GameConstants.ROLE_RESEARCHER));

        cap.getWorkers().subList(0, 6000).clear();
        automation.runAutomation(cap);
        assertEquals(1, cap.getAssignedRoleCount(GameConstants.ROLE_LAYER),
                "NPC queen should resume laying once colony drops well below soft equilibrium cap");
    }

    @Test
    @Timeout(value = 5, unit = TimeUnit.MINUTES)
    void peacefulMultiDietWorldAllFungivoresAndCarnivoresSurviveAndExceedTwoHundredAnts() {
        GameRandom.getShuffleRandom().setSeed(20260504L);
        engine = new Engine();
        engine.setAutosaveFrequency(0);
        World world = new World();
        world.setEngine(engine);
        engine.setWorld(world);
        world.setSpectatorMode(true);
        world.setTargetRivalDynastyCount(10);
        world.setWorldWidth(24);
        world.setWorldHeight(12);
        world.generateRectangularWorld(
                GameConstants.BIOME_PLAINS, null, "Spectator",
                GameConstants.DYNASTY_TITLE_DYNASTY.getNameKey(), 24, 12, false);
        world.populateDynasties(
                GameConstants.BIOME_PLAINS, null, "Spectator",
                GameConstants.DYNASTY_TITLE_DYNASTY.getNameKey());

        List<Dynasty> dynasties = List.copyOf(world.getDynastys());
        assertEquals(10, dynasties.size());
        for (int i = 0; i < dynasties.size(); i++) {
            for (int j = i + 1; j < dynasties.size(); j++) {
                dynasties.get(i).setDiplomaticReputation(dynasties.get(j).getId(), 90);
                dynasties.get(j).setDiplomaticReputation(dynasties.get(i).getId(), 90);
                dynasties.get(i).getDiplomacyService().applyNonAggressionPact(dynasties.get(j));
            }
        }

        int hours = 18 * GameNumbers.DAYS_PER_MONTH * 24;
        for (int h = 0; h < hours; h++) {
            world.runHour();
        }

        int carnivores = 0;
        int fungivores = 0;
        int livingCount = 0;
        for (Dynasty d : dynasties) {
            boolean carn = d.getStartingDiet() == GameConstants.DIET_CARNIVOROUS;
            if (carn) {
                carnivores++;
            } else {
                fungivores++;
            }
            if (d.isDefeated()) {
                final int targetId = d.getId();
                boolean absorbedViaIntegration = dynasties.stream()
                        .anyMatch(other -> other.getAbsorbedDynastyIds().contains(targetId));
                assertTrue(absorbedViaIntegration,
                        d.getName() + " should not die in peaceful 18-month world unless peacefully integrated");
                continue;
            }
            livingCount++;
            int totalPop = d.getStatService().getTotalPopulation(d);
            assertTrue(totalPop >= 1000, d.getName() + " should exceed 1000 ants cleanly, got " + totalPop);
            assertNotNull(d.getCapital());
            assertTrue(d.getCapital().getAntTotal() > 500,
                    d.getName() + " capital must not get stuck around 200 ants, got " + d.getCapital().getAntTotal());
            assertTrue(d.getUnlockedUpgrades().size() >= 30,
                    d.getName() + " should progress deep into the tech tree, got " + d.getUnlockedUpgrades().size());
        }
        assertTrue(livingCount >= dynasties.size() - 1,
                "All non-integrated dynasties must survive peaceful 18-month world, living=" + livingCount);
        assertTrue(carnivores >= 1, "Simulation should cover carnivorous species");
        assertTrue(fungivores >= 1, "Simulation should cover fungivorous species");
    }

    @Test
    @Timeout(value = 5, unit = TimeUnit.MINUTES)
    void fullAiWorldUsesTunnelsAbilitiesTradesAndAssimilates() {
        GameRandom.getShuffleRandom().setSeed(20260501L);
        engine = new Engine();
        engine.setAutosaveFrequency(0);
        World world = new World();
        world.setEngine(engine);
        engine.setWorld(world);
        world.setSpectatorMode(true);
        world.setTargetRivalDynastyCount(14);
        world.setWorldWidth(32);
        world.setWorldHeight(16);
        world.generateRectangularWorld(
                GameConstants.BIOME_PLAINS, null, "Spectator",
                GameConstants.DYNASTY_TITLE_DYNASTY.getNameKey(), 32, 16, false);
        world.populateDynasties(
                GameConstants.BIOME_PLAINS, null, "Spectator",
                GameConstants.DYNASTY_TITLE_DYNASTY.getNameKey());

        List<Dynasty> dynasties = List.copyOf(world.getDynastys());
        int hours = 30 * GameNumbers.DAYS_PER_MONTH * 24;
        for (int h = 0; h < hours; h++) {
            world.runHour();
        }

        int totalTunnels = 0;
        int totalFlights = 0;
        int withStorm = 0;
        int withCreatine = 0;
        int withTrade = 0;
        int livingOver1000 = 0;
        for (Dynasty d : dynasties) {
            totalTunnels += d.getTunnels().size();
            totalFlights += d.getTotalNuptialFlights();
            if (d.hasUpgrade(GameUnlocks.ABILITY_PHEROMONE_STORM)) withStorm++;
            if (d.hasUpgrade(GameUnlocks.ABILITY_CREATINE_DIET)) withCreatine++;
            if (d.hasUpgrade(GameUnlocks.ABILITY_TRADE)) withTrade++;
            if (!d.isDefeated() && d.getStatService().getTotalPopulation(d) >= 1000) {
                livingOver1000++;
            }
        }
        assertTrue(livingOver1000 >= 2, "Living dynasties must thrive past 1000 ants, got " + livingOver1000);
        assertTrue(totalFlights >= 20, "AI dynasties must actively expand via nuptial flights, got " + totalFlights);
        assertTrue(totalTunnels >= 1, "AI dynasties must research and build tunnels, got " + totalTunnels);
        assertTrue(withStorm >= 2, "AI dynasties must unlock Pheromone Storm");
        assertTrue(withCreatine >= 2, "AI dynasties must unlock Creatine Diet");
        assertTrue(withTrade >= 2, "AI dynasties must unlock Trade");
    }
}
