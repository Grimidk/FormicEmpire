package com.grimidk.formicempire.classes.entities.services.colony;

import com.grimidk.formicempire.classes.entities.critter.Ant;
import com.grimidk.formicempire.classes.entities.dynasty.Colony;
import com.grimidk.formicempire.classes.entities.dynasty.Dynasty;
import com.grimidk.formicempire.classes.entities.hunt.KnownHuntTarget;
import com.grimidk.formicempire.classes.entities.services.dynasty.DynastyRebellionService;
import com.grimidk.formicempire.classes.entities.services.world.WarProgressService;
import com.grimidk.formicempire.classes.entities.services.world.WorldDisasterService;
import com.grimidk.formicempire.classes.entities.world.Hex;
import com.grimidk.formicempire.classes.entities.world.ResourceSource;
import com.grimidk.formicempire.classes.infrasctructure.World;
import com.grimidk.formicempire.classes.infrasctructure.managers.TradeManager;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameNumbers;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameUnlocks;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NewSpeciesAssimilationsTest {

    @Test
    void medicFieldTriageEvacuatesHunterAliveAndReducesAbstractWarCasualties() {
        ColonyStatsService stats = new ColonyStatsService();
        Dynasty dynasty = new Dynasty(1, "Medic Test", true, GameConstants.SPECIES_OMNI);
        dynasty.unlockUpgrade(GameUnlocks.STAT_SKELETON);
        Colony colony = new Colony(1, "C1", true);
        colony.setDynasty(dynasty);
        dynasty.addColony(colony);

        int baseRegen = stats.getBaseRegen(colony);
        assertEquals(100, WarProgressService.applyMedicCasualtyReduction(dynasty, 100));

        Ant hunter = new Ant(colony, GameConstants.CLASS_SOLDIER);
        KnownHuntTarget target = new KnownHuntTarget(99, GameConstants.TYPE_COCKROACH.getId(), 50, 50, 0, 100);
        HuntBattleState state = HuntCreatureCombatService.startBattle(colony, target, List.of(hunter));
        assertNotNull(state);
        HuntBattleParticipant participant = state.getHunters().get(0);

        assertFalse(HuntCreatureCombatService.tryTriageHunter(state, participant, 0.0));

        dynasty.unlockUpgrade(GameUnlocks.ASSIMILATED_MEDIC);
        assertEquals(baseRegen, stats.getBaseRegen(colony));
        assertEquals(85, WarProgressService.applyMedicCasualtyReduction(dynasty, 100));

        assertFalse(HuntCreatureCombatService.tryTriageHunter(state, participant, 0.99));
        assertTrue(HuntCreatureCombatService.tryTriageHunter(state, participant, 0.0));
        assertTrue(participant.isEvacuated());
        assertFalse(participant.isAlive());
        assertTrue(hunter.isAlive());
        assertTrue(hunter.getHealth() >= 1);
        assertTrue(hunter.getHealth() < hunter.getMaxHealth());
        assertFalse(HuntCreatureCombatService.tryTriageHunter(state, participant, 0.0));
        HuntCreatureCombatService.clear(colony, target.getId());
    }

    @Test
    void symbiosisPreservesPlantSourcesPreventsBarrenDepletionAndSecretesNectar() {
        ColonyStatsService stats = new ColonyStatsService();
        Dynasty dynasty = new Dynasty(1, "Symbiosis Test", true, GameConstants.SPECIES_OMNI);
        dynasty.unlockUpgrade(GameUnlocks.ROLE_FORAGER);
        dynasty.unlockUpgrade(GameUnlocks.ROLE_RANCHER);

        World world = new World();
        Hex hex = new Hex();
        hex.setQ(0);
        hex.setR(0);
        hex.setBiome(GameConstants.BIOME_PLAINS);
        hex.setElevation(4);
        Colony colony = new Colony(1, "C1", true);
        colony.setDynasty(dynasty);
        dynasty.addColony(colony);
        hex.setColony(colony);
        world.setHexes(new ArrayList<>(List.of(hex)));
        world.markColonizedHexIndexDirty();

        colony.setAssignedRoleCount(GameConstants.ROLE_FORAGER, 10);
        double basePlantRate = stats.getPlantProductionHourly(colony);
        int baseAphids = stats.getAphidCapacity(colony);

        ColonySourceService sourceService = colony.getSourceService();
        ResourceSource plantSource = new ResourceSource(GameConstants.RESOURCE_PLANT, 120, 120, 10, 10);
        assertTrue(sourceService.addSource(colony, plantSource));

        dynasty.unlockUpgrade(GameUnlocks.ASSIMILATED_SYMBIOSIS);
        assertEquals(basePlantRate, stats.getPlantProductionHourly(colony), 0.0001);
        assertEquals(baseAphids, stats.getAphidCapacity(colony));

        int firstGather = sourceService.gatherFromSource(colony, plantSource, 50);
        assertEquals(50, firstGather);
        assertEquals(GameNumbers.ASSIMILATED_SYMBIOSIS_MIN_SOURCE_QUANTITY, plantSource.getQuantity());
        assertEquals(50, sourceService.gatherFromSource(colony, plantSource, 50));
        assertEquals(GameNumbers.ASSIMILATED_SYMBIOSIS_MIN_SOURCE_QUANTITY, plantSource.getQuantity());
        assertEquals(GameNumbers.ASSIMILATED_SYMBIOSIS_MIN_SOURCE_QUANTITY,
                sourceService.getTotalQuantityAvailable(GameConstants.RESOURCE_PLANT));

        hex.setNonWaterResourceSourcesGenerated(3000);
        assertFalse(world.getBiomeTransformationService().checkOverharvestDepletion(world, colony, hex));
        assertEquals(GameConstants.BIOME_PLAINS, hex.getBiome());

        colony.setAphids(0);
        colony.setSyrups(0);
        colony.setPlants(0);
        colony.unlockBuilding(GameUnlocks.PLANT_CHAMBER_0);
        colony.unlockBuilding(GameUnlocks.SYRUP_RESERVOIR_0);
        colony.setAssignedRoleCount(GameConstants.ROLE_FORAGER, 100);
        assertTrue(stats.getExtrafloralNectarHourly(colony) > 0.0);

        ColonyJobRules.applyHourlyProduction(colony);
        assertTrue(colony.getPlants() > 0);
        assertTrue(colony.getSyrups() > 0);
    }

    @Test
    void coldresistEnablesCryobiosisAndSurvivesIceCollapse() {
        ColonyStatsService stats = new ColonyStatsService();
        Dynasty dynasty = new Dynasty(1, "Cold Test", true, GameConstants.SPECIES_OMNI);
        dynasty.unlockUpgrade(GameUnlocks.STAT_LONGEVITY);
        Colony colony = new Colony(1, "Ice Outpost", true);
        colony.setDynasty(dynasty);
        dynasty.addColony(colony);

        int baseTempRes = stats.getBaseTempRes(colony);
        int baseDefense = stats.getBaseDefense(colony);
        int baseLifespan = stats.getBaseLifespan(colony);

        dynasty.unlockUpgrade(GameUnlocks.ASSIMILATED_COLDRESIST);
        assertEquals(baseTempRes + GameNumbers.ASSIMILATED_COLDRESIST_TEMP_RES_BONUS, stats.getBaseTempRes(colony));
        assertEquals(baseDefense, stats.getBaseDefense(colony));
        assertEquals(baseLifespan, stats.getBaseLifespan(colony));

        assertTrue(ColonyStatsService.isInCryobiosis(colony, GameConstants.TEMP_FREEZING));
        assertTrue(ColonyStatsService.isInCryobiosis(colony, GameConstants.TEMP_COLD));
        assertFalse(ColonyStatsService.isInCryobiosis(colony, GameConstants.TEMP_GOOD));

        for (int i = 0; i < 6; i++) {
            colony.getWorkers().add(new Ant(colony, GameConstants.CLASS_WORKER));
        }
        colony.getQueens().add(new Ant(colony, GameConstants.CLASS_QUEEN));
        colony.setMushrooms(0);
        colony.setProtein(0);
        colony.setSyrups(0);
        colony.setWater(0);
        int startAlive = colony.getAntTotal();

        colony.getPopulationService().runEating(colony, GameConstants.TEMP_FREEZING);
        assertEquals(startAlive, colony.getAntTotal());

        ColonyJobRules.applyDailyEating(colony, GameConstants.TEMP_COLD);
        assertEquals(startAlive, colony.getAntTotal());

        colony.setMushrooms(100);
        colony.setWater(100);
        colony.getPopulationService().runEating(colony, GameConstants.TEMP_FREEZING);
        int freezingFoodConsumed = 100 - colony.getMushrooms();
        int freezingWaterConsumed = 100 - colony.getWater();

        colony.setMushrooms(100);
        colony.setWater(100);
        colony.getPopulationService().runEating(colony, GameConstants.TEMP_GOOD);
        int mildFoodConsumed = 100 - colony.getMushrooms();
        int mildWaterConsumed = 100 - colony.getWater();
        assertTrue(freezingFoodConsumed <= Math.ceil(mildFoodConsumed * 0.5));
        assertTrue(freezingWaterConsumed <= Math.ceil(mildWaterConsumed * 0.5));

        World world = new World();
        Hex iceHex = new Hex();
        iceHex.setQ(0);
        iceHex.setR(0);
        iceHex.setBiome(GameConstants.BIOME_ICE_FIELD);
        iceHex.setElevation(2);
        iceHex.setColony(colony);
        world.setHexes(new ArrayList<>(List.of(iceHex)));
        world.getDynastys().add(dynasty);
        world.markColonizedHexIndexDirty();

        WorldDisasterService disasterService = new WorldDisasterService();
        assertTrue(disasterService.triggerIceCollapse(world, iceHex));
        assertEquals(GameConstants.BIOME_ICE_FIELD, iceHex.getBiome());
        assertSame(colony, iceHex.getColony());
        assertFalse(dynasty.isDefeated());
        assertFalse(colony.getQueens().isEmpty());
    }

    @Test
    void granaryDoublesPlantChamberOnlyAndEnablesAntBreadForBothDiets() {
        ColonyStatsService stats = new ColonyStatsService();
        Dynasty fungivoreDynasty = new Dynasty(1, "Fungivore Granary", true, GameConstants.SPECIES_OMNI);
        fungivoreDynasty.unlockUpgrade(GameUnlocks.ROLE_FARMER);
        Colony fungivore = new Colony(1, "C1", true);
        fungivore.setDynasty(fungivoreDynasty);
        fungivore.unlockBuilding(GameUnlocks.PLANT_CHAMBER_0);
        fungivore.unlockBuilding(GameUnlocks.SYRUP_RESERVOIR_0);

        int basePlants = stats.getPlantsCapacity(fungivore);
        int baseSyrups = stats.getSyrupsCapacity(fungivore);
        float baseConv = stats.getConversionRate(fungivore);

        fungivoreDynasty.unlockUpgrade(GameUnlocks.ASSIMILATED_GRANARY);
        assertEquals((int) Math.round(basePlants * GameNumbers.ASSIMILATED_GRANARY_PLANT_CAPACITY_MULT),
                stats.getPlantsCapacity(fungivore));
        assertEquals(baseSyrups, stats.getSyrupsCapacity(fungivore));
        assertEquals(baseConv, stats.getConversionRate(fungivore), 0.0001f);

        fungivore.getQueens().add(new Ant(fungivore, GameConstants.CLASS_QUEEN));
        for (int i = 0; i < 4; i++) {
            fungivore.getWorkers().add(new Ant(fungivore, GameConstants.CLASS_WORKER));
        }
        fungivore.setMushrooms(0);
        fungivore.setSyrups(0);
        fungivore.setPlants(200);
        fungivore.setWater(200);
        int fungiAlive = fungivore.getAntTotal();
        fungivore.getPopulationService().runEating(fungivore, GameConstants.TEMP_GOOD);
        assertEquals(fungiAlive, fungivore.getAntTotal());
        assertTrue(fungivore.getPlants() < 200);

        Dynasty carnivoreDynasty = new Dynasty(2, "Carnivore Granary", false, GameConstants.SPECIES_FIRE);
        carnivoreDynasty.unlockUpgrade(GameUnlocks.ASSIMILATED_GRANARY);
        Colony carnivore = new Colony(2, "C2", false);
        carnivore.setDynasty(carnivoreDynasty);
        carnivore.unlockBuilding(GameUnlocks.PLANT_CHAMBER_0);
        carnivore.getQueens().add(new Ant(carnivore, GameConstants.CLASS_QUEEN));
        for (int i = 0; i < 4; i++) {
            carnivore.getWorkers().add(new Ant(carnivore, GameConstants.CLASS_WORKER));
        }
        carnivore.setProtein(0);
        carnivore.setSyrups(0);
        carnivore.setPlants(200);
        carnivore.setWater(200);
        int carniAlive = carnivore.getAntTotal();

        ColonyJobRules.applyDailyEating(carnivore, GameConstants.TEMP_GOOD);
        assertEquals(carniAlive, carnivore.getAntTotal());
        assertTrue(carnivore.getPlants() < 200);
    }

    @Test
    void supercolonyRemovesDistancePenaltyAndGrantsRebellionImmunity() {
        World world = new World();
        world.initializeBlankGrid(32, 16, false, 0);
        Dynasty dynasty = new Dynasty(1, "Supercolony Test", true, GameConstants.SPECIES_OMNI);
        Colony cap = new Colony(1, "Capital", true);
        cap.setDynasty(dynasty);
        cap.setCapital(true);
        dynasty.addColony(cap);
        dynasty.setCapital(cap);
        Colony farOutpost = new Colony(2, "Far Outpost", true);
        farOutpost.setDynasty(dynasty);
        dynasty.addColony(farOutpost);
        world.registerDynasty(dynasty);

        world.findHex(-12, 0).setColony(cap);
        world.findHex(12, 0).setColony(farOutpost);
        world.markColonizedHexIndexDirty();

        int beforeLoyalty = farOutpost.getEffectiveLoyalty(null, world);
        int rawPenalty = GameNumbers.getCapitalDistanceLoyaltyPenalty(world.colonyHexDistance(farOutpost, cap));
        assertTrue(rawPenalty < 0);

        dynasty.unlockUpgrade(GameUnlocks.ASSIMILATED_SUPERCOLONY);
        assertEquals(beforeLoyalty - rawPenalty, farOutpost.getEffectiveLoyalty(null, world));
        assertTrue(DynastyRebellionService.isImmuneToRebellion(dynasty));

        farOutpost.setLoyalty(0);
        TradeManager tradeManager = new TradeManager();
        assertFalse(DynastyRebellionService.isRebellionRisk(farOutpost, tradeManager, world));
        assertFalse(DynastyRebellionService.canColonyJoinRebellion(farOutpost, tradeManager, world));
        DynastyRebellionService.triggerRebellion(world, tradeManager, dynasty, farOutpost);
        assertEquals(1, world.getDynastys().size());
    }
}
