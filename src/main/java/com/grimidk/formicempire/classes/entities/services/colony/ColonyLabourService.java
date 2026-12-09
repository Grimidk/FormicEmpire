package com.grimidk.formicempire.classes.entities.services.colony;

import com.grimidk.formicempire.classes.entities.world.ResourceSourcePlacement;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.grimidk.formicempire.classes.constants.critter.ant.AntClass;
import com.grimidk.formicempire.classes.constants.critter.ant.AntModProfile;
import com.grimidk.formicempire.classes.constants.critter.ant.AntRole;
import com.grimidk.formicempire.classes.constants.misc.ResourceType;
import com.grimidk.formicempire.classes.constants.unlocks.Assimilation;
import com.grimidk.formicempire.classes.constants.world.Biome;
import com.grimidk.formicempire.classes.entities.critter.Ant;
import com.grimidk.formicempire.classes.entities.dynasty.Colony;
import com.grimidk.formicempire.classes.entities.dynasty.ColonyPopulationSummary;
import com.grimidk.formicempire.classes.entities.dynasty.Dynasty;
import com.grimidk.formicempire.classes.entities.world.Bridge;
import com.grimidk.formicempire.classes.entities.world.Hex;
import com.grimidk.formicempire.classes.entities.world.ResourceSource;
import com.grimidk.formicempire.classes.entities.world.Tunnel;
import com.grimidk.formicempire.classes.entities.spatial.NeoPoint;
import com.grimidk.formicempire.classes.entities.services.world.WorldHistoryEvent;
import com.grimidk.formicempire.classes.entities.services.world.WorldHistoryEventType;
import com.grimidk.formicempire.classes.entities.services.shared.HexWaterCrossing;
import com.grimidk.formicempire.classes.infrasctructure.World;
import com.grimidk.formicempire.classes.infrasctructure.audio.SfxService;
import com.grimidk.formicempire.classes.infrasctructure.registries.DeathCause;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameNumbers;
import com.grimidk.formicempire.classes.infrasctructure.util.GameRandom;
import com.grimidk.formicempire.classes.infrasctructure.i18n.ColonyLogPrefixes;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameUnlocks;
import com.grimidk.formicempire.classes.infrasctructure.registries.SoundEffects;
import com.grimidk.formicempire.classes.infrasctructure.i18n.LanguageStrings;
import com.grimidk.formicempire.classes.infrasctructure.registries.WorldSpaces;

public class ColonyLabourService {

    private final List<Ant> workingAntsScratch = new ArrayList<>();

    // --- Actual Ant Objects ---
    private List<Ant> getWorkingAnts(Colony colony, AntRole role) {
        workingAntsScratch.clear();
        if (role == null) {
            return workingAntsScratch;
        }
        List<Ant> group = colony.getAntsByClass(role.getAntClass());
        if (group == null || group.isEmpty()) {
            return workingAntsScratch;
        }
        for (Ant ant : group) {
            if (ant.isAlive() && !ant.isOnTrade() && ant.getRole() == role) {
                workingAntsScratch.add(ant);
            }
        }
        return workingAntsScratch;
    }
    
    private int processGathering(
            Colony colony,
            List<ResourceSource> sources,
            int powerAvailable,
            ResourceType type,
            float efficiencyRadius,
            List<Ant> resinWorkers,
            int resinForagerCount) {
        if (sources == null || sources.isEmpty() || powerAvailable <= 0) {
            return 0;
        }

        ColonyStatsService stats = colony.getStatsService();
        ColonyLocationService locations = colony.getLocationService();
        ColonyResourceService resources = colony.getResourceService();

        int totalGathered = 0;

        for (ResourceSource source : sources) {
            if (powerAvailable <= 0) {
                break;
            }

            double current = 0;
            double max = 0;

            if (type == GameConstants.RESOURCE_PLANT) {
                current = colony.getPlantsPrecise();
                max = stats.getPlantsCapacity(colony);
            } else if (type == GameConstants.RESOURCE_WATER) {
                current = colony.getWaterPrecise();
                max = stats.getWaterCapacity(colony);
            } else if (type == GameConstants.RESOURCE_MEAT) {
                current = colony.getProteinPrecise();
                max = stats.getProteinCapacity(colony);
            } else if (type == GameConstants.RESOURCE_ROCK) {
                current = colony.getMineralsPrecise();
                max = stats.getMineralsCapacity(colony);
            }

            double space = max - current;
            if (space <= 0) {
                break;
            }

            int gatherAmount = Math.min(powerAvailable, (int) Math.ceil(space));
            double efficiency = locations.computeGatherEfficiency(colony, source, efficiencyRadius);
            int cappedRequest = gatherAmount > 0 && efficiency > 0
                    ? Math.max(1, (int) Math.round(gatherAmount * efficiency))
                    : 0;
            if (cappedRequest <= 0) {
                continue;
            }
            int actualGathered = locations.gatherFromSource(colony, source, cappedRequest);

            if (actualGathered > 0) {
                resources.addResource(colony, type, actualGathered);

                if (type == GameConstants.RESOURCE_PLANT && colony.hasUpgrade(GameUnlocks.ASSIMILATED_SYMBIOSIS)) {
                    double nectar = actualGathered * GameNumbers.ASSIMILATED_SYMBIOSIS_NECTAR_RATIO;
                    resources.addResource(colony, GameConstants.RESOURCE_SYRUP, nectar);
                }

                if (type == GameConstants.RESOURCE_PLANT
                        && colony.hasUpgrade(GameUnlocks.ABILITY_RESIN)
                        && resinForagerCount > 0) {
                    applyResinForageBonus(colony, resources, actualGathered, resinForagerCount, resinWorkers);
                }

                powerAvailable -= actualGathered;
                totalGathered += actualGathered;
            }
        }
        return totalGathered;
    }

    private void applyResinForageBonus(
            Colony colony,
            ColonyResourceService resources,
            int actualGathered,
            int foragerCount,
            List<Ant> workers) {
        if (foragerCount >= GameNumbers.COLLECTING_AGGREGATE_RESIN_WORKER_THRESHOLD) {
            float avgSlots = 1f;
            if (workers != null && !workers.isEmpty()) {
                float slotSum = 0f;
                for (Ant worker : workers) {
                    slotSum += AntModService.forageCarrySlots(worker);
                }
                avgSlots = Math.max(1f, slotSum / workers.size());
            }
            int tripCount = Math.max(1, (int) Math.ceil(actualGathered / avgSlots));
            for (int i = 0; i < tripCount; i++) {
                if (GameRandom.nextDouble() < GameNumbers.RESIN_FORAGE_BONUS_CHANCE) {
                    resources.addResource(colony, GameConstants.RESOURCE_RESIN, 1);
                }
            }
            return;
        }

        if (workers == null || workers.isEmpty()) {
            return;
        }

        int workerIndex = 0;
        for (int i = 0; i < actualGathered; ) {
            if (workerIndex >= workers.size()) {
                workerIndex = 0;
            }
            Ant worker = workers.get(workerIndex);
            if (GameRandom.nextDouble() < GameNumbers.RESIN_FORAGE_BONUS_CHANCE) {
                resources.addResource(colony, GameConstants.RESOURCE_RESIN, 1);
            }
            i += AntModService.forageCarrySlots(worker);
            workerIndex++;
        }
    }

