package com.grimidk.formicempire.classes.entities.services.colony;

import com.grimidk.formicempire.classes.entities.critter.Ant;
import com.grimidk.formicempire.classes.entities.dynasty.Colony;
import com.grimidk.formicempire.classes.entities.dynasty.ColonyPopulationSummary;
import com.grimidk.formicempire.classes.entities.dynasty.Dynasty;
import com.grimidk.formicempire.classes.infrasctructure.Engine;
import com.grimidk.formicempire.classes.infrasctructure.i18n.ColonyLogPrefixes;
import com.grimidk.formicempire.classes.infrasctructure.i18n.ColonyLogTexts;
import com.grimidk.formicempire.classes.infrasctructure.registries.DeathCause;
import com.grimidk.formicempire.classes.constants.world.Biome;
import com.grimidk.formicempire.classes.constants.world.Season;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameNumbers;
import com.grimidk.formicempire.classes.infrasctructure.util.GameRandom;
import com.grimidk.formicempire.classes.infrasctructure.i18n.LanguageStrings;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameUnlocks;
import com.grimidk.formicempire.classes.constants.critter.ant.AntClass;
import com.grimidk.formicempire.classes.constants.critter.ant.AntModProfile;
import com.grimidk.formicempire.classes.constants.critter.ant.AntRole;
import com.grimidk.formicempire.classes.constants.world.Temperature;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class ColonyPopulationService {

    // --- Role Management ---
    private void assignRolesForType(Colony colony, List<Ant> ants, AntClass type, Engine engine) {
        AntRole defaultRole = Engine.resolveDefaultRoleForAntClass(type, engine);
        if (defaultRole == null) return;
        
        List<Ant> tradeAnts = new ArrayList<>();
        List<Ant> availableAnts = new ArrayList<>();
        
        for (Ant ant : ants) {
            if (ant.isOnTrade()) {
                tradeAnts.add(ant);
            } else {
                ant.setRole(defaultRole);
                availableAnts.add(ant);
            }
        }
        
        Map<AntRole, Integer> assignedRoleCounts = colony.getAssignedRoleCounts();
        boolean[] taken = new boolean[availableAnts.size()];

        for (Map.Entry<AntRole, Integer> entry : assignedRoleCounts.entrySet()) {
            AntRole role = entry.getKey();
            if (role.getAntClass() != type) continue;
            if (role.equals(defaultRole)) continue; 
            
            int desiredCount = entry.getValue();
            
            int currentlyOnTradeWithThisRole = 0;
            for (Ant ta : tradeAnts) {
                if (ta.getRole() != null && ta.getRole().equals(role)) {
                    currentlyOnTradeWithThisRole++;
                }
            }
            
            int neededCount = Math.max(0, desiredCount - currentlyOnTradeWithThisRole);
            int assignedCount = 0;
            Set<Integer> allowedMods = colony.getAllowedSpecialModIdsForRole(role);

            for (int i = 0; i < availableAnts.size() && assignedCount < neededCount; i++) {
                if (taken[i]) {
                    continue;
                }
                Ant antToAssign = availableAnts.get(i);
                if (!AntModService.isAntEligibleForRole(antToAssign, role, allowedMods)) {
                    continue;
                }
                antToAssign.setRole(role);
                taken[i] = true;
                assignedCount++;
            }
        }
    }

    public void runPrincessRoleAssignment(Colony colony, Engine engine) {
        if (colony == null || colony.isPopulationSummarized()) {
            return;
        }
        assignRolesForType(colony, colony.getPrincesses(), GameConstants.CLASS_PRINCESS, engine);
    }

    public void runRoleAssignment(Colony colony, Engine engine) {
        assignRolesForType(colony, colony.getWorkers(), GameConstants.CLASS_WORKER, engine);
        assignRolesForType(colony, colony.getSoldiers(), GameConstants.CLASS_SOLDIER, engine);
        assignRolesForType(colony, colony.getMajors(), GameConstants.CLASS_MAJOR, engine);
        assignRolesForType(colony, colony.getPrincesses(), GameConstants.CLASS_PRINCESS, engine);
        assignRolesForType(colony, colony.getQueens(), GameConstants.CLASS_QUEEN, engine);
    }

    // --- Hatching & Lifecycle ---
    private AntClass determineHatchType(Colony colony) {
        double rand = GameRandom.nextDouble() * 100.0;
        double cumulative = 0.0;
        
        cumulative += colony.getHatchRateWorker();
        if (rand < cumulative) return GameConstants.CLASS_WORKER;
        
        if (colony.hasUpgrade(GameUnlocks.TYPE_SOLDIER)) {
            cumulative += colony.getHatchRateSoldier();
            if (rand < cumulative) return GameConstants.CLASS_SOLDIER;
        }
        if (colony.hasUpgrade(GameUnlocks.TYPE_MAJOR)) {
            cumulative += colony.getHatchRateMajor();
            if (rand < cumulative) return GameConstants.CLASS_MAJOR;
        }
        if (colony.hasUpgrade(GameUnlocks.TYPE_PRINCESS)) {
            cumulative += colony.getHatchRateDrone();
            if (rand < cumulative) return GameConstants.CLASS_DRONE;
            cumulative += colony.getHatchRatePrincess();
            if (rand < cumulative) return GameConstants.CLASS_PRINCESS;
        }
        return GameConstants.CLASS_WORKER;
    }

    private void evolveAnts(Colony colony, List<Ant> sourceList, List<Ant> destList, AntClass newType) {
        if (sourceList == null || sourceList.isEmpty()) {
            return;
        }
        List<Ant> antsToEvolve = new ArrayList<>();
        int growthTime = colony.getStatsService().getGrowthTime(colony);
        
        for (Ant ant : sourceList) {
            if (ant.getAge() >= growthTime) {
                antsToEvolve.add(ant);
            }
        }
        if (antsToEvolve.isEmpty()) {
            return;
        }
        for (Ant ant : antsToEvolve) {
            ant.transform(colony, newType); 
        }
        destList.addAll(antsToEvolve);
        if (antsToEvolve.size() == sourceList.size()) {
            sourceList.clear();
        } else {
            Set<Ant> evolvedSet = Collections.newSetFromMap(new IdentityHashMap<>(antsToEvolve.size() * 2));
            evolvedSet.addAll(antsToEvolve);
            sourceList.removeIf(evolvedSet::contains);
        }
    }

    private void hatchPupae(Colony colony) {
        List<Ant> pupae = colony.getPupae();
        if (pupae == null || pupae.isEmpty()) {
            return;
        }
        List<Ant> pupaeToHatch = new ArrayList<>();
        int growthTime = colony.getStatsService().getGrowthTime(colony);
        
        for (Ant pupa : pupae) {
            if (pupa.getAge() >= growthTime) {
                pupaeToHatch.add(pupa);
            }
        }
        if (pupaeToHatch.isEmpty()) {
            return;
        }
        Map<AntClass, List<Ant>> hatchedByType = new HashMap<>();
        for (Ant pupa : pupaeToHatch) {
            AntClass newType = determineHatchType(colony);
            pupa.transform(colony, newType);
            if (AntModService.isEligibleClass(newType)) {
                pupa.setModProfile(AntModService.rollProfile(colony, newType));
                AntModService.applyModStats(pupa, colony);
            }
            hatchedByType.computeIfAbsent(newType, ignored -> new ArrayList<>()).add(pupa);
        }
        for (Map.Entry<AntClass, List<Ant>> entry : hatchedByType.entrySet()) {
            colony.getAntsByClass(entry.getKey()).addAll(entry.getValue());
        }
        if (pupaeToHatch.size() == pupae.size()) {
            pupae.clear();
        } else {
            Set<Ant> hatchedSet = Collections.newSetFromMap(new IdentityHashMap<>(pupaeToHatch.size() * 2));
            hatchedSet.addAll(pupaeToHatch);
            pupae.removeIf(hatchedSet::contains);
        }
    }

    private void applyAutomatedHatchRates(Colony colony) {
        Dynasty dynasty = colony.getDynasty();
        float s = colony.hasUpgrade(GameUnlocks.TYPE_SOLDIER) ? 15.0f : 0f;
        float m = colony.hasUpgrade(GameUnlocks.TYPE_MAJOR) ? 5.0f : 0f;
        float p = 0f;
        float d = 0f;

        if (!colony.canEatFungi() && colony.hasUpgrade(GameUnlocks.TYPE_SOLDIER)) {
            int proteinCap = colony.getStatsService().getProteinCapacity(colony);
            int workers = colony.getWorkers() != null ? colony.getWorkers().size() : 0;
            int soldiers = colony.getSoldiers() != null ? colony.getSoldiers().size() : 0;
            s = (proteinCap > 0 && colony.getProtein() < proteinCap * 0.30)
                    || soldiers < Math.max(6, workers / 4)
                    ? 30.0f
                    : 22.0f;
        }

        if (colony.hasUpgrade(GameUnlocks.TYPE_PRINCESS)) {
            if (colony.getQueens().isEmpty()) {
                p = 8.0f;
                d = 2.0f;
            } else if (dynasty != null && dynasty.getColonies().size() < 2) {
                p = 5.0f;
                d = 2.0f;
            } else {
                p = 4.0f;
                d = 1.0f;
            }
        }

        if (dynasty != null && dynasty.isAtWar()) {
            if (colony.hasUpgrade(GameUnlocks.TYPE_SOLDIER)) {
                s = Math.min(38.0f, s + 8.0f);
            }
            if (colony.hasUpgrade(GameUnlocks.TYPE_MAJOR)) {
                m = Math.min(14.0f, m + 5.0f);
            }
        }

        float nonWorker = s + m + p + d;
        if (nonWorker > 52.0f) {
            float scale = 52.0f / nonWorker;
            s *= scale;
            m *= scale;
            p *= scale;
            d *= scale;
            nonWorker = s + m + p + d;
        }
        float w = 100.0f - nonWorker;

        colony.setHatchRate(GameConstants.CLASS_WORKER, w);
        colony.setHatchRate(GameConstants.CLASS_SOLDIER, s);
        colony.setHatchRate(GameConstants.CLASS_MAJOR, m);
        colony.setHatchRate(GameConstants.CLASS_PRINCESS, p);
        colony.setHatchRate(GameConstants.CLASS_DRONE, d);
        AntModService.applyAutomatedModRates(colony);
    }

    public void runHatching(Colony colony){
        if (colony.isAutomationEnabled() || (!colony.isPlayer() && colony.isCapital())) {
            applyAutomatedHatchRates(colony);
        }

        ColonyPopulationSummary summary = colony.getPopulationSummary();
        if (summary != null) {
            int growthTime = colony.getStatsService().getGrowthTime(colony);
            int readyPupae = summary.extractBroodReadyToEvolve(GameConstants.CLASS_PUPA, growthTime);
            if (readyPupae > 0) {
                hatchSummarizedPupae(colony, summary, readyPupae);
            }
            int readyLarvae = summary.extractBroodReadyToEvolve(GameConstants.CLASS_LARVA, growthTime);
            if (readyLarvae > 0) {
                summary.addAnts(GameConstants.CLASS_PUPA, readyLarvae, 0, AntModProfile.STANDARD_CODE);
            }
            int readyEggs = summary.extractBroodReadyToEvolve(GameConstants.CLASS_EGG, growthTime);
            if (readyEggs > 0) {
                summary.addAnts(GameConstants.CLASS_LARVA, readyEggs, 0, AntModProfile.STANDARD_CODE);
            }
            return;
        }

        hatchPupae(colony);
        evolveAnts(colony, colony.getLarvae(), colony.getPupae(), GameConstants.CLASS_PUPA);
        evolveAnts(colony, colony.getEggs(), colony.getLarvae(), GameConstants.CLASS_LARVA);
    }

    private void hatchSummarizedPupae(Colony colony, ColonyPopulationSummary summary, int count) {
        if (count <= 32) {
            Map<AntClass, Integer> hatchedCounts = new HashMap<>(8);
            for (int i = 0; i < count; i++) {
                hatchedCounts.merge(determineHatchType(colony), 1, Integer::sum);
            }
            for (Map.Entry<AntClass, Integer> entry : hatchedCounts.entrySet()) {
                AntClass newType = entry.getKey();
                int c = entry.getValue();
                Map<Integer, Integer> modCounts = AntModService.rollProfileCounts(colony, newType, c);
                summary.addAntsWithModCounts(newType, c, 0, modCounts);
            }
            return;
        }
        boolean hasSoldier = colony.hasUpgrade(GameUnlocks.TYPE_SOLDIER);
        boolean hasMajor = colony.hasUpgrade(GameUnlocks.TYPE_MAJOR);
        boolean hasPrincess = colony.hasUpgrade(GameUnlocks.TYPE_PRINCESS);

        double sPct = hasSoldier ? Math.max(0.0, colony.getHatchRateSoldier()) : 0.0;
        double mPct = hasMajor ? Math.max(0.0, colony.getHatchRateMajor()) : 0.0;
        double dPct = hasPrincess ? Math.max(0.0, colony.getHatchRateDrone()) : 0.0;
        double pPct = hasPrincess ? Math.max(0.0, colony.getHatchRatePrincess()) : 0.0;
        double wPct = Math.max(0.0, 100.0 - Math.min(100.0, sPct + mPct + dPct + pPct));
        double sumPct = wPct + sPct + mPct + dPct + pPct;
        if (sumPct <= 0.0) {
            wPct = 100.0;
            sumPct = 100.0;
        }
        AntClass[] targets = {
            GameConstants.CLASS_WORKER,
            GameConstants.CLASS_SOLDIER,
            GameConstants.CLASS_MAJOR,
            GameConstants.CLASS_DRONE,
            GameConstants.CLASS_PRINCESS
        };
        double[] pcts = {wPct, sPct, mPct, dPct, pPct};
        int[] counts = new int[targets.length];
        double[] frac = new double[targets.length];
        int assigned = 0;
        for (int i = 0; i < targets.length; i++) {
            if (pcts[i] <= 0.0) {
                continue;
            }
            double exact = count * (pcts[i] / sumPct);
            int floor = (int) exact;
            counts[i] = floor;
            frac[i] = exact - floor;
            assigned += floor;
        }
        int rem = count - assigned;
        while (rem > 0) {
            int best = 0;
            double bestFrac = -1.0;
            for (int i = 0; i < targets.length; i++) {
                if (pcts[i] > 0.0 && frac[i] > bestFrac) {
                    bestFrac = frac[i];
                    best = i;
                }
            }
            counts[best]++;
            frac[best] = -1.0;
            rem--;
        }
        for (int i = 0; i < targets.length; i++) {
            if (counts[i] <= 0) {
                continue;
            }
            Map<Integer, Integer> modCounts = AntModService.rollProfileCounts(colony, targets[i], counts[i]);
            summary.addAntsWithModCounts(targets[i], counts[i], 0, modCounts);
        }
    }

    public void runAging(Colony colony){
        if (colony == null) {
            return;
        }
        ColonyPopulationSummary summary = colony.getPopulationSummary();
        if (summary != null) {
            int agedDeaths = 0;
            boolean queenDied = false;
            boolean princessDied = false;
            for (int i = 0; i < 9; i++) {
                AntClass antClass = ColonyPopulationSummary.classAt(i);
                if (summary.getCount(antClass) <= 0) {
                    continue;
                }
                boolean isAdult = GameConstants.isAdultClass(antClass);
                boolean isQueen = antClass == GameConstants.CLASS_QUEEN;
                int lifespan = isAdult ? colony.getStatsService().getAntLifespan(colony, antClass) : Integer.MAX_VALUE;
                int died = summary.ageAndCullClass(antClass, isAdult, isQueen, lifespan);
                if (died > 0) {
                    agedDeaths += died;
                    if (isQueen) {
                        queenDied = true;
                    } else if (antClass == GameConstants.CLASS_PRINCESS) {
                        princessDied = true;
                    }
                }
            }
            if (agedDeaths > 0) {
                colony.recordSummarizedDeaths(agedDeaths, DeathCause.OLD_AGE, queenDied, princessDied, true);
                if (colony.isPlayerLoggingTarget()) {
                    String msg = ColonyLogPrefixes.DEATH + " "
                            + LanguageStrings.format(LanguageStrings.LOG_DEATH_OLD_AGE_FMT, agedDeaths);
                    if (agedDeaths >= 50) {
                        colony.logEvent(msg);
                    } else {
                        colony.logHistoryOnly(msg);
                    }
                }
            }
            return;
        }
        if (colony.getAntGroups() == null) {
            return;
        }
        List<Ant> antsToKill = new ArrayList<>();

        for (Map.Entry<AntClass, List<Ant>> entry : colony.getAntGroups().entrySet()) {
            AntClass antClass = entry.getKey();
            List<Ant> antList = entry.getValue();
            if (antList == null || antList.isEmpty()) {
                continue;
            }
            boolean isAdult = GameConstants.isAdultClass(antClass);
            boolean isQueen = antClass == GameConstants.CLASS_QUEEN;
            int lifespan = isAdult ? colony.getStatsService().getAntLifespan(colony, antClass) : Integer.MAX_VALUE;
            for (Ant ant : antList) {
                int age = ant.getAge() + 1;
                ant.setAge(age);
                if (!isAdult || !GameNumbers.shouldCheckOldAgeDeath(age, lifespan, isQueen)) {
                    continue;
                }
                int deathChance = GameNumbers.oldAgeDeathChancePercent(age, lifespan);
                if (deathChance >= GameNumbers.OLD_AGE_MAX_CHANCE_PERCENT
                        || (deathChance > 0 && GameRandom.nextDouble() * GameNumbers.OLD_AGE_MAX_CHANCE_PERCENT < deathChance)) {
                    antsToKill.add(ant);
                }
            }
        }
        
        int agedDeaths = applyBatchDeaths(colony, antsToKill, DeathCause.OLD_AGE);
        
        if (agedDeaths > 0 && colony.isPlayerLoggingTarget()) {
            String msg = ColonyLogPrefixes.DEATH + " "
                    + LanguageStrings.format(LanguageStrings.LOG_DEATH_OLD_AGE_FMT, agedDeaths);
            if (agedDeaths >= 50) {
                colony.logEvent(msg);
            } else {
                colony.logHistoryOnly(msg);
            }
        }
    }
    
    public void runEating(Colony colony, Temperature currentTemp) {
        if (shouldUseAggregateEating(colony)) {
            runEatingAggregate(colony, currentTemp);
            return;
        }
        runEatingDetailed(colony, currentTemp);
    }

    static boolean shouldUseAggregateEating(Colony colony) {
        return colony != null && colony.getAntTotal() > GameNumbers.EATING_AGGREGATE_ANT_THRESHOLD;
    }

    static double consumeAntBread(Colony colony, ColonyResourceService resources, double foodDeficit) {
        if (foodDeficit <= 0 || colony == null || resources == null || !colony.hasUpgrade(GameUnlocks.ASSIMILATED_GRANARY)) {
            return foodDeficit;
        }
        double eff = GameNumbers.ASSIMILATED_GRANARY_ANT_BREAD_EFFICIENCY;
        double plantsNeeded = Math.ceil(foodDeficit / eff);
        double consumedPlants = resources.consumeResource(colony, GameConstants.RESOURCE_PLANT, plantsNeeded);
        return Math.max(0.0, foodDeficit - (consumedPlants * eff));
    }

    private void runEatingAggregate(Colony colony, Temperature currentTemp) {
        ColonyStatsService stats = colony.getStatsService();
        ColonyResourceService resources = colony.getResourceService();
        boolean cryobiosis = ColonyStatsService.isInCryobiosis(colony, currentTemp);

        int adultCount = countAdultAnts(colony);
        int resistanceChance = stats.getThirstResistance(colony, currentTemp);
        int waterNeeded = probabilisticRound(adultCount * (100.0 - resistanceChance) / 100.0);
        if (cryobiosis) {
            waterNeeded = (int) Math.floor(waterNeeded * GameNumbers.ASSIMILATED_COLDRESIST_CRYOBIOSIS_CONSUMPTION_MULT);
        }

        double consumedWater = resources.consumeResource(colony, GameConstants.RESOURCE_WATER, waterNeeded);
        double waterDeficit = waterNeeded - consumedWater;

        if (waterDeficit > 0 && (colony.hasUpgrade(GameUnlocks.ROLE_RANCHER) || colony.canEatMeat())) {
            double syrupConsumed = resources.consumeResource(colony, GameConstants.RESOURCE_SYRUP, waterDeficit);
            waterDeficit -= syrupConsumed;
        }

        int foodNeeded = colony.getTotalConsumption();
        int parasiteCount = colony.getParasiteAnts();
        if (parasiteCount > 0) {
            foodNeeded += parasiteCount;
        }
        if (cryobiosis) {
            foodNeeded = (int) Math.floor(foodNeeded * GameNumbers.ASSIMILATED_COLDRESIST_CRYOBIOSIS_CONSUMPTION_MULT);
        }

        double foodDeficit = foodNeeded;
        if (colony.canEatFungi()) {
            double consumedFood = resources.consumeResource(colony, GameConstants.RESOURCE_FUNGI, foodDeficit);
            foodDeficit -= consumedFood;
        }
        if (foodDeficit > 0 && colony.canEatMeat()) {
            float meatEff = Math.max(1f, stats.getMeatEatingEfficiency(colony));
            double meatNeeded = Math.ceil(foodDeficit / meatEff);
            double consumedMeat = resources.consumeResource(colony, GameConstants.RESOURCE_MEAT, meatNeeded);
            foodDeficit = Math.max(0.0, foodDeficit - (consumedMeat * meatEff));
        }
        foodDeficit = consumeAntBread(colony, resources, foodDeficit);

        if (foodDeficit > 0 && (colony.hasUpgrade(GameUnlocks.ROLE_RANCHER) || colony.canEatMeat())) {
            double syrupConsumed = resources.consumeResource(colony, GameConstants.RESOURCE_SYRUP, foodDeficit);
            foodDeficit -= syrupConsumed;
        }

        List<Ant> doomedThirsty = List.of();
        if (waterDeficit > 0 && !cryobiosis) {
            doomedThirsty = ColonyResourceDeathSelection.selectVictims(
                    buildAdultCandidates(colony),
                    (int) waterDeficit,
                    null);
        }

        List<Ant> doomedHungry = List.of();
        if (foodDeficit > 0 && !cryobiosis) {
            int approxAntsToKill = (int) (foodDeficit / Math.max(1, stats.getBaseConsumption(colony)));
            doomedHungry = ColonyResourceDeathSelection.selectVictims(
                    buildEaterCandidates(colony),
                    approxAntsToKill,
                    new HashSet<>(doomedThirsty));
        }

        processDeaths(colony, doomedThirsty, DeathCause.DEHYDRATION);
        processDeaths(colony, doomedHungry, DeathCause.STARVATION);
    }

    private void runEatingDetailed(Colony colony, Temperature currentTemp) {
        ColonyStatsService stats = colony.getStatsService();
        ColonyResourceService resources = colony.getResourceService();
        boolean cryobiosis = ColonyStatsService.isInCryobiosis(colony, currentTemp);
        
        List<AntClass> adultDrinkOrder = Arrays.asList(
            GameConstants.CLASS_DRONE, GameConstants.CLASS_PRINCESS, GameConstants.CLASS_MAJOR,
            GameConstants.CLASS_SOLDIER, GameConstants.CLASS_WORKER, GameConstants.CLASS_QUEEN
        );
        
        int resistanceChance = stats.getThirstResistance(colony, currentTemp);
        List<Ant> thirstyCandidates = new ArrayList<>();
        
        for (AntClass type : adultDrinkOrder) {
            List<Ant> list = colony.getAntsByClass(type);
            for (Ant ant : list) {
                if (GameRandom.nextInt(100) >= resistanceChance) {
                    thirstyCandidates.add(ant);
                }
            }
        }
        
        int waterNeeded = thirstyCandidates.size();
        if (cryobiosis) {
            waterNeeded = (int) Math.floor(waterNeeded * GameNumbers.ASSIMILATED_COLDRESIST_CRYOBIOSIS_CONSUMPTION_MULT);
        }
        double consumedWater = resources.consumeResource(colony, GameConstants.RESOURCE_WATER, waterNeeded);
        double waterDeficit = waterNeeded - consumedWater;
        
        if (waterDeficit > 0 && (colony.hasUpgrade(GameUnlocks.ROLE_RANCHER) || colony.canEatMeat())) {
            double syrupConsumed = resources.consumeResource(colony, GameConstants.RESOURCE_SYRUP, waterDeficit);
            waterDeficit -= syrupConsumed;
        }

        List<Ant> doomedThirsty = (waterDeficit > 0 && !cryobiosis)
                ? ColonyResourceDeathSelection.selectVictims(thirstyCandidates, (int) waterDeficit, null)
                : List.of();

        List<AntClass> eatTypes = Arrays.asList(
            GameConstants.CLASS_DRONE, GameConstants.CLASS_PRINCESS, GameConstants.CLASS_MAJOR,
            GameConstants.CLASS_SOLDIER, GameConstants.CLASS_LARVA, GameConstants.CLASS_WORKER, GameConstants.CLASS_QUEEN
        );
        
        List<Ant> hungryCandidates = new ArrayList<>();
        int foodNeeded = 0;

        for (AntClass type : eatTypes) {
            if (type == GameConstants.CLASS_EGG || type == GameConstants.CLASS_PUPA) {
                continue;
            }
            List<Ant> list = colony.getAntsByClass(type);
            for (Ant ant : list) {
                int consumptionPerAnt = Math.max(1, (int) Math.ceil(ant.getConsumption()));
                foodNeeded += consumptionPerAnt;
                hungryCandidates.add(ant);
            }
        }

        int parasiteCount = colony.getParasiteAnts();
        if (parasiteCount > 0) {
            foodNeeded += parasiteCount; 
        }
        if (cryobiosis) {
            foodNeeded = (int) Math.floor(foodNeeded * GameNumbers.ASSIMILATED_COLDRESIST_CRYOBIOSIS_CONSUMPTION_MULT);
        }

        double foodDeficit = foodNeeded;
        if (colony.canEatFungi()) {
            double consumedFood = resources.consumeResource(colony, GameConstants.RESOURCE_FUNGI, foodDeficit);
            foodDeficit -= consumedFood;
        }
        if (foodDeficit > 0 && colony.canEatMeat()) {
            float meatEff = Math.max(1f, stats.getMeatEatingEfficiency(colony));
            double meatNeeded = Math.ceil(foodDeficit / meatEff);
            double consumedMeat = resources.consumeResource(colony, GameConstants.RESOURCE_MEAT, meatNeeded);
            foodDeficit = Math.max(0.0, foodDeficit - (consumedMeat * meatEff));
        }
        foodDeficit = consumeAntBread(colony, resources, foodDeficit);

        if (foodDeficit > 0 && (colony.hasUpgrade(GameUnlocks.ROLE_RANCHER) || colony.canEatMeat())) {
            double syrupConsumed = resources.consumeResource(colony, GameConstants.RESOURCE_SYRUP, foodDeficit);
            foodDeficit -= syrupConsumed;
        }

        int approxAntsToKill = (int) (foodDeficit / Math.max(1, stats.getBaseConsumption(colony)));
        List<Ant> doomedHungry = (foodDeficit > 0 && !cryobiosis)
                ? ColonyResourceDeathSelection.selectVictims(hungryCandidates, approxAntsToKill, new HashSet<>(doomedThirsty))
                : List.of();

        processDeaths(colony, doomedThirsty, DeathCause.DEHYDRATION);
        processDeaths(colony, doomedHungry, DeathCause.STARVATION);
    }

    private static int countAdultAnts(Colony colony) {
        return listSize(colony.getWorkers())
                + listSize(colony.getSoldiers())
                + listSize(colony.getMajors())
                + listSize(colony.getDrones())
                + listSize(colony.getPrincesses())
                + listSize(colony.getQueens());
    }

    private static List<Ant> buildAdultCandidates(Colony colony) {
        List<Ant> candidates = new ArrayList<>();
        appendLivingAnts(candidates, colony.getWorkers());
        appendLivingAnts(candidates, colony.getSoldiers());
        appendLivingAnts(candidates, colony.getMajors());
        appendLivingAnts(candidates, colony.getDrones());
        appendLivingAnts(candidates, colony.getPrincesses());
        appendLivingAnts(candidates, colony.getQueens());
        return candidates;
    }

    private static List<Ant> buildEaterCandidates(Colony colony) {
        List<Ant> candidates = new ArrayList<>();
        appendLivingAnts(candidates, colony.getWorkers());
        appendLivingAnts(candidates, colony.getSoldiers());
        appendLivingAnts(candidates, colony.getMajors());
        appendLivingAnts(candidates, colony.getDrones());
        appendLivingAnts(candidates, colony.getPrincesses());
        appendLivingAnts(candidates, colony.getQueens());
        appendLivingAnts(candidates, colony.getLarvae());
        return candidates;
    }

    private static void appendLivingAnts(List<Ant> candidates, List<Ant> ants) {
        if (ants == null || ants.isEmpty()) {
            return;
        }
        for (Ant ant : ants) {
            if (ant != null && ant.isAlive()) {
                candidates.add(ant);
            }
        }
    }

    private static int listSize(List<Ant> ants) {
        return ants != null ? ants.size() : 0;
    }

    private static int probabilisticRound(double value) {
        int floor = (int) value;
        return GameRandom.nextDouble() < (value - floor) ? floor + 1 : floor;
    }

    private void processDeaths(Colony colony, List<Ant> ants, String cause) {
        int count = applyBatchDeaths(colony, ants, cause);
        if (count > 0 && colony.isPlayerLoggingTarget()) {
            colony.logEvent(ColonyLogPrefixes.DEATH + " "
                + LanguageStrings.format(LanguageStrings.LOG_DEATH_COUNT_CAUSE_FMT,
                    count, ColonyLogTexts.localizedDeathCause(cause)));
        }
    }

    private static int applyBatchDeaths(Colony colony, List<Ant> ants, String cause) {
        if (colony == null || ants == null || ants.isEmpty()) {
            return 0;
        }
        List<Ant> killed = new ArrayList<>(ants.size());
        Map<AntClass, Set<Ant>> killedByClass = new HashMap<>();
        for (Ant ant : ants) {
            if (ant != null && ant.isAlive()) {
                AntClass originalType = ant.getAntClass();
                AntRole formerRole = ant.getRole();
                boolean wasOnTrade = ant.isOnTrade();
                ant.goDie(colony, cause);
                killed.add(ant);
                killedByClass
                        .computeIfAbsent(originalType, ignored -> Collections.newSetFromMap(new IdentityHashMap<>()))
                        .add(ant);
                colony.handleAntCasualtyAftermath(ant, originalType, formerRole, wasOnTrade);
            }
        }
        if (killed.isEmpty()) {
            return 0;
        }
        for (Map.Entry<AntClass, Set<Ant>> entry : killedByClass.entrySet()) {
            List<Ant> antList = colony.getAntsByClass(entry.getKey());
            if (antList != null) {
                antList.removeIf(entry.getValue()::contains);
            }
        }
        colony.recordAntDeathsBatch(killed, cause);
        return killed.size();
    }
    
    public void runContamination(Colony colony) { 
        int deadBodyCount = colony.getDeadAntCount();
        int baseDeaths = 0;
        String contaminationLevel = "";

        if (deadBodyCount >= 5000) {
            baseDeaths = 100;
            contaminationLevel = "Massive";
        } else if (deadBodyCount >= 1500) {
            baseDeaths = 25;
            contaminationLevel = "Medium";
        } else if (deadBodyCount >= 500) {
            baseDeaths = 5;
            contaminationLevel = "Small";
        } else {
            colony.setLastLoggedContaminationLevel(null);
            return;
        }

        float mitigation = colony.getStatsService().getContaminationMitigation(colony);
        int finalDeaths = (int) (baseDeaths * mitigation);
        
        if (finalDeaths <= 0) {
            colony.setLastLoggedContaminationLevel(null);
            return;
        }

        ColonyPopulationSummary summary = colony.getPopulationSummary();
        if (summary != null) {
            List<AntClass> killableTypes = Arrays.asList(
                    GameConstants.CLASS_WORKER, GameConstants.CLASS_SOLDIER, GameConstants.CLASS_MAJOR);
            int remaining = finalDeaths;
            int killedTotal = 0;
            for (AntClass type : killableTypes) {
                if (remaining <= 0) {
                    break;
                }
                int available = summary.getCount(type);
                if (available <= 0) {
                    continue;
                }
                int toKill;
                if (available >= remaining * 12) {
                    toKill = remaining;
                } else {
                    toKill = 0;
                    for (int i = 0; i < available && toKill < remaining; i++) {
                        if (GameRandom.nextFloat() < 0.1f) {
                            toKill++;
                        }
                    }
                }
                if (toKill > 0) {
                    int actuallyKilled = summary.removeFromClass(type, toKill);
                    killedTotal += actuallyKilled;
                    remaining -= actuallyKilled;
                }
            }
            if (killedTotal > 0) {
                colony.recordSummarizedDeaths(killedTotal, DeathCause.CONTAMINATION, false, false, true);
                if (colony.isPlayerLoggingTarget()
                        && !contaminationLevel.equals(colony.getLastLoggedContaminationLevel())) {
                    colony.setLastLoggedContaminationLevel(contaminationLevel);
                    String levelLabel = switch (contaminationLevel) {
                        case "Small" -> LanguageStrings.get(LanguageStrings.LOG_CONTAM_LEVEL_SMALL);
                        case "Medium" -> LanguageStrings.get(LanguageStrings.LOG_CONTAM_LEVEL_MEDIUM);
                        case "Massive" -> LanguageStrings.get(LanguageStrings.LOG_CONTAM_LEVEL_MASSIVE);
                        default -> contaminationLevel;
                    };
                    colony.logEvent(ColonyLogPrefixes.INFO + " "
                        + LanguageStrings.format(LanguageStrings.LOG_CONTAMINATION_LEVEL_FMT, levelLabel));
                }
            }
            return;
        }

        List<Ant> victims = new ArrayList<>();
        List<AntClass> killableTypes = Arrays.asList(GameConstants.CLASS_WORKER, GameConstants.CLASS_SOLDIER, GameConstants.CLASS_MAJOR);
        
        int killed = 0;
        for (AntClass type : killableTypes) {
            if (killed >= finalDeaths) break;
            List<Ant> population = colony.getAntsByClass(type);
            
            for (Ant ant : population) {
                if (killed >= finalDeaths) break;
                if (GameRandom.nextFloat() < 0.1) {
                    victims.add(ant);
                    killed++;
                }
            }
        }

        processDeaths(colony, victims, DeathCause.CONTAMINATION);
        if (killed > 0 && colony.isPlayerLoggingTarget()
                && !contaminationLevel.equals(colony.getLastLoggedContaminationLevel())) {
            colony.setLastLoggedContaminationLevel(contaminationLevel);
            String levelLabel = switch (contaminationLevel) {
                case "Small" -> LanguageStrings.get(LanguageStrings.LOG_CONTAM_LEVEL_SMALL);
                case "Medium" -> LanguageStrings.get(LanguageStrings.LOG_CONTAM_LEVEL_MEDIUM);
                case "Massive" -> LanguageStrings.get(LanguageStrings.LOG_CONTAM_LEVEL_MASSIVE);
                default -> contaminationLevel;
            };
            colony.logEvent(ColonyLogPrefixes.INFO + " "
                + LanguageStrings.format(LanguageStrings.LOG_CONTAMINATION_LEVEL_FMT, levelLabel));
        }
    }

    public boolean isParasiteAntOutbreakEligible(Colony colony, Biome biome, Season season) {
        if (colony == null || biome == null || season == null) {
            return false;
        }
        if (!GameConstants.isParasiticAntSeason(season)) {
            return false;
        }
        if (!biome.hasNativeParasite(GameConstants.TYPE_PARASITE_ANT)) {
            return false;
        }
        return colony.getAntTotal() >= GameNumbers.PARASITE_ANT_OUTBREAK_MIN_POPULATION;
    }

    public int calculateParasiteAntSpawnAmount(Colony colony) {
        if (colony == null) {
            return 0;
        }
        int spawnAmount = Math.max(10, (int) (colony.getAntTotal() * 0.01));
        int existingParasiteAnts = colony.getParasiteAnts();
        if (existingParasiteAnts > 0) {
            spawnAmount += (int) (existingParasiteAnts * 0.50);
        }
        return Math.max(0, spawnAmount);
    }

    public int projectParasiteAntMonthlySpawn(Colony colony, Biome biome, Season season) {
        if (!isParasiteAntOutbreakEligible(colony, biome, season)) {
            return 0;
        }
        return calculateParasiteAntSpawnAmount(colony);
    }

    public int requiredPoliceToPreventParasiteAntOutbreak(Colony colony, Biome biome, Season season) {
        int spawn = projectParasiteAntMonthlySpawn(colony, biome, season);
        if (spawn <= 0) {
            return 0;
        }
        return spawn * GameNumbers.PARASITE_OUTBREAK_PREVENTION_MULTIPLIER;
    }

    public boolean isParasiteAntOutbreakPrevented(Colony colony, Biome biome, Season season) {
        int required = requiredPoliceToPreventParasiteAntOutbreak(colony, biome, season);
        if (required <= 0) {
            return false;
        }
        return colony.getAssignedRoleCount(GameConstants.ROLE_POLICE) >= required;
    }

    public void runParasitation(Colony colony, Biome biome, Season season) {
        if (!isParasiteAntOutbreakEligible(colony, biome, season)) {
            return;
        }

        int spawnAmount = calculateParasiteAntSpawnAmount(colony);
        if (spawnAmount <= 0) {
            return;
        }
        if (isParasiteAntOutbreakPrevented(colony, biome, season)) {
            return;
        }
        if (GameRandom.nextFloat() > GameNumbers.PARASITE_OUTBREAK_CHANCE) {
            return;
        }

        colony.setParasiteAnts(colony.getParasiteAnts() + spawnAmount);
        if (colony.isPlayerLoggingTarget()) {
            colony.logEvent(ColonyLogPrefixes.INFO + " "
                + LanguageStrings.format(LanguageStrings.LOG_PARASITE_ANT_SPREAD_FMT, spawnAmount));
        }
    }

    public void rankUp(Colony colony) {
        int total = colony.getAntTotal();
        if (total >= GameConstants.RANK_GIGA.getPopulation()) colony.setRank(GameConstants.RANK_GIGA);
        else if (total >= GameConstants.RANK_SUPREME.getPopulation()) colony.setRank(GameConstants.RANK_SUPREME);
        else if (total >= GameConstants.RANK_ULTIMATE.getPopulation()) colony.setRank(GameConstants.RANK_ULTIMATE);
        else if (total >= GameConstants.RANK_MEGA.getPopulation()) colony.setRank(GameConstants.RANK_MEGA);
        else if (total >= GameConstants.RANK_HYPER.getPopulation()) colony.setRank(GameConstants.RANK_HYPER);
        else if (total >= GameConstants.RANK_ULTRA.getPopulation()) colony.setRank(GameConstants.RANK_ULTRA);
        else if (total >= GameConstants.RANK_SUPER.getPopulation()) colony.setRank(GameConstants.RANK_SUPER);
        else if (total >= GameConstants.RANK_EMPIRE.getPopulation()) colony.setRank(GameConstants.RANK_EMPIRE);
        else if (total >= GameConstants.RANK_KINGDOM.getPopulation()) colony.setRank(GameConstants.RANK_KINGDOM);
        else if (total >= GameConstants.RANK_DUCHY.getPopulation()) colony.setRank(GameConstants.RANK_DUCHY);
        else if (total >= GameConstants.RANK_COUNTY.getPopulation()) colony.setRank(GameConstants.RANK_COUNTY);
        else if (total >= GameConstants.RANK_COLONY.getPopulation()) colony.setRank(GameConstants.RANK_COLONY);
        else colony.setRank(GameConstants.RANK_ANT);
    }

    public static Map<String, Integer> aggregateAgeCounts(List<Ant> ants) {
        Map<String, Integer> counts = new HashMap<>();
        if (ants == null) {
            return counts;
        }
        for (Ant ant : ants) {
            if (ant == null || !ant.isAlive()) {
                continue;
            }
            int age = ant.getAge();
            String key = String.valueOf(age);
            counts.merge(key, 1, Integer::sum);
        }
        return counts;
    }

    public static void applyAgesFromCounts(List<Ant> ants, Map<String, Integer> ageCounts) {
        if (ants == null || ants.isEmpty() || ageCounts == null || ageCounts.isEmpty()) {
            return;
        }
        int antIndex = 0;
        for (Map.Entry<String, Integer> entry : ageCounts.entrySet()) {
            int age;
            try {
                age = Integer.parseInt(entry.getKey());
            } catch (NumberFormatException e) {
                continue;
            }
            int count = entry.getValue() != null ? entry.getValue() : 0;
            for (int i = 0; i < count && antIndex < ants.size(); i++) {
                ants.get(antIndex++).setAge(age);
            }
        }
    }
}