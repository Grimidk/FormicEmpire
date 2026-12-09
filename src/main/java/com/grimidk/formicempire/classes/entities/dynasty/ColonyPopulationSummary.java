package com.grimidk.formicempire.classes.entities.dynasty;

import com.grimidk.formicempire.classes.constants.critter.ant.AntClass;
import com.grimidk.formicempire.classes.constants.critter.ant.AntModProfile;
import com.grimidk.formicempire.classes.entities.critter.Ant;
import com.grimidk.formicempire.classes.entities.services.colony.AntModService;
import com.grimidk.formicempire.classes.infrasctructure.Savefile;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameNumbers;
import com.grimidk.formicempire.classes.infrasctructure.registries.WorldSpaces;
import com.grimidk.formicempire.classes.infrasctructure.util.GameRandom;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ColonyPopulationSummary {

    private static final int CLASS_COUNT = 9;
    private static final AntClass[] CLASSES = {
        GameConstants.CLASS_EGG,
        GameConstants.CLASS_LARVA,
        GameConstants.CLASS_PUPA,
        GameConstants.CLASS_WORKER,
        GameConstants.CLASS_SOLDIER,
        GameConstants.CLASS_MAJOR,
        GameConstants.CLASS_DRONE,
        GameConstants.CLASS_PRINCESS,
        GameConstants.CLASS_QUEEN
    };

    private static final int DIRECT_ROLL_THRESHOLD = 16;

    private static final class CasteCohort {
        private int[] ageCounts = new int[16];
        private int maxAge = -1;
        private int totalCount = 0;
        private Map<Integer, Integer> modCounts;
        private int onTradeCount = 0;

        private void ensureAgeCapacity(int age) {
            if (age >= ageCounts.length) {
                int newLen = Math.max(ageCounts.length * 2, age + 8);
                ageCounts = Arrays.copyOf(ageCounts, newLen);
            }
        }

        private void recomputeMaxAge(int upperBound) {
            int limit = Math.min(upperBound, ageCounts.length - 1);
            for (int a = limit; a >= 0; a--) {
                if (ageCounts[a] > 0) {
                    maxAge = a;
                    return;
                }
            }
            maxAge = -1;
        }

        private void clampTrade() {
            if (onTradeCount > totalCount) {
                onTradeCount = totalCount;
            }
            if (onTradeCount < 0) {
                onTradeCount = 0;
            }
        }

        private void addToAgeBucket(int age, int count) {
            if (count <= 0) {
                return;
            }
            int safeAge = Math.max(0, age);
            ensureAgeCapacity(safeAge);
            ageCounts[safeAge] += count;
            if (safeAge > maxAge) {
                maxAge = safeAge;
            }
        }

        private void addMod(int modCode, int count) {
            if (count <= 0) {
                return;
            }
            if (modCounts != null) {
                modCounts.merge(modCode, count, Integer::sum);
                collapseIfStandardOnly();
            } else if (modCode != AntModProfile.STANDARD_CODE) {
                modCounts = new HashMap<>(4);
                if (totalCount > 0) {
                    modCounts.put(AntModProfile.STANDARD_CODE, totalCount);
                }
                modCounts.merge(modCode, count, Integer::sum);
            }
        }

        private void collapseIfStandardOnly() {
            if (modCounts == null) {
                return;
            }
            if (modCounts.isEmpty()) {
                modCounts = null;
                return;
            }
            if (modCounts.size() == 1 && modCounts.containsKey(AntModProfile.STANDARD_CODE)) {
                modCounts = null;
            }
        }

        private void removeModsProportionally(int removeCount, Map<Integer, Integer> outRemovedMods) {
            if (removeCount <= 0) {
                return;
            }
            if (modCounts == null) {
                if (outRemovedMods != null) {
                    outRemovedMods.merge(AntModProfile.STANDARD_CODE, removeCount, Integer::sum);
                }
                return;
            }
            int sum = 0;
            for (int c : modCounts.values()) {
                sum += c;
            }
            if (sum <= 0) {
                modCounts = null;
                if (outRemovedMods != null) {
                    outRemovedMods.merge(AntModProfile.STANDARD_CODE, removeCount, Integer::sum);
                }
                return;
            }
            int toRemove = Math.min(removeCount, sum);
            if (toRemove == sum) {
                if (outRemovedMods != null) {
                    for (Map.Entry<Integer, Integer> e : modCounts.entrySet()) {
                        if (e.getValue() > 0) {
                            outRemovedMods.merge(e.getKey(), e.getValue(), Integer::sum);
                        }
                    }
                }
                modCounts = null;
                return;
            }
            int[] codes = new int[modCounts.size()];
            int[] counts = new int[modCounts.size()];
            double[] frac = new double[modCounts.size()];
            int[] taken = new int[modCounts.size()];
            int idx = 0;
            int assigned = 0;
            for (Map.Entry<Integer, Integer> e : modCounts.entrySet()) {
                codes[idx] = e.getKey();
                counts[idx] = e.getValue();
                double exact = toRemove * (double) counts[idx] / sum;
                int floor = Math.min(counts[idx], (int) exact);
                taken[idx] = floor;
                frac[idx] = exact - floor;
                assigned += floor;
                idx++;
            }
            int remaining = toRemove - assigned;
            while (remaining > 0) {
                int best = -1;
                double bestFrac = -1.0;
                for (int i = 0; i < codes.length; i++) {
                    if (taken[i] < counts[i] && frac[i] > bestFrac) {
                        bestFrac = frac[i];
                        best = i;
                    }
                }
                if (best < 0) {
                    for (int i = 0; i < codes.length; i++) {
                        if (taken[i] < counts[i]) {
                            best = i;
                            break;
                        }
                    }
                }
                if (best < 0) {
                    break;
                }
                taken[best]++;
                frac[best] = -1.0;
                remaining--;
            }
            Map<Integer, Integer> nextMods = new HashMap<>(codes.length * 2);
            for (int i = 0; i < codes.length; i++) {
                int left = counts[i] - taken[i];
                if (left > 0) {
                    nextMods.put(codes[i], left);
                }
                if (outRemovedMods != null && taken[i] > 0) {
                    outRemovedMods.merge(codes[i], taken[i], Integer::sum);
                }
            }
            modCounts = nextMods;
            collapseIfStandardOnly();
        }
    }

    private final CasteCohort[] cohorts = new CasteCohort[CLASS_COUNT];
    private int totalLiving = 0;
    private int deadCount = 0;

    public ColonyPopulationSummary() {
        for (int i = 0; i < CLASS_COUNT; i++) {
            cohorts[i] = new CasteCohort();
        }
    }

    public static int indexOf(AntClass type) {
        if (type == GameConstants.CLASS_EGG) return 0;
        if (type == GameConstants.CLASS_LARVA) return 1;
        if (type == GameConstants.CLASS_PUPA) return 2;
        if (type == GameConstants.CLASS_WORKER) return 3;
        if (type == GameConstants.CLASS_SOLDIER) return 4;
        if (type == GameConstants.CLASS_MAJOR) return 5;
        if (type == GameConstants.CLASS_DRONE) return 6;
        if (type == GameConstants.CLASS_PRINCESS) return 7;
        if (type == GameConstants.CLASS_QUEEN) return 8;
        return -1;
    }

    public static AntClass classAt(int index) {
        return CLASSES[index];
    }

    public static ColonyPopulationSummary fromMaterialized(
            Map<AntClass, List<Ant>> antGroups, List<Ant> deadAnts) {
        ColonyPopulationSummary summary = new ColonyPopulationSummary();
        if (antGroups != null) {
            for (int i = 0; i < CLASS_COUNT; i++) {
                AntClass type = CLASSES[i];
                List<Ant> list = antGroups.get(type);
                if (list == null || list.isEmpty()) {
                    continue;
                }
                CasteCohort cohort = summary.cohorts[i];
                for (Ant ant : list) {
                    if (ant == null || !ant.isAlive()) {
                        continue;
                    }
                    int age = Math.max(0, ant.getAge());
                    AntModProfile profile = ant.getModProfile();
                    int code = profile != null ? profile.getCode() : AntModProfile.STANDARD_CODE;
                    cohort.addToAgeBucket(age, 1);
                    cohort.addMod(code, 1);
                    cohort.totalCount++;
                    summary.totalLiving++;
                    if (ant.isOnTrade()) {
                        cohort.onTradeCount++;
                    }
                }
            }
        }
        if (deadAnts != null) {
            summary.deadCount = deadAnts.size();
        }
        return summary;
    }

    public static ColonyPopulationSummary fromSavedColony(Savefile.SavedColony sc) {
        ColonyPopulationSummary summary = new ColonyPopulationSummary();
        if (sc == null) {
            return summary;
        }
        loadCohortFromSave(summary, GameConstants.CLASS_EGG, sc.eggs, sc.eggAges, null);
        loadCohortFromSave(summary, GameConstants.CLASS_LARVA, sc.larvae, sc.larvaAges, null);
        loadCohortFromSave(summary, GameConstants.CLASS_PUPA, sc.pupae, sc.pupaAges, null);
        loadCohortFromSave(summary, GameConstants.CLASS_WORKER, sc.workers, sc.workerAges, sc.workerMods);
        loadCohortFromSave(summary, GameConstants.CLASS_SOLDIER, sc.soldiers, sc.soldierAges, sc.soldierMods);
        loadCohortFromSave(summary, GameConstants.CLASS_MAJOR, sc.majors, sc.majorAges, sc.majorMods);
        loadCohortFromSave(summary, GameConstants.CLASS_DRONE, sc.drones, sc.droneAges, null);
        loadCohortFromSave(summary, GameConstants.CLASS_PRINCESS, sc.princesses, sc.princessAges, sc.princessMods);
        loadCohortFromSave(summary, GameConstants.CLASS_QUEEN, sc.queens, sc.queenAges, sc.queenMods);
        if (summary.getCount(GameConstants.CLASS_QUEEN) <= 0) {
            summary.addAnts(GameConstants.CLASS_QUEEN, 1, 0, AntModProfile.STANDARD_CODE);
        }
        summary.deadCount = Math.max(0, sc.deadAnts);
        return summary;
    }

    private static void loadCohortFromSave(
            ColonyPopulationSummary summary,
            AntClass type,
            int savedCount,
            Map<String, Integer> ageCounts,
            Map<String, Integer> modCounts) {
        int idx = indexOf(type);
        if (idx < 0) {
            return;
        }
        CasteCohort cohort = summary.cohorts[idx];
        int modTotal = 0;
        if (modCounts != null && !modCounts.isEmpty()) {
            for (Map.Entry<String, Integer> entry : modCounts.entrySet()) {
                if (entry.getKey() == null || entry.getValue() == null || entry.getValue() <= 0) {
                    continue;
                }
                int count = entry.getValue();
                int code;
                try {
                    code = Integer.parseInt(entry.getKey());
                } catch (NumberFormatException ignored) {
                    code = AntModProfile.STANDARD_CODE;
                }
                cohort.addMod(code, count);
                cohort.totalCount += count;
                modTotal += count;
            }
        }
        int targetCount = modTotal > 0 ? modTotal : Math.max(0, savedCount);
        if (targetCount <= 0) {
            cohort.totalCount = 0;
            cohort.modCounts = null;
            return;
        }
        cohort.totalCount = targetCount;
        summary.totalLiving += targetCount;

        int agedSum = 0;
        if (ageCounts != null && !ageCounts.isEmpty()) {
            for (Map.Entry<String, Integer> entry : ageCounts.entrySet()) {
                if (entry.getKey() == null || entry.getValue() == null || entry.getValue() <= 0) {
                    continue;
                }
                int age;
                try {
                    age = Integer.parseInt(entry.getKey());
                } catch (NumberFormatException ignored) {
                    continue;
                }
                int count = Math.min(entry.getValue(), targetCount - agedSum);
                if (count <= 0) {
                    continue;
                }
                cohort.addToAgeBucket(age, count);
                agedSum += count;
                if (agedSum >= targetCount) {
                    break;
                }
            }
        }
        if (agedSum < targetCount) {
            cohort.addToAgeBucket(0, targetCount - agedSum);
        }
    }

    public void materializeInto(
            Colony colony,
            Map<AntClass, List<Ant>> targetGroups,
            List<Ant> targetDeadAnts) {
        for (int i = 0; i < CLASS_COUNT; i++) {
            AntClass type = CLASSES[i];
            CasteCohort cohort = cohorts[i];
            List<Ant> dest = targetGroups.get(type);
            if (dest == null || cohort.totalCount <= 0) {
                continue;
            }
            if (cohort.modCounts == null || cohort.modCounts.isEmpty()) {
                for (int k = 0; k < cohort.totalCount; k++) {
                    Ant ant = createMaterializedAnt(colony, type, AntModProfile.standard());
                    dest.add(ant);
                }
            } else {
                for (Map.Entry<Integer, Integer> entry : cohort.modCounts.entrySet()) {
                    int count = entry.getValue() != null ? entry.getValue() : 0;
                    if (count <= 0) {
                        continue;
                    }
                    AntModProfile profile = AntModProfile.fromCode(entry.getKey());
                    for (int k = 0; k < count; k++) {
                        Ant ant = createMaterializedAnt(colony, type, profile);
                        dest.add(ant);
                    }
                }
            }
            int antIndex = 0;
            for (int age = 0; age <= cohort.maxAge && antIndex < dest.size(); age++) {
                int c = cohort.ageCounts[age];
                for (int k = 0; k < c && antIndex < dest.size(); k++) {
                    dest.get(antIndex++).setAge(age);
                }
            }
        }
        if (targetDeadAnts != null && deadCount > 0) {
            for (int i = 0; i < deadCount; i++) {
                Ant dead = new Ant(colony, GameConstants.CLASS_DEAD);
                dead.setDimension(WorldSpaces.OVERWORLD);
                targetDeadAnts.add(dead);
            }
        }
    }

    private static Ant createMaterializedAnt(Colony colony, AntClass type, AntModProfile profile) {
        if (AntModService.isEligibleClass(type)) {
            return AntModService.createAnt(colony, type, profile);
        }
        Ant ant = new Ant(colony, type);
        if (type == GameConstants.CLASS_EGG
                || type == GameConstants.CLASS_LARVA
                || type == GameConstants.CLASS_PUPA
                || type == GameConstants.CLASS_QUEEN) {
            ant.setDimension(WorldSpaces.UNDERWORLD);
        } else {
            ant.setDimension(WorldSpaces.OVERWORLD);
        }
        return ant;
    }

    public int getCount(AntClass type) {
        int idx = indexOf(type);
        return idx >= 0 ? cohorts[idx].totalCount : 0;
    }

    public int getTotalLiving() {
        return totalLiving;
    }

    public int getDeadCount() {
        return deadCount;
    }

    public void addDead(int count) {
        if (count > 0) {
            deadCount += count;
        }
    }

    public int removeDead(int count) {
        if (count <= 0 || deadCount <= 0) {
            return 0;
        }
        int removed = Math.min(count, deadCount);
        deadCount -= removed;
        return removed;
    }

    public void clearDead() {
        deadCount = 0;
    }

    public void clearClass(AntClass type) {
        int idx = indexOf(type);
        if (idx < 0) {
            return;
        }
        CasteCohort cohort = cohorts[idx];
        if (cohort.maxAge >= 0) {
            Arrays.fill(cohort.ageCounts, 0, cohort.maxAge + 1, 0);
            cohort.maxAge = -1;
        }
        totalLiving -= cohort.totalCount;
        cohort.totalCount = 0;
        cohort.modCounts = null;
        cohort.onTradeCount = 0;
    }

    public void addAnts(AntClass type, int count, int age, int modCode) {
        if (count <= 0) {
            return;
        }
        int idx = indexOf(type);
        if (idx < 0) {
            return;
        }
        CasteCohort cohort = cohorts[idx];
        cohort.addToAgeBucket(age, count);
        cohort.addMod(modCode, count);
        cohort.totalCount += count;
        totalLiving += count;
    }

    public void addAntsWithModCounts(AntClass type, int count, int age, Map<Integer, Integer> addedMods) {
        if (count <= 0) {
            return;
        }
        if (addedMods == null || addedMods.isEmpty()) {
            addAnts(type, count, age, AntModProfile.STANDARD_CODE);
            return;
        }
        if (addedMods.size() == 1 && addedMods.containsKey(AntModProfile.STANDARD_CODE)) {
            addAnts(type, count, age, AntModProfile.STANDARD_CODE);
            return;
        }
        int idx = indexOf(type);
        if (idx < 0) {
            return;
        }
        CasteCohort cohort = cohorts[idx];
        int modSum = 0;
        for (Map.Entry<Integer, Integer> entry : addedMods.entrySet()) {
            int c = entry.getValue() != null ? entry.getValue() : 0;
            if (c <= 0) {
                continue;
            }
            cohort.addMod(entry.getKey(), c);
            cohort.totalCount += c;
            totalLiving += c;
            modSum += c;
        }
        if (modSum > 0) {
            cohort.addToAgeBucket(age, modSum);
        }
    }

    public int extractBroodReadyToEvolve(AntClass type, int growthTime) {
        int idx = indexOf(type);
        if (idx < 0) {
            return 0;
        }
        CasteCohort cohort = cohorts[idx];
        if (cohort.totalCount <= 0 || cohort.maxAge < growthTime) {
            return 0;
        }
        int start = Math.max(0, growthTime);
        int extracted = 0;
        for (int a = start; a <= cohort.maxAge; a++) {
            extracted += cohort.ageCounts[a];
            cohort.ageCounts[a] = 0;
        }
        if (extracted <= 0) {
            return 0;
        }
        cohort.recomputeMaxAge(start - 1);
        cohort.removeModsProportionally(extracted, null);
        cohort.totalCount -= extracted;
        totalLiving -= extracted;
        cohort.clampTrade();
        return extracted;
    }

    public int ageAndCullClass(AntClass type, boolean isAdult, boolean isQueen, int lifespan) {
        int idx = indexOf(type);
        if (idx < 0) {
            return 0;
        }
        CasteCohort cohort = cohorts[idx];
        if (cohort.totalCount <= 0) {
            return 0;
        }
        if (cohort.maxAge >= 0) {
            cohort.ensureAgeCapacity(cohort.maxAge + 1);
            for (int a = cohort.maxAge; a >= 0; a--) {
                cohort.ageCounts[a + 1] = cohort.ageCounts[a];
            }
            cohort.ageCounts[0] = 0;
            cohort.maxAge++;
        }
        if (!isAdult || (lifespan > 0 && cohort.maxAge < lifespan)) {
            return 0;
        }
        int deaths = 0;
        int startAge = Math.max(0, lifespan);
        int upper = cohort.maxAge;
        for (int age = startAge; age <= upper; age++) {
            int count = cohort.ageCounts[age];
            if (count <= 0) {
                continue;
            }
            if (!GameNumbers.shouldCheckOldAgeDeath(age, lifespan, isQueen)) {
                continue;
            }
            int chance = GameNumbers.oldAgeDeathChancePercent(age, lifespan);
            if (chance <= 0) {
                continue;
            }
            int died;
            if (chance >= GameNumbers.OLD_AGE_MAX_CHANCE_PERCENT) {
                died = count;
            } else if (count <= DIRECT_ROLL_THRESHOLD) {
                died = 0;
                for (int k = 0; k < count; k++) {
                    if (GameRandom.nextDouble() * GameNumbers.OLD_AGE_MAX_CHANCE_PERCENT < chance) {
                        died++;
                    }
                }
            } else {
                double p = chance / (double) GameNumbers.OLD_AGE_MAX_CHANCE_PERCENT;
                double mean = count * p;
                double std = Math.sqrt(count * p * (1.0 - p));
                double u1 = Math.max(1e-9, GameRandom.nextDouble());
                double u2 = GameRandom.nextDouble();
                double z = Math.sqrt(-2.0 * Math.log(u1)) * Math.cos(2.0 * Math.PI * u2);
                double sampled = mean + z * std;
                int floor = (int) Math.floor(sampled);
                died = GameRandom.nextDouble() < (sampled - floor) ? floor + 1 : floor;
                if (died < 0) died = 0;
                if (died > count) died = count;
            }
            if (died > 0) {
                cohort.ageCounts[age] -= died;
                deaths += died;
            }
        }
        if (deaths > 0) {
            cohort.recomputeMaxAge(upper);
            cohort.removeModsProportionally(deaths, null);
            cohort.totalCount -= deaths;
            totalLiving -= deaths;
            cohort.clampTrade();
        }
        return deaths;
    }

    public int removeYoungest(AntClass type, int amount) {
        if (amount <= 0) {
            return 0;
        }
        int idx = indexOf(type);
        if (idx < 0) {
            return 0;
        }
        CasteCohort cohort = cohorts[idx];
        if (cohort.totalCount <= 0) {
            return 0;
        }
        int toRemove = Math.min(amount, cohort.totalCount);
        int remaining = toRemove;
        for (int a = 0; a <= cohort.maxAge && remaining > 0; a++) {
            int c = cohort.ageCounts[a];
            if (c <= 0) {
                continue;
            }
            int take = Math.min(c, remaining);
            cohort.ageCounts[a] -= take;
            remaining -= take;
        }
        int removed = toRemove - remaining;
        if (removed > 0) {
            cohort.recomputeMaxAge(cohort.maxAge);
            cohort.removeModsProportionally(removed, null);
            cohort.totalCount -= removed;
            totalLiving -= removed;
            cohort.clampTrade();
        }
        return removed;
    }

    public int removeFromClass(AntClass type, int amount) {
        return removeFromClass(type, amount, null);
    }

    public Map<Integer, Integer> removeFromClassReturningMods(AntClass type, int amount) {
        if (amount <= 0) {
            return Collections.emptyMap();
        }
        Map<Integer, Integer> removedMods = new HashMap<>(4);
        int removed = removeFromClass(type, amount, removedMods);
        if (removed <= 0) {
            return Collections.emptyMap();
        }
        return removedMods;
    }

    private int removeFromClass(AntClass type, int amount, Map<Integer, Integer> outRemovedMods) {
        if (amount <= 0) {
            return 0;
        }
        int idx = indexOf(type);
        if (idx < 0) {
            return 0;
        }
        CasteCohort cohort = cohorts[idx];
        if (cohort.totalCount <= 0) {
            return 0;
        }
        int toRemove = Math.min(amount, cohort.totalCount);
        if (toRemove == cohort.totalCount) {
            if (cohort.maxAge >= 0) {
                Arrays.fill(cohort.ageCounts, 0, cohort.maxAge + 1, 0);
                cohort.maxAge = -1;
            }
            cohort.removeModsProportionally(toRemove, outRemovedMods);
            cohort.totalCount = 0;
            totalLiving -= toRemove;
            cohort.onTradeCount = 0;
            return toRemove;
        }
        int total = cohort.totalCount;
        int remaining = toRemove;
        int upper = cohort.maxAge;
        for (int a = upper; a >= 0 && remaining > 0; a--) {
            int c = cohort.ageCounts[a];
            if (c <= 0) {
                continue;
            }
            int take;
            if (remaining >= total) {
                take = c;
            } else {
                double exact = remaining * (double) c / total;
                int floor = (int) exact;
                take = floor + (GameRandom.nextDouble() < (exact - floor) ? 1 : 0);
                if (take > c) take = c;
                if (take > remaining) take = remaining;
            }
            cohort.ageCounts[a] -= take;
            remaining -= take;
            total -= c;
        }
        if (remaining > 0) {
            for (int a = 0; a <= upper && remaining > 0; a++) {
                int c = cohort.ageCounts[a];
                if (c > 0) {
                    int take = Math.min(c, remaining);
                    cohort.ageCounts[a] -= take;
                    remaining -= take;
                }
            }
        }
        int removed = toRemove - remaining;
        if (removed > 0) {
            cohort.recomputeMaxAge(upper);
            cohort.removeModsProportionally(removed, outRemovedMods);
            cohort.totalCount -= removed;
            totalLiving -= removed;
            cohort.clampTrade();
        }
        return removed;
    }

    public int getOnTradeCount(AntClass type) {
        int idx = indexOf(type);
        return idx >= 0 ? cohorts[idx].onTradeCount : 0;
    }

    public int getAvailableForTrade(AntClass type) {
        int idx = indexOf(type);
        if (idx < 0) {
            return 0;
        }
        return Math.max(0, cohorts[idx].totalCount - cohorts[idx].onTradeCount);
    }

    public void reserveTrade(AntClass type, int count) {
        if (count <= 0) {
            return;
        }
        int idx = indexOf(type);
        if (idx < 0) {
            return;
        }
        CasteCohort cohort = cohorts[idx];
        cohort.onTradeCount = Math.min(cohort.totalCount, cohort.onTradeCount + count);
    }

    public void releaseTrade(AntClass type, int count) {
        if (count <= 0) {
            return;
        }
        int idx = indexOf(type);
        if (idx < 0) {
            return;
        }
        CasteCohort cohort = cohorts[idx];
        cohort.onTradeCount = Math.max(0, cohort.onTradeCount - count);
    }

    public Map<Integer, Integer> getModCountsSnapshot(AntClass type) {
        int idx = indexOf(type);
        if (idx < 0) {
            return Collections.emptyMap();
        }
        CasteCohort cohort = cohorts[idx];
        if (cohort.totalCount <= 0) {
            return Collections.emptyMap();
        }
        if (cohort.modCounts == null || cohort.modCounts.isEmpty()) {
            return Map.of(AntModProfile.STANDARD_CODE, cohort.totalCount);
        }
        return cohort.modCounts;
    }

    public Map<String, Integer> exportModCountsForSave(AntClass type) {
        Map<Integer, Integer> byCode = getModCountsSnapshot(type);
        if (byCode.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<String, Integer> result = new HashMap<>(byCode.size() * 2);
        for (Map.Entry<Integer, Integer> entry : byCode.entrySet()) {
            result.put(String.valueOf(entry.getKey()), entry.getValue());
        }
        return result;
    }

    public Map<String, Integer> exportAgeCountsForSave(AntClass type) {
        int idx = indexOf(type);
        if (idx < 0) {
            return Collections.emptyMap();
        }
        CasteCohort cohort = cohorts[idx];
        if (cohort.totalCount <= 0 || cohort.maxAge < 0) {
            return Collections.emptyMap();
        }
        Map<String, Integer> result = new HashMap<>();
        for (int age = 0; age <= cohort.maxAge; age++) {
            int c = cohort.ageCounts[age];
            if (c > 0) {
                result.put(String.valueOf(age), c);
            }
        }
        return result;
    }

    public long getAgeSum(AntClass type) {
        int idx = indexOf(type);
        if (idx < 0) {
            return 0L;
        }
        CasteCohort cohort = cohorts[idx];
        if (cohort.totalCount <= 0 || cohort.maxAge < 0) {
            return 0L;
        }
        long sum = 0L;
        for (int age = 1; age <= cohort.maxAge; age++) {
            int c = cohort.ageCounts[age];
            if (c > 0) {
                sum += (long) age * c;
            }
        }
        return sum;
    }

    public int sampleModCode(Map<Integer, Integer> modPool) {
        if (modPool == null || modPool.isEmpty()) {
            return AntModProfile.STANDARD_CODE;
        }
        if (modPool.size() == 1) {
            return modPool.keySet().iterator().next();
        }
        int total = 0;
        for (int count : modPool.values()) {
            if (count > 0) {
                total += count;
            }
        }
        if (total <= 0) {
            return AntModProfile.STANDARD_CODE;
        }
        int roll = GameRandom.nextInt(total);
        int cumulative = 0;
        for (Map.Entry<Integer, Integer> entry : modPool.entrySet()) {
            int c = entry.getValue() != null ? entry.getValue() : 0;
            if (c <= 0) {
                continue;
            }
            cumulative += c;
            if (roll < cumulative) {
                return entry.getKey();
            }
        }
        return AntModProfile.STANDARD_CODE;
    }
}