    public void runCollecting(Colony colony) {
        ColonyStatsService stats = colony.getStatsService();
        ColonyLocationService locations = colony.getLocationService();
        ColonyResourceService resources = colony.getResourceService();

        // --- Foragers ---
        if (colony.hasUpgrade(GameUnlocks.ROLE_FORAGER)) {
            int foragerCount = colony.getActiveRoleCount(GameConstants.ROLE_FORAGER);
            if (foragerCount > 0) {
                boolean aggregateForagers = foragerCount >= GameNumbers.COLLECTING_AGGREGATE_RESIN_WORKER_THRESHOLD;
                List<Ant> foragers = aggregateForagers
                        ? null
                        : getWorkingAnts(colony, GameConstants.ROLE_FORAGER);
                if (aggregateForagers || (foragers != null && !foragers.isEmpty())) {
                    int totalPower = aggregateForagers
                            ? AntModService.sumCollectingPowerFromRoleCount(colony, foragerCount)
                            : AntModService.sumCollectingPower(colony, foragers);
                    float foragerRadius = locations.computeFullEfficiencyRadiusForAntClass(
                            colony, GameConstants.CLASS_WORKER);
                    List<ResourceSource> plantSources = locations.getSourcesByType(GameConstants.RESOURCE_PLANT);
                    List<ResourceSource> waterSources = locations.getSourcesByType(GameConstants.RESOURCE_WATER);
                    List<ResourceSource> fungiSources = colony.hasUpgrade(GameUnlocks.STAT_SCOUTING_2)
                            ? locations.getSourcesByType(GameConstants.RESOURCE_FUNGI) : List.of();
                    List<ResourceSource> resinSources = colony.hasUpgrade(GameUnlocks.STAT_SCOUTING_3)
                            ? locations.getSourcesByType(GameConstants.RESOURCE_RESIN) : List.of();

                    boolean canCollectPlants = !plantSources.isEmpty()
                            && resources.hasCapacity(colony, GameConstants.RESOURCE_PLANT);
                    boolean canCollectWater = !waterSources.isEmpty()
                            && resources.hasCapacity(colony, GameConstants.RESOURCE_WATER);
                    boolean canCollectFungi = !fungiSources.isEmpty()
                            && resources.hasCapacity(colony, GameConstants.RESOURCE_FUNGI);
                    boolean canCollectResin = !resinSources.isEmpty()
                            && colony.hasUpgrade(GameUnlocks.ABILITY_RESIN)
                            && resources.hasCapacity(colony, GameConstants.RESOURCE_RESIN);

                    int activeTypes = (canCollectPlants ? 1 : 0) + (canCollectWater ? 1 : 0)
                            + (canCollectFungi ? 1 : 0) + (canCollectResin ? 1 : 0);
                    if (activeTypes > 0) {
                        int share = totalPower / activeTypes;
                        int remainder = totalPower;
                        if (canCollectPlants) {
                            int gathered = processGathering(
                                    colony,
                                    plantSources,
                                    share,
                                    GameConstants.RESOURCE_PLANT,
                                    foragerRadius,
                                    foragers,
                                    foragerCount);
                            remainder = remainder - share + (share - gathered);
                        }
                        if (canCollectWater) {
                            int power = activeTypes == 1 ? remainder : share;
                            int gathered = processGathering(
                                    colony,
                                    waterSources,
                                    power,
                                    GameConstants.RESOURCE_WATER,
                                    foragerRadius,
                                    null,
                                    0);
                            remainder = remainder - power + (power - gathered);
                        }
                        if (canCollectFungi) {
                            int power = (canCollectPlants || canCollectWater) ? share : remainder;
                            processGathering(
                                    colony,
                                    fungiSources,
                                    power,
                                    GameConstants.RESOURCE_FUNGI,
                                    foragerRadius,
                                    null,
                                    0);
                        }
                        if (canCollectResin) {
                            int power = activeTypes == 1 ? totalPower : share;
                            processGathering(
                                    colony,
                                    resinSources,
                                    power,
                                    GameConstants.RESOURCE_RESIN,
                                    foragerRadius,
                                    null,
                                    0);
                        }
                    }
                }
            }
        }

        float soldierGatherRadius = locations.computeFullEfficiencyRadiusForAntClass(
                colony, GameConstants.CLASS_SOLDIER);

        // --- Hunters ---
        if (colony.hasUpgrade(GameUnlocks.ROLE_HUNTER)) {
            int hunterCount = colony.getActiveRoleCount(GameConstants.ROLE_HUNTER);
            if (hunterCount > 0) {
                int totalPower = (int) (hunterCount * stats.getHuntingRate(colony));
                List<ResourceSource> sources = locations.getSourcesByType(GameConstants.RESOURCE_MEAT);
                processGathering(
                        colony,
                        sources,
                        totalPower,
                        GameConstants.RESOURCE_MEAT,
                        soldierGatherRadius,
                        null,
                        0);
            }
        }

        // --- Miners ---
        if (colony.hasUpgrade(GameUnlocks.ROLE_MINER)) {
            int minerCount = colony.getActiveRoleCount(GameConstants.ROLE_MINER);
            if (minerCount > 0 && GameRandom.nextDouble() < GameNumbers.MINING_GATHER_SUCCESS_CHANCE) {
                int totalPower = (int) (minerCount * stats.getCollectingRate(colony));
                List<ResourceSource> sources = locations.getSourcesByType(GameConstants.RESOURCE_ROCK);
                processGathering(
                        colony,
                        sources,
                        totalPower,
                        GameConstants.RESOURCE_ROCK,
                        soldierGatherRadius,
                        null,
                        0);
            }
        }

        // --- Passive Water (requires Web Building synergy) ---
        if (colony.hasBuilding(GameUnlocks.PASSIVE_WATER)) {
            double maxWater = stats.getWaterCapacity(colony);
            double dailyPct = colony.hasUpgrade(GameUnlocks.STAT_PASSIVE_1) ? 0.20 : 0.10;
            double gain = (maxWater * dailyPct) / 24.0;
            resources.addResource(colony, GameConstants.RESOURCE_WATER, gain);
        }

        // --- Passive Web (Web Building synergy): 10% of protein cap per day ---
        if (colony.hasBuilding(GameUnlocks.PASSIVE_PROTEIN)) {
            double maxProtein = stats.getProteinCapacity(colony);
            double gain = (maxProtein * GameNumbers.WEB_BUILDING_PROTEIN_DAILY_FRACTION) / 24.0;
            resources.addResource(colony, GameConstants.RESOURCE_MEAT, gain);
        }
    }

    public void runConverting(Colony colony) {
        if (!colony.hasUpgrade(GameUnlocks.ROLE_FARMER)) return;
        ColonyStatsService stats = colony.getStatsService();
        ColonyResourceService resources = colony.getResourceService();
        
        int farmerCount = colony.getActiveRoleCount(GameConstants.ROLE_FARMER);
        if (colony.hasBuilding(GameUnlocks.PASSIVE_FARM)) {
            if (colony.hasUpgrade(GameUnlocks.STAT_PASSIVE_1)) {
                farmerCount += 2;
            } else { farmerCount += 1; } 
        }
        
        if (farmerCount <= 0 || !resources.hasCapacity(colony, GameConstants.RESOURCE_FUNGI)) return;
        
        double scale = 1.0;
        double chance = stats.getConversionRate(colony);
        
        if (GameRandom.nextDouble() <= chance * scale || chance * scale >= 1.0) {
            double amount = farmerCount * (chance * scale >= 1.0 ? chance * scale : 1.0);
            
            double consumedPlants = resources.consumeResource(colony, GameConstants.RESOURCE_PLANT, amount);
            if (consumedPlants > 0) {
                double yield = consumedPlants;
                if (colony.hasUpgrade(GameUnlocks.ASSIMILATED_FARMING)) {
                    yield += consumedPlants;
                }
                resources.addResource(colony, GameConstants.RESOURCE_FUNGI, yield);
            }
            
            if (!colony.canEatMeat()) {
                double consumedMeat = resources.consumeResource(colony, GameConstants.RESOURCE_MEAT, amount);
                if (consumedMeat > 0) {
                    double yield = consumedMeat * 2;
                    if (colony.hasUpgrade(GameUnlocks.ASSIMILATED_FARMING)) {
                        yield += consumedMeat;
                    }
                    resources.addResource(colony, GameConstants.RESOURCE_FUNGI, yield);
                }
            }
        }
    }

    public void runRanching(Colony colony) {
        if (!colony.hasUpgrade(GameUnlocks.ROLE_RANCHER)) return;
                
        ColonyResourceService resources = colony.getResourceService();
        int syrupGain = (int) (colony.getAphids()); 
        double plantConsumption = syrupGain * 0.10; 

        double actualPlantsConsumed = resources.consumeResource(colony, GameConstants.RESOURCE_PLANT, plantConsumption);
        
        if (actualPlantsConsumed > 0) {
            double ratio = actualPlantsConsumed / plantConsumption;
            resources.addResource(colony, GameConstants.RESOURCE_SYRUP, syrupGain * ratio);
        }
    }

    public void runCaughtBugs(Colony colony, Biome biome) {
        colony.getBugHandlingService().runDaily(colony, biome);
    }

    public void runLaying(Colony colony) {
        int layerCount = colony.getActiveRoleCount(GameConstants.ROLE_LAYER);
        
        List<Ant> eggList = colony.getEggs();
        
        int spaceAvailable = colony.getStatsService().getEggsCapacity(colony) - eggList.size();
        if (spaceAvailable <= 0) return;   
        
        int toLay = Math.min(layerCount * (int) colony.getStatsService().getLayingRate(colony), spaceAvailable);
        if (toLay <= 0) {
            return;
        }
        List<Ant> newEggs = new ArrayList<>(toLay);
        Rectangle nursery = colony.getPhysicsService().getRoomBounds(colony, WorldSpaces.NURSERY);
        for (int i = 0; i < toLay; i++) {
            Ant newEgg = new Ant(colony, GameConstants.CLASS_EGG);
            newEgg.setDimension(WorldSpaces.UNDERWORLD);
            if (nursery != null) {
                Point spawnPos = colony.getPhysicsService().getSpecificRoomPoint(colony, nursery);
                newEgg.setPosition(spawnPos);
            } else {
                newEgg.setPosition(new Point(0, 0));
            }
            newEggs.add(newEgg);
        }
        eggList.addAll(newEggs);
    }

    public void runNursing(Colony colony) {
        ColonyStatsService stats = colony.getStatsService();
        List<Ant> nurses = getWorkingAnts(colony, GameConstants.ROLE_NURSE);
        int nurseCount = nurses.size();

        if (colony.hasBuilding(GameUnlocks.PASSIVE_NURSE)) {
            if (colony.hasUpgrade(GameUnlocks.STAT_PASSIVE_1)) {
                nurseCount += 2;
            } else {
                nurseCount += 1;
            }
        }
        
        int babyAntTotal = colony.getEggs().size() +  colony.getLarvae().size() +  colony.getPupae().size();
        float nursingRate = stats.getNursingRate(colony);
        
        for (Ant nurse : nurses) {
            nurse.clearLoad();
            if (babyAntTotal > 0 && GameRandom.nextDouble() < 0.30) {
                double r = GameRandom.nextDouble();
                if (r < 0.33) nurse.setCarryingAnt(GameConstants.CLASS_EGG);
                else if (r < 0.66) nurse.setCarryingAnt(GameConstants.CLASS_LARVA);
                else nurse.setCarryingAnt(GameConstants.CLASS_PUPA);
            }
        }

        int capacity = (int) (nurseCount * nursingRate);
        if (babyAntTotal <= capacity) {
            return;
        }

        int deficit = babyAntTotal - capacity;
        List<AntClass> killOrder = List.of(GameConstants.CLASS_EGG, GameConstants.CLASS_LARVA, GameConstants.CLASS_PUPA);
        int deathCount = 0;

        for (AntClass classToKill : killOrder) {
            if (deficit <= 0) break;
            List<Ant> list = colony.getAntsByClass(classToKill);
            int toCullCount = Math.min(deficit, list.size());
            
            List<Ant> antsToCull = new ArrayList<>();
            for (int i = 0; i < toCullCount; i++) {
                antsToCull.add(list.get(list.size() - 1 - i));
            }
            
            List<Ant> killedBatch = new ArrayList<>(toCullCount);
            Set<Ant> killedSet = Collections.newSetFromMap(new IdentityHashMap<>(toCullCount * 2));
            for (Ant antToCull : antsToCull) {
                if (antToCull.isAlive()) {
                    AntClass originalClass = antToCull.getAntClass();
                    AntRole formerRole = antToCull.getRole();
                    boolean wasOnTrade = antToCull.isOnTrade();
                    antToCull.goDie(colony, DeathCause.LACK_OF_CARE);
                    killedBatch.add(antToCull);
                    killedSet.add(antToCull);
                    colony.handleAntCasualtyAftermath(antToCull, originalClass, formerRole, wasOnTrade);
                    deathCount++;
                    deficit--;
                }
            }
            if (!killedBatch.isEmpty()) {
                list.removeIf(killedSet::contains);
                colony.recordAntDeathsBatch(killedBatch, DeathCause.LACK_OF_CARE);
            }
        }
        
        if (deathCount > 0) {
            colony.logEvent(ColonyLogPrefixes.DEATH + " "
                + String.format(LanguageStrings.get(LanguageStrings.LOG_DEATH_JUVENILES_LACK_CARE_FMT), deathCount));
        }
    }
    
    public void runSpreading(Colony colony, int potentialSatellites, World world, Hex currentHex) { 
        if (potentialSatellites <= 0 || world == null || currentHex == null) return;
        
        Dynasty dynasty = colony.getDynasty();
        if (dynasty == null) return;

        int satellitesToSpawn = Math.min(potentialSatellites, colony.getStatsService().getSpreadingLimit(colony));

        List<Hex> neighbors = HexWaterCrossing.colonizableLandHexes(
                currentHex, HexWaterCrossing.waterCrossRange(dynasty), dynasty);
        Collections.shuffle(neighbors);
        
        int satellitesSpawned = 0;
        Hex firstSpawnedHex = null;
        ColonyStarterService starter = ColonyStarterService.shared();
        
        for (Hex neighbor : neighbors) {
            if (satellitesSpawned >= satellitesToSpawn) break; 
            
            Colony existingColony = neighbor.getColony();
            boolean reclaimable = ColonyStarterService.isReclaimableDeadColony(existingColony);
            
            if (existingColony == null || reclaimable) {
                
                if (reclaimable) {
                    starter.reclaimDeadColonyForSpread(neighbor, dynasty, colony);
                }

                double integrity = dynasty.getGeneticIntegrity();
                double failureChance = 0.0;
                if (integrity <= 0) failureChance = 0.80;
                else if (integrity <= 20) failureChance = 0.40;
                else if (integrity <= 40) failureChance = 0.20;
                else if (integrity <= 60) failureChance = 0.10;
                else if (integrity <= 80) failureChance = 0.05;

                if (GameRandom.nextDouble() < failureChance) {
                    if (colony.isPlayerLoggingTarget()) {
                        colony.logEvent(ColonyLogPrefixes.FAILURE + " " + LanguageStrings.get(LanguageStrings.LOG_FAILURE_SATELLITE));
                    }
                    continue;
                }

                int newId = world.getNextColonyId();

                Colony satellite = new Colony(newId, "", colony.isPlayer());
                satellite.setDynasty(dynasty); 
                satellite.setActive(false); 
                satellite.setAutomationEnabled(!colony.isPlayer()); 
                satellite.setRank(GameConstants.RANK_COLONY);
                neighbor.setColony(satellite);
                if (dynasty != null) {
                    dynasty.discoverHexAndAdjacent(neighbor);
                }
                if (world != null) {
                    world.markColonizedHexIndexDirty();
                }

                starter.initializeNewColony(satellite);

                Colony primaryColony = null;
                for (Colony c : dynasty.getColonies()) {
                    if (c != null && c.isCapital()) {
                        primaryColony = c;
                        break;
                    }
                }

                if (primaryColony != null) {
                    satellite.setHatchRateWorker(primaryColony.getHatchRateWorker());
                    satellite.setHatchRateSoldier(primaryColony.getHatchRateSoldier());
                    satellite.setHatchRateMajor(primaryColony.getHatchRateMajor());
                    satellite.setHatchRateDrone(primaryColony.getHatchRateDrone());
                    satellite.setHatchRatePrincess(primaryColony.getHatchRatePrincess());
                    AntModService.copyModRates(satellite, primaryColony);
                } else {
                    satellite.setHatchRateWorker(colony.getHatchRateWorker());
                    satellite.setHatchRateSoldier(colony.getHatchRateSoldier());
                    satellite.setHatchRateMajor(colony.getHatchRateMajor());
                    satellite.setHatchRateDrone(colony.getHatchRateDrone());
                    satellite.setHatchRatePrincess(colony.getHatchRatePrincess());
                    AntModService.copyModRates(satellite, colony);
                }

                satellitesSpawned++;
                if (firstSpawnedHex == null) {
                    firstSpawnedHex = neighbor;
                }
                if (world != null && dynasty != null) {
                    world.getHistoryService().record(WorldHistoryEventType.COLONY_FOUNDED,
                            LanguageStrings.HISTORY_COLONY_FOUNDED_FMT,
                            dynasty.getId(), satellite.getId(), -1,
                            WorldHistoryEvent.colonyArg(satellite.getId()),
                            WorldHistoryEvent.dynastyArg(dynasty.getId()));
                    if (dynasty.isPlayer() && world.tracksGlobalStats()) {
                        world.getEngine().getGlobalStatsService().recordColonyFounded();
                    }
                }
            }
        }
        
        if (colony.isPlayerLoggingTarget()) {
            if (satellitesSpawned == 1 && firstSpawnedHex != null) {
                colony.logEvent(ColonyLogPrefixes.INFO + " "
                    + LanguageStrings.format(LanguageStrings.LOG_SATELLITE_AT_FMT, firstSpawnedHex.getQ(), firstSpawnedHex.getR()));
            } else if (satellitesSpawned > 1) {
                colony.logEvent(ColonyLogPrefixes.INFO + " "
                    + LanguageStrings.format(LanguageStrings.LOG_SATELLITES_ESTABLISHED_FMT, satellitesSpawned));
            } else if (satellitesSpawned == 0) {
                colony.logEvent(ColonyLogPrefixes.INFO + " " + LanguageStrings.get(LanguageStrings.LOG_SPREADING_FAILED));
            }
        }
    }

    public void runPolicing(Colony colony) {
        if (!colony.hasUpgrade(GameUnlocks.ROLE_POLICE)) return;
        
        int parasiteCount = colony.getParasiteAnts();
        if (parasiteCount == 0) return;
        
        List<Ant> police = getWorkingAnts(colony, GameConstants.ROLE_POLICE);
        if (police.isEmpty()) return;
        
        float detectionRate = colony.getStatsService().getParasiteDetection(colony);
        int parasiteAntsKilled = 0;
        
        for (Ant officer : police) {
            if (parasiteAntsKilled >= parasiteCount) break;
            
            if (GameRandom.nextFloat() < detectionRate) {
                parasiteAntsKilled++;
                colony.getResourceService().addResource(colony, GameConstants.RESOURCE_MEAT, 4);
            }
        }
        
        if (parasiteAntsKilled > 0) {
            colony.logEvent(ColonyLogPrefixes.INFO + " "
                + String.format(LanguageStrings.get(LanguageStrings.LOG_PARASITE_ANTS_ELIMINATED_FMT), parasiteAntsKilled));
            colony.setParasiteAnts(Math.max(0, colony.getParasiteAnts() - parasiteAntsKilled));
        }
    }

    public void runScoutting(Colony colony, Biome biome, Hex currentHex) {
        if (!colony.hasUpgrade(GameUnlocks.ROLE_SCOUT) && !colony.hasUpgrade(GameUnlocks.ROLE_EXPLORER)) return;

        int scoutCount = colony.runsFullSimulation()
                ? colony.getActiveRoleCount(GameConstants.ROLE_SCOUT)
                : colony.getAssignedRoleCount(GameConstants.ROLE_SCOUT);
        int explorerCount = colony.runsFullSimulation()
                ? colony.getActiveRoleCount(GameConstants.ROLE_EXPLORER)
                : colony.getAssignedRoleCount(GameConstants.ROLE_EXPLORER);
        if (scoutCount == 0 && explorerCount == 0) return;

        if (explorerCount > 0) {
            wanderAndScoutHexes(colony, currentHex);
        }

        if (scoutCount == 0) return;

        float chancePerScout = colony.getStatsService().getScoutingRate(colony); 
        float totalChance = scoutCount * chancePerScout;
        boolean wanderedWhenFull = false;

        while (totalChance > 0) {
            boolean found = false;
            
            if (totalChance >= 1.0f) {
                found = true;
                totalChance -= 1.0f;
            } else {
                if (GameRandom.nextFloat() < totalChance) {
                    found = true;
                }
                totalChance = 0; 
            }

            if (found) {
                if (!generateAndAddSource(colony, biome, currentHex, explorerCount == 0 && !wanderedWhenFull)) {
                    wanderedWhenFull = true;
                    break;
                }
            }
        }
    }

    private boolean generateAndAddSource(Colony colony, Biome biome, Hex currentHex, boolean allowWanderFallback) {
        ColonyLocationService locations = colony.getLocationService();
        List<ResourceType> possibleTypes = new ArrayList<>();
        boolean isBurntForest = biome == GameConstants.BIOME_BURNT_FOREST;

        if (!isBurntForest && colony.hasUpgrade(GameUnlocks.ROLE_FORAGER) && !locations.isSourceFull(colony, GameConstants.RESOURCE_PLANT)) {
            possibleTypes.add(GameConstants.RESOURCE_PLANT);
        }
        if (!isBurntForest && colony.hasUpgrade(GameUnlocks.ROLE_HUNTER) && !locations.isSourceFull(colony, GameConstants.RESOURCE_MEAT)) {
            possibleTypes.add(GameConstants.RESOURCE_MEAT);
        }
        if (colony.hasUpgrade(GameUnlocks.ROLE_MINER) && !locations.isSourceFull(colony, GameConstants.RESOURCE_ROCK)
                && biome != null && biome.getMineralAbundance() > 0) {
            possibleTypes.add(GameConstants.RESOURCE_ROCK);
        }
        if (!isBurntForest && colony.hasUpgrade(GameUnlocks.STAT_SCOUTING_2) && !locations.isSourceFull(colony, GameConstants.RESOURCE_FUNGI)
                && biome != null && biome.getMushroomAbundance() > 0) {
            possibleTypes.add(GameConstants.RESOURCE_FUNGI);
        }
        if (colony.hasUpgrade(GameUnlocks.STAT_SCOUTING_3) && !locations.isSourceFull(colony, GameConstants.RESOURCE_RESIN)
                && biome != null && biome.getResinAbundance() > 0) {
            possibleTypes.add(GameConstants.RESOURCE_RESIN);
        }
        if (!isBurntForest && !locations.isSourceFull(colony, GameConstants.RESOURCE_WATER)) {
            possibleTypes.add(GameConstants.RESOURCE_WATER); 
        }

        if (possibleTypes.isEmpty()) {
            if (allowWanderFallback) {
                wanderAndScoutHexes(colony, currentHex);
            }
            return false;
        }
        List<ResourceType> missingCritical = new ArrayList<>();
        if (possibleTypes.contains(GameConstants.RESOURCE_WATER)
                && locations.getTotalQuantityAvailable(GameConstants.RESOURCE_WATER) <= 0) {
            missingCritical.add(GameConstants.RESOURCE_WATER);
        }
        if (colony.canEatFungi() && possibleTypes.contains(GameConstants.RESOURCE_PLANT)
                && locations.getTotalQuantityAvailable(GameConstants.RESOURCE_PLANT) <= 0) {
            missingCritical.add(GameConstants.RESOURCE_PLANT);
        }
        if (colony.canEatMeat() && possibleTypes.contains(GameConstants.RESOURCE_MEAT)
                && locations.getTotalQuantityAvailable(GameConstants.RESOURCE_MEAT) <= 0) {
            missingCritical.add(GameConstants.RESOURCE_MEAT);
        }
        List<ResourceType> pool = missingCritical.isEmpty() ? possibleTypes : missingCritical;
        ResourceType selectedType = pool.get(GameRandom.nextInt(pool.size()));
        
        float abundance = 0f;
        
        if (biome != null) {
            if (selectedType == GameConstants.RESOURCE_PLANT) abundance = biome.getPlantAbundance();
            else if (selectedType == GameConstants.RESOURCE_MEAT) abundance = biome.getAnimalAbundance();
            else if (selectedType == GameConstants.RESOURCE_ROCK) abundance = biome.getMineralAbundance();
            else if (selectedType == GameConstants.RESOURCE_FUNGI) abundance = biome.getMushroomAbundance();
            else if (selectedType == GameConstants.RESOURCE_RESIN) abundance = biome.getResinAbundance();
            else if (selectedType == GameConstants.RESOURCE_WATER) {
                int h = biome.isIsHumid();
                if (h >= 5) abundance = 0.9f;     
                else if (h == 4) abundance = 0.7f;
                else if (h == 3) abundance = 0.5f; 
                else if (h == 2) abundance = 0.3f;
                else if (h == 1) abundance = 0.1f; 
                else abundance = 0.0f;    
            }
        } else {
            abundance = 0.5f; 
        }

        // None (0)
        if (abundance <= 0) return true; 
        
        int quantity = 100; // Small
        float roll = GameRandom.nextFloat();
        
        if (roll < abundance) {
            quantity = 100000; // Huge
        } else {
            float subRoll = GameRandom.nextFloat();
            if (subRoll < 0.33f) {
                quantity = 10000; // Big
            } else if (subRoll < 0.66f) {
                quantity = 1000; // Medium
            } else {
                quantity = 100; // Small
            }
        }

        int gameW = colony.getGameAreaWidth();
        int gameH = colony.getGameAreaHeight();

        if (gameW <= 100) gameW = 2560;
        if (gameH <= 100) gameH = 1440;
        
        int maxDepl = colony.hasUpgrade(GameUnlocks.STAT_HEX_SUSTAIN)
                ? GameNumbers.HEX_SUSTAIN_MAX_DEPLETION_PCT
                : 100;
        int depletionPct = currentHex != null ? currentHex.getResourceDepletionPercentCapped(maxDepl) : 0;
        int depletionExtra = (int) Math.round(
            (depletionPct / 100.0) * GameNumbers.HEX_DEPLETION_SPAWN_BUFFER_EXTRA_MAX);
        depletionExtra = Math.min(depletionExtra, GameNumbers.RESOURCE_SPAWN_BUFFER_EXTRA_CAP);

        int extraMin = GameNumbers.RESOURCE_SPAWN_EXTRA_DISTANCE_MIN + depletionExtra;
        int extraMax = GameNumbers.RESOURCE_SPAWN_EXTRA_DISTANCE_MAX + depletionExtra;
        int extraDistance = extraMin + GameRandom.nextInt(Math.max(1, extraMax - extraMin));

        int displayPx = selectedType.getDisplaySizeForSourceQuantity(quantity);
        NeoPoint entrance = colony.getLocationService().getColonyEntrance(colony);
        Point center = ResourceSourcePlacement.pickSpawnCenter(
                entrance, gameW, gameH, displayPx, extraDistance);
        Point topLeft = ResourceSourcePlacement.topLeftFromCenter(center.x, center.y, displayPx);

        ResourceSource source = new ResourceSource(selectedType, quantity, topLeft.x, topLeft.y);
        if (colony.getLocationService().addSource(colony, source) && currentHex != null) {
            currentHex.recordGeneratedResourceSource(selectedType);
            if (colony.getDynasty() != null && colony.getDynasty().getOwningWorld() != null) {
                World world = colony.getDynasty().getOwningWorld();
                world.getBiomeTransformationService().checkOverharvestDepletion(world, colony, currentHex);
            }
        }
        return true;
    }

    private long scoutWanderStep = 0L;

    private void wanderAndScoutHexes(Colony colony, Hex currentHex) {
        if (colony == null || currentHex == null) {
            return;
        }
        Dynasty dynasty = colony.getDynasty();
        if (dynasty == null) {
            return;
        }
        World world = dynasty.getOwningWorld();
        if (world == null || world.getHexes() == null || world.getHexes().isEmpty()) {
            return;
        }
        boolean hasExplorer = (colony.runsFullSimulation()
                ? colony.getActiveRoleCount(GameConstants.ROLE_EXPLORER)
                : colony.getAssignedRoleCount(GameConstants.ROLE_EXPLORER)) > 0;
        int maxDist = hasExplorer ? 10 : 5;
        int closestDist = Integer.MAX_VALUE;
        List<Hex> candidates = new ArrayList<>();
        if (hasLinkedNeighbor(currentHex)) {
            List<Hex> ring = new ArrayList<>();
            Set<Hex> visited = new HashSet<>();
            ring.add(currentHex);
            visited.add(currentHex);
            for (int dist = 1; dist <= maxDist && !ring.isEmpty(); dist++) {
                List<Hex> nextRing = new ArrayList<>();
                for (Hex cur : ring) {
                    for (Hex n : cur.getAdjacentNeighbors()) {
                        if (n == null || !visited.add(n)) {
                            continue;
                        }
                        nextRing.add(n);
                        if (dynasty.isHexKnown(n.getQ(), n.getR())) {
                            continue;
                        }
                        if (!hasExplorer && HexWaterCrossing.isOceanHex(n) && !HexWaterCrossing.touchesLand(n)) {
                            continue;
                        }
                        candidates.add(n);
                    }
                }
                if (!candidates.isEmpty()) {
                    closestDist = dist;
                    break;
                }
                ring = nextRing;
            }
        } else {
            int curQ = currentHex.getQ();
            int curR = currentHex.getR();
            for (Hex h : world.getHexes()) {
                if (h == null || dynasty.isHexKnown(h.getQ(), h.getR())) {
                    continue;
                }
                if (!hasExplorer && HexWaterCrossing.isOceanHex(h) && !HexWaterCrossing.touchesLand(h)) {
                    continue;
                }
                int dist = GameNumbers.axialHexDistance(curQ, curR, h.getQ(), h.getR());
                if (dist <= 0 || dist > maxDist) {
                    continue;
                }
                if (dist < closestDist) {
                    closestDist = dist;
                    candidates.clear();
                    candidates.add(h);
                } else if (dist == closestDist) {
                    candidates.add(h);
                }
            }
        }
        if (candidates.isEmpty()) {
            return;
        }
        float scoutingRate = colony.getStatsService() != null ? colony.getStatsService().getScoutingRate(colony) : 0.05f;
        if (scoutingRate <= 0f && hasExplorer) {
            scoutingRate = 0.1f;
        }
        float baseMult = hasExplorer ? 5.0f : 2.5f;
        float chance = Math.max(0.05f, Math.min(hasExplorer ? 0.95f : 0.85f, (scoutingRate * baseMult) / (closestDist + 1)));
        long seed = (long) colony.getId() * 1000003L + (++scoutWanderStep) * 37L + (world != null ? (long) world.getYear() * 100000L + world.getDay() * 24L + world.getHour() : 0L);
        float roll = (GameRandom.seededNextInt(seed, 10000)) / 10000.0f;
        if (roll < chance) {
            int idx = GameRandom.seededNextInt(seed ^ 0x5DEECE66DL, candidates.size());
            Hex target = candidates.get(idx);
            dynasty.discoverHex(target);
            dynasty.incrementExploredHexCount();
            colony.logEvent(ColonyLogPrefixes.SUCCESS + " "
                    + LanguageStrings.format(LanguageStrings.ALERT_SCOUT_DISCOVERED_HEX, colony.getName(), target.getQ(), target.getR()));
        }
    }

    private static boolean hasLinkedNeighbor(Hex hex) {
        return hex.getNorth() != null
                || hex.getNorthWest() != null
                || hex.getNorthEast() != null
                || hex.getSouth() != null
                || hex.getSouthWest() != null
                || hex.getSouthEast() != null;
    }

    public void runNuptial(Colony colony, World world, Hex currentHex) {
        if (!colony.hasUpgrade(GameUnlocks.TYPE_PRINCESS)) {
            return;
        }

        ColonyPopulationSummary summary = colony.getPopulationSummary();
        if (summary != null) {
            runSummarizedNuptial(colony, summary, world, currentHex);
            return;
        }

        colony.getPopulationService().runPrincessRoleAssignment(colony, null);

        List<Ant> allDrones = collectAvailableDrones(colony);
        List<Ant> breederPrincesses = collectBreederPrincesses(colony);
        if (allDrones.isEmpty() || breederPrincesses.isEmpty()) {
            return;
        }

        int potentialQueens = Math.min(allDrones.size(), breederPrincesses.size());
        int currentQueens = colony.getQueens().size();
        int maxQueens = colony.getStatsService().getQueensCapacity(colony);
        int spaceAvailable = maxQueens - currentQueens;
        int queensToAdd = 0;
        int queensLeaving = 0;
        boolean queenless = currentQueens == 0;

        if (spaceAvailable > 0) {
            queensToAdd = Math.min(spaceAvailable, potentialQueens);
            if (!queenless) {
                queensLeaving = potentialQueens - queensToAdd;
            }
        } else if (!queenless) {
            queensLeaving = potentialQueens;
        }

        if (queenless && queensToAdd <= 0) {
            return;
        }

        int pairsToFly = queenless ? queensToAdd : potentialQueens;
        for (int i = 0; i < pairsToFly; i++) {
            allDrones.get(i).setNuptial(true);
            breederPrincesses.get(i).setNuptial(true);
        }

        for (int i = 0; i < queensToAdd; i++) {
            Ant breeder = breederPrincesses.get(i);
            Ant newQueen = new Ant(colony, GameConstants.CLASS_QUEEN);
            AntModService.inheritMod(breeder, newQueen, colony);
            newQueen.setDimension(WorldSpaces.UNDERWORLD);

            Rectangle royal = colony.getPhysicsService().getRoomBounds(colony, WorldSpaces.ROYAL_CHAMBER);
            if (royal != null) {
                newQueen.setPosition(colony.getPhysicsService().getSpecificRoomPoint(colony, royal));
            }

            colony.getQueens().add(newQueen);
        }

        if (queensToAdd > 0) {
            colony.setDaysWithoutQueen(0);
        }

        if (!colony.isActive() && pairsToFly > 0) {
            Set<Ant> flownDrones = Collections.newSetFromMap(new IdentityHashMap<>(pairsToFly * 2));
            Set<Ant> flownPrincesses = Collections.newSetFromMap(new IdentityHashMap<>(pairsToFly * 2));
            for (int i = 0; i < pairsToFly; i++) {
                flownDrones.add(allDrones.get(i));
                flownPrincesses.add(breederPrincesses.get(i));
            }
            if (colony.getDrones() != null) {
                colony.getDrones().removeIf(flownDrones::contains);
            }
            if (colony.getPrincesses() != null) {
                colony.getPrincesses().removeIf(flownPrincesses::contains);
            }
        }

        colony.logEvent(ColonyLogPrefixes.NUPTIAL + " "
            + String.format(LanguageStrings.get(LanguageStrings.LOG_NUPTIAL_QUEENS_FMT), queensToAdd));

        if (colony.getDynasty() != null) {
            colony.getDynasty().incrementNuptialFlights();
        }
        if (world != null) {
            Dynasty dynasty = colony.getDynasty();
            world.getHistoryService().record(WorldHistoryEventType.NUPTIAL_FLIGHT,
                    LanguageStrings.HISTORY_NUPTIAL_FLIGHT_FMT,
                    dynasty != null ? dynasty.getId() : -1, colony.getId(), -1,
                    WorldHistoryEvent.colonyArg(colony.getId()),
                    WorldHistoryEvent.plainArg(queensToAdd),
                    WorldHistoryEvent.plainArg(queensLeaving));
        }

        if (queensLeaving > 0) {
            runSpreading(colony, queensLeaving, world, currentHex);
        }
    }

    private void runSummarizedNuptial(
            Colony colony, ColonyPopulationSummary summary, World world, Hex currentHex) {
        int availableDrones = summary.getAvailableForTrade(GameConstants.CLASS_DRONE);
        int availableBreeders = computeSummarizedBreederCount(colony, summary);
        if (availableDrones <= 0 || availableBreeders <= 0) {
            return;
        }

        int potentialQueens = Math.min(availableDrones, availableBreeders);
        int currentQueens = summary.getCount(GameConstants.CLASS_QUEEN);
        int maxQueens = colony.getStatsService().getQueensCapacity(colony);
        int spaceAvailable = maxQueens - currentQueens;
        int queensToAdd = 0;
        int queensLeaving = 0;
        boolean queenless = currentQueens == 0;

        if (spaceAvailable > 0) {
            queensToAdd = Math.min(spaceAvailable, potentialQueens);
            if (!queenless) {
                queensLeaving = potentialQueens - queensToAdd;
            }
        } else if (!queenless) {
            queensLeaving = potentialQueens;
        }

        if (queenless && queensToAdd <= 0) {
            return;
        }

        int pairsToFly = queenless ? queensToAdd : potentialQueens;
        if (pairsToFly <= 0) {
            return;
        }

        summary.removeFromClass(GameConstants.CLASS_DRONE, pairsToFly);
        Map<Integer, Integer> removedMods =
                summary.removeFromClassReturningMods(GameConstants.CLASS_PRINCESS, pairsToFly);

        for (int i = 0; i < queensToAdd; i++) {
            int inheritedCode = summary.sampleModCode(removedMods);
            summary.addAnts(GameConstants.CLASS_QUEEN, 1, 0, inheritedCode);
        }

        if (queensToAdd > 0) {
            colony.setDaysWithoutQueen(0);
        }
        colony.invalidateActiveRoleCountCache();
        colony.markRoleAssignmentDirty();

        colony.logEvent(ColonyLogPrefixes.NUPTIAL + " "
            + String.format(LanguageStrings.get(LanguageStrings.LOG_NUPTIAL_QUEENS_FMT), queensToAdd));

        if (colony.getDynasty() != null) {
            colony.getDynasty().incrementNuptialFlights();
        }
        if (world != null) {
            Dynasty dynasty = colony.getDynasty();
            world.getHistoryService().record(WorldHistoryEventType.NUPTIAL_FLIGHT,
                    LanguageStrings.HISTORY_NUPTIAL_FLIGHT_FMT,
                    dynasty != null ? dynasty.getId() : -1, colony.getId(), -1,
                    WorldHistoryEvent.colonyArg(colony.getId()),
                    WorldHistoryEvent.plainArg(queensToAdd),
                    WorldHistoryEvent.plainArg(queensLeaving));
        }

        if (queensLeaving > 0) {
            runSpreading(colony, queensLeaving, world, currentHex);
        }
    }

    private static int computeSummarizedBreederCount(Colony colony, ColonyPopulationSummary summary) {
        int availablePrincesses = summary.getAvailableForTrade(GameConstants.CLASS_PRINCESS);
        if (availablePrincesses <= 0) {
            return 0;
        }
        int nonBreederQuotas = 0;
        for (AntRole role : GameConstants.getAntRoles()) {
            if (role != null
                    && role.getAntClass() == GameConstants.CLASS_PRINCESS
                    && role != GameConstants.ROLE_BREEDER) {
                nonBreederQuotas += colony.getAssignedRoleCount(role);
            }
        }
        return Math.max(0, availablePrincesses - nonBreederQuotas);
    }

    public static boolean meetsNuptialRequirements(Colony colony) {
        if (colony == null || !colony.hasUpgrade(GameUnlocks.TYPE_PRINCESS)) {
            return false;
        }
        ColonyPopulationSummary summary = colony.getPopulationSummary();
        if (summary != null) {
            return summary.getAvailableForTrade(GameConstants.CLASS_DRONE) > 0
                    && computeSummarizedBreederCount(colony, summary) > 0;
        }
        if (colony.getDrones().isEmpty() || colony.getPrincesses().isEmpty()) {
            return false;
        }
        colony.getPopulationService().runPrincessRoleAssignment(colony, null);
        return !collectAvailableDrones(colony).isEmpty()
                && !collectBreederPrincesses(colony).isEmpty();
    }

    private static List<Ant> collectAvailableDrones(Colony colony) {
        List<Ant> drones = new ArrayList<>();
        for (Ant drone : colony.getDrones()) {
            if (!drone.isOnTrade() && !drone.isNuptial()) {
                drones.add(drone);
            }
        }
        return drones;
    }

    private static List<Ant> collectBreederPrincesses(Colony colony) {
        List<Ant> breeders = new ArrayList<>();
        for (Ant princess : colony.getPrincesses()) {
            if (princess.getRole() == GameConstants.ROLE_BREEDER
                    && !princess.isOnTrade() && !princess.isNuptial()) {
                breeders.add(princess);
            }
        }
        if (!breeders.isEmpty()) {
            return breeders;
        }

        int quota = colony.getAssignedRoleCount(GameConstants.ROLE_BREEDER);
        if (quota <= 0 || !colony.hasUpgrade(GameUnlocks.ROLE_BREEDER)) {
            return breeders;
        }

        for (Ant princess : colony.getPrincesses()) {
            if (princess.isOnTrade() || princess.isNuptial()) {
                continue;
            }
            princess.setRole(GameConstants.ROLE_BREEDER);
            breeders.add(princess);
            if (breeders.size() >= quota) {
                break;
            }
        }
        return breeders;
    }

    public static boolean establishQueenFromBreederPair(Colony capital, Colony target) {
        if (capital == null || target == null || capital == target) {
            return false;
        }
        if (!capital.hasUpgrade(GameUnlocks.TYPE_PRINCESS) || !capital.hasUpgrade(GameUnlocks.ROLE_BREEDER)) {
            return false;
        }

        Ant drone = null;
        for (Ant candidate : capital.getDrones()) {
            if (!candidate.isOnTrade() && !candidate.isNuptial()) {
                drone = candidate;
                break;
            }
        }
        Ant breeder = null;
        for (Ant candidate : capital.getPrincesses()) {
            if (candidate.getRole() == GameConstants.ROLE_BREEDER
                    && !candidate.isOnTrade() && !candidate.isNuptial()) {
                breeder = candidate;
                break;
            }
        }
        if (drone == null || breeder == null) {
            return false;
        }

        capital.getDrones().remove(drone);
        capital.getPrincesses().remove(breeder);

        Ant queen = new Ant(target, GameConstants.CLASS_QUEEN);
        queen.setDimension(WorldSpaces.UNDERWORLD);
        queen.setRole(GameConstants.ROLE_LAYER);
        Rectangle royal = target.getPhysicsService().getRoomBounds(target, WorldSpaces.ROYAL_CHAMBER);
        if (royal != null) {
            queen.setPosition(target.getPhysicsService().getSpecificRoomPoint(target, royal));
        }
        target.getQueens().add(queen);
        target.setDaysWithoutQueen(0);
        target.setPeaceAssignedRoleCount(GameConstants.ROLE_LAYER,
                target.getPeaceAssignedRoleCount(GameConstants.ROLE_LAYER) + 1);
        ColonyStarterService.shared().reestablishCapturedColony(capital, target);
        ColonyMilitaryService.refreshColonyMilitaryPower(capital);
        return true;
    }

    public void runGraveKeeping(Colony colony) {
        List<Ant> gravers = getWorkingAnts(colony, GameConstants.ROLE_GRAVER);
        int graverCount = gravers.size();

        if (colony.hasBuilding(GameUnlocks.PASSIVE_GRAVE)) {
            if (colony.hasUpgrade(GameUnlocks.STAT_PASSIVE_1)) {
                graverCount += 2;
            } else { 
                graverCount += 1; 
            }
        }
        graverCount += colony.getBugHandlingService().getDermestidGraveBonus(colony);
        
        boolean hasBodies = !colony.getDeadAnts().isEmpty();
        for (Ant graver : gravers) {
            graver.clearLoad();
            if (hasBodies && GameRandom.nextDouble() < 0.5) {
                graver.setCarryingAnt(GameConstants.CLASS_DEAD);
            }
        }
        
        if (graverCount == 0 || !hasBodies) return;
        
        int toClean = Math.min(graverCount * (int) colony.getStatsService().getGravingRate(colony), colony.getDeadAnts().size());
        if (toClean > 0) {
            colony.getDeadAnts().subList(0, toClean).clear();
        }
    }
    
    public void runComposting(Colony colony) {
        if (!colony.hasBuilding(GameUnlocks.BUILDING_COMPOSTER)) return;
        
        List<Ant> deadAnts = colony.getDeadAnts();
        List<Ant> gravers = getWorkingAnts(colony, GameConstants.ROLE_GRAVER);
        int potentialCompost = (int) colony.getStatsService().getGravingRate(colony) * gravers.size();
        
        if (potentialCompost == 0 || deadAnts.isEmpty()) return;

        int actualToCompost = Math.min(potentialCompost, deadAnts.size());
        deadAnts.subList(0, actualToCompost).clear();

        int foodGain = actualToCompost * 4; 
        if (!colony.canEatFungi() && colony.canEatMeat()) {
            colony.getResourceService().addResource(colony, GameConstants.RESOURCE_MEAT, foodGain);
        } else {
            colony.getResourceService().addResource(colony, GameConstants.RESOURCE_FUNGI, foodGain);
        }
        
        if (actualToCompost > 0 && colony.isPlayerLoggingTarget()) {
            String msg = ColonyLogPrefixes.COMPOST + " "
                    + LanguageStrings.format(LanguageStrings.LOG_COMPOST_RECYCLED_FMT, actualToCompost);
            if (actualToCompost >= 100) {
                colony.logEvent(msg);
            } else {
                colony.logHistoryOnly(msg);
            }
        }
    }

    public void runResearch(Colony colony) {
        if (!colony.hasUpgrade(GameUnlocks.ROLE_RESEARCHER)) return;
        
        Dynasty dynasty = colony.getDynasty();
        if (dynasty == null) return;

        int researcherCount = colony.getActiveRoleCount(GameConstants.ROLE_RESEARCHER);        
        if (colony.hasBuilding(GameUnlocks.PASSIVE_LAB)) {
            if (colony.hasUpgrade(GameUnlocks.STAT_PASSIVE_1)) {
                researcherCount += 2;
            } else { 
                researcherCount += 1; 
            }
        }

        int assistantCount = colony.getActiveRoleCount(GameConstants.ROLE_ASSISTANT);        
        if (researcherCount > 0 || assistantCount > 0) {
            int speed = colony.getStatsService().getResearchSpeed(colony);
            
            if (dynasty.getCurrentAssimilation() != null) {
                double power = (researcherCount * speed + assistantCount * (speed / (double) GameNumbers.RESEARCH_ASSISTANT_EFFICIENCY_DIVISOR)) / 10.0;
                dynasty.addAssimilationProgress(power);
                
                if (dynasty.getAssimilationProgress() >= dynasty.getAssimilationTargetCost()) {
                    Assimilation a = dynasty.getCurrentAssimilation();
                    dynasty.unlockUpgrade(a.getReward());
                    dynasty.completeAssimilation(a);
                    colony.logEvent(ColonyLogPrefixes.SUCCESS + " "
                        + String.format(LanguageStrings.get(LanguageStrings.LOG_SUCCESS_ASSIMILATION_FMT),
                            a.getName(), a.getReward().getFlavorName()));
                    
                    dynasty.setCurrentAssimilation(null);
                    dynasty.setAssimilationProgress(0);
                    if (colony.isPlayer()) {
                        SfxService.play(SoundEffects.ASSIMILATION);
                    }
                }
            } else {
                int queenGain = researcherCount * speed;
                int assistantGain = (int) (assistantCount * (speed / (double) GameNumbers.RESEARCH_ASSISTANT_EFFICIENCY_DIVISOR));
                colony.addResearchPoints(queenGain + assistantGain);
            }
        }
    }

    public void runBuilding(Colony colony) {
        if (colony.getCurrentBuildingProject() == null) return;

        double efficiency = colony.getStatsService().getConstructionEfficiency(colony);
        if (efficiency <= 0) return;

        colony.setBuildingProgressHours(colony.getBuildingProgressHours() + 1.0);
        double requiredHours = colony.getStatsService().getEffectiveBuildTime(colony, colony.getCurrentBuildingProject())
                / efficiency;

        if (colony.getBuildingProgressHours() >= requiredHours) {
            colony.unlockBuilding(colony.getCurrentBuildingProject());
            colony.logEvent(ColonyLogPrefixes.SUCCESS + " " + colony.getCurrentBuildingProject().getName());
            if (colony.isPlayer()) {
                SfxService.play(SoundEffects.BUILDING_END);
            }
            colony.setCurrentBuildingProject(null);
            colony.setBuildingProgressHours(0.0);
        }
    }

    public void runTunnelConstruction(Colony colony) {
        Tunnel tunnel = colony.getCurrentTunnelProject();
        if (tunnel == null || tunnel.isComplete()) {
            colony.setCurrentTunnelProject(null);
            return;
        }

        int engineers = colony.getAssignedRoleCount(GameConstants.ROLE_ENGINEER);
        int borers = colony.getAssignedRoleCount(GameConstants.ROLE_BORER);

        if (engineers <= 0 && borers <= 0) return;

        double hourlyProgress = (engineers * 1.0) + (borers * 100.0);
        tunnel.addProgress(hourlyProgress);

        if (tunnel.isComplete()) {
            colony.logEvent(ColonyLogPrefixes.SUCCESS + " " + LanguageStrings.get(LanguageStrings.LOG_SUCCESS_TUNNEL));
            colony.setCurrentTunnelProject(null);
        }
    }

    public void runBridgeConstruction(Colony colony) {
        Bridge bridge = colony.getCurrentBridgeProject();
        if (bridge == null || bridge.isComplete()) {
            colony.setCurrentBridgeProject(null);
            return;
        }

        int engineers = colony.getAssignedRoleCount(GameConstants.ROLE_ENGINEER);
        int borers = colony.getAssignedRoleCount(GameConstants.ROLE_BORER);

        if (engineers <= 0 && borers <= 0) return;

        double hourlyProgress = (engineers * 1.0) + (borers * 100.0);
        bridge.addProgress(hourlyProgress);

        if (bridge.isComplete()) {
            colony.logEvent(ColonyLogPrefixes.SUCCESS + " " + LanguageStrings.get(LanguageStrings.LOG_SUCCESS_BRIDGE));
            colony.setCurrentBridgeProject(null);
        }
    }
}
