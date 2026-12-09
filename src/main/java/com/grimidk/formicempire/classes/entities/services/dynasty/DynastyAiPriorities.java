package com.grimidk.formicempire.classes.entities.services.dynasty;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.grimidk.formicempire.classes.constants.dynasty.AiPersonality;
import com.grimidk.formicempire.classes.constants.unlocks.Building;
import com.grimidk.formicempire.classes.constants.unlocks.Upgrade;
import com.grimidk.formicempire.classes.constants.world.Biome;
import com.grimidk.formicempire.classes.entities.dynasty.Colony;
import com.grimidk.formicempire.classes.entities.dynasty.Dynasty;
import com.grimidk.formicempire.classes.entities.services.colony.ColonyStatsService;
import com.grimidk.formicempire.classes.entities.world.Hex;
import com.grimidk.formicempire.classes.infrasctructure.World;
import com.grimidk.formicempire.classes.infrasctructure.registries.DeathCause;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameNumbers;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameUnlocks;

public final class DynastyAiPriorities {

    private DynastyAiPriorities() {
    }

    public static List<Upgrade> researchPriority(Dynasty dynasty) {
        AiPersonality personality = dynasty != null ? dynasty.getAiPersonality() : null;
        boolean carnivore = dynasty != null && !dynasty.canEatFungi() && dynasty.canEatMeat();
        boolean fungi = dynasty == null || dynasty.canEatFungi();
        boolean canMeat = dynasty != null && dynasty.canEatMeat();
        boolean waterStressed = isDynastyWaterStressed(dynasty);
        boolean parasiteOrContamStressed = isDynastyCleanlinessStressed(dynasty);
        boolean raftingOwned = dynasty != null && dynasty.hasUpgrade(GameUnlocks.ASSIMILATED_RAFTING);

        Set<Upgrade> ordered = new LinkedHashSet<>();
        ordered.add(GameUnlocks.ROLE_BUILDER);
        ordered.add(GameUnlocks.TYPE_EGG);
        ordered.add(GameUnlocks.TYPE_SOLDIER);
        ordered.add(GameUnlocks.STAT_RESEARCH_1);
        ordered.add(GameUnlocks.TYPE_PRINCESS);
        ordered.add(GameUnlocks.ROLE_ASSISTANT);
        ordered.add(GameUnlocks.STAT_LOGISTICS_1);
        if (waterStressed) {
            ordered.add(GameUnlocks.STAT_THIRST_1);
        }
        ordered.add(GameUnlocks.ROLE_RANCHER);
        ordered.add(GameUnlocks.STAT_RESEARCH_2);
        ordered.add(GameUnlocks.ABILITY_RESIN);
        ordered.add(GameUnlocks.STAT_THIRST_1);
        if (carnivore) {
            ordered.add(GameUnlocks.STAT_CARNIVORY_1);
            ordered.add(GameUnlocks.STAT_GRAVING_1);
            ordered.add(GameUnlocks.ROLE_CATCHER);
        }
        if (parasiteOrContamStressed) {
            ordered.add(GameUnlocks.STAT_CONTAMINATION_1);
            ordered.add(GameUnlocks.STAT_GRAVING_1);
            ordered.add(GameUnlocks.ROLE_CATCHER);
        }
        if (personality == AiPersonality.MILITARIST) {
            ordered.add(GameUnlocks.STAT_ATTACK_1);
            ordered.add(GameUnlocks.STAT_HEALTH_1);
            ordered.add(GameUnlocks.STAT_DEFENSE_1);
            ordered.add(GameUnlocks.ROLE_DIPLOMAT);
        } else {
            ordered.add(GameUnlocks.ROLE_DIPLOMAT);
            if (fungi) {
                ordered.add(GameUnlocks.STAT_FARMING_1);
            }
            if (canMeat) {
                ordered.add(GameUnlocks.STAT_CARNIVORY_1);
            }
            ordered.add(GameUnlocks.STAT_ATTACK_1);
            ordered.add(GameUnlocks.STAT_HEALTH_1);
            ordered.add(GameUnlocks.STAT_DEFENSE_1);
        }
        ordered.add(GameUnlocks.STAT_LAYING_1);
        ordered.add(GameUnlocks.STAT_GROWTH_1);
        ordered.add(GameUnlocks.STAT_THIRST_2);
        ordered.add(GameUnlocks.ROLE_CATCHER);
        ordered.add(GameUnlocks.ABILITY_CATCH_DERMESTID);
        ordered.add(GameUnlocks.STAT_SYMBIOTIC_MITE_1);
        ordered.add(GameUnlocks.STAT_SCOUTING_1);
        ordered.add(GameUnlocks.ROLE_SPY);
        ordered.add(GameUnlocks.ABILITY_PHEROMONE_STORM);
        ordered.add(GameUnlocks.ABILITY_CREATINE_DIET);
        ordered.add(GameUnlocks.ABILITY_FORCED_FLIGHT);
        ordered.add(GameUnlocks.ROLE_EXPLORER);
        ordered.add(GameUnlocks.STAT_GRAVING_1);
        ordered.add(GameUnlocks.STAT_CONTAMINATION_1);
        ordered.add(GameUnlocks.STAT_POLICING_1);
        ordered.add(GameUnlocks.STAT_LONGEVITY_2);
        ordered.add(GameUnlocks.STAT_RESEARCH_3);
        if (fungi) {
            ordered.add(GameUnlocks.STAT_FARMING_2);
        }
        if (canMeat) {
            ordered.add(GameUnlocks.STAT_CARNIVORY_2);
        }
        ordered.add(GameUnlocks.STAT_GROWTH_2);
        ordered.add(GameUnlocks.STAT_LAYING_2);
        ordered.add(GameUnlocks.STAT_SCOUTING_2);
        ordered.add(GameUnlocks.STAT_GRAVING_2);
        ordered.add(GameUnlocks.STAT_CONTAMINATION_2);
        ordered.add(GameUnlocks.STAT_POLICING_2);
        ordered.add(GameUnlocks.STAT_DERMESTID_1);
        ordered.add(GameUnlocks.STAT_DIPLOMAT_PRESSURE_2);
        if (raftingOwned) {
            ordered.add(GameUnlocks.STAT_RAFTING_1);
            ordered.add(GameUnlocks.STAT_RAFTING_2);
            ordered.add(GameUnlocks.ABILITY_BRIDGES);
        }
        ordered.add(GameUnlocks.STAT_PASSIVE_1);
        ordered.add(GameUnlocks.ABILITY_TUNNELS);
        ordered.add(GameUnlocks.ROLE_ENGINEER);
        ordered.add(GameUnlocks.ABILITY_BRIDGES);
        ordered.add(GameUnlocks.STAT_RAFTING_1);
        ordered.add(GameUnlocks.STAT_RAFTING_2);
        ordered.add(GameUnlocks.ROLE_ESCORT);
        ordered.add(GameUnlocks.ROLE_TRANSPORT);
        ordered.add(GameUnlocks.ROLE_SKYTRANS);
        ordered.add(GameUnlocks.STAT_GROWTH_3);
        ordered.add(GameUnlocks.STAT_LONGEVITY_3);
        if (fungi) {
            ordered.add(GameUnlocks.STAT_FARMING_3);
        }
        if (canMeat) {
            ordered.add(GameUnlocks.STAT_CARNIVORY_3);
        }
        ordered.add(GameUnlocks.STAT_SCOUTING_3);
        ordered.add(GameUnlocks.STAT_GRAVING_3);
        ordered.add(GameUnlocks.STAT_CONTAMINATION_3);
        ordered.add(GameUnlocks.STAT_POLICING_3);
        ordered.add(GameUnlocks.STAT_LAYING_3);
        ordered.add(GameUnlocks.STAT_DIPLOMAT_PRESSURE_3);
        ordered.add(GameUnlocks.STAT_HEX_SUSTAIN);
        ordered.add(GameUnlocks.STAT_WORKER_SPEED_2);
        ordered.add(GameUnlocks.STAT_ATTACK_2);
        ordered.add(GameUnlocks.STAT_HEALTH_2);
        ordered.add(GameUnlocks.STAT_DEFENSE_2);
        ordered.add(GameUnlocks.STAT_ATTACK_SPEED_1);
        ordered.add(GameUnlocks.ROLE_SIEGE);

        List<Upgrade> remaining = new ArrayList<>();
        for (Upgrade upgrade : GameUnlocks.getUpgrades()) {
            if (upgrade != null && upgrade.getCost() > 0 && !ordered.contains(upgrade)) {
                remaining.add(upgrade);
            }
        }
        remaining.sort(Comparator.comparingInt(Upgrade::getCost).thenComparingInt(Upgrade::getId));
        ordered.addAll(remaining);
        return new ArrayList<>(ordered);
    }

    private static boolean isDynastyWaterStressed(Dynasty dynasty) {
        if (dynasty == null) {
            return false;
        }
        if (dynasty.getGlobalDeathStatistics().getOrDefault(DeathCause.DEHYDRATION, 0) > 10) {
            return true;
        }
        World world = dynasty.getOwningWorld();
        for (Colony colony : dynasty.getColonies()) {
            if (colony == null) {
                continue;
            }
            int cap = colony.getStatsService().getWaterCapacity(colony);
            if (cap > 0 && colony.getWater() < cap * 0.25) {
                return true;
            }
            if (world != null) {
                Hex hex = world.getHexOfColony(colony);
                Biome biome = hex != null ? hex.getBiome() : null;
                if (biome != null && biome.isIsHumid() <= GameNumbers.BIOME_DRY_HUMIDITY_MAX) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isDynastyCleanlinessStressed(Dynasty dynasty) {
        if (dynasty == null) {
            return false;
        }
        if (dynasty.getGlobalDeathStatistics().getOrDefault(DeathCause.CONTAMINATION, 0) > 5) {
            return true;
        }
        for (Colony colony : dynasty.getColonies()) {
            if (colony != null && (colony.getDeadAnts().size() >= 30 || colony.getParasiteAnts() > 0 || colony.getParasiticMites() > 0)) {
                return true;
            }
        }
        return false;
    }

    public static Upgrade tryPurchaseNextUpgrade(Dynasty dynasty) {
        if (dynasty == null || dynasty.isPlayer()) {
            return null;
        }
        if (!dynasty.hasUpgrade(GameUnlocks.ABILITY_RESEARCH)
                && dynasty.getResearchPoints() < 100) {
            return null;
        }
        int rp = dynasty.getResearchPoints();
        int primaryCost = -1;
        for (Upgrade upgrade : researchPriority(dynasty)) {
            if (upgrade == null || dynasty.hasUpgrade(upgrade)) {
                continue;
            }
            if (!GameUnlocks.isUpgradeRequirementMet(dynasty, upgrade)) {
                continue;
            }
            if (!GameUnlocks.meetsExtraAutomationPrerequisites(dynasty, upgrade)) {
                continue;
            }
            if (!upgrade.isAvailableFor(dynasty)) {
                continue;
            }
            int cost = upgrade.getCost();
            if (cost <= 0) {
                continue;
            }
            if (primaryCost < 0) {
                if (rp >= cost) {
                    dynasty.addResearchPoints(-cost);
                    dynasty.unlockUpgrade(upgrade);
                    unlockFreeCompanions(dynasty, upgrade);
                    return upgrade;
                }
                primaryCost = cost;
                continue;
            }
            if (cost <= rp && (long) cost * 3L <= primaryCost) {
                dynasty.addResearchPoints(-cost);
                dynasty.unlockUpgrade(upgrade);
                unlockFreeCompanions(dynasty, upgrade);
                return upgrade;
            }
        }
        return null;
    }

    private static void unlockFreeCompanions(Dynasty dynasty, Upgrade purchased) {
        if (purchased == GameUnlocks.TYPE_SOLDIER
                || (dynasty.hasUpgrade(GameUnlocks.TYPE_SOLDIER) && !dynasty.hasUpgrade(GameUnlocks.TYPE_MAJOR))) {
            dynasty.unlockUpgrade(GameUnlocks.TYPE_MAJOR);
        }
        if (purchased == GameUnlocks.TYPE_PRINCESS) {
            dynasty.unlockUpgrade(GameUnlocks.TYPE_QUEEN);
        }
        if (purchased == GameUnlocks.ABILITY_TUNNELS) {
            dynasty.unlockUpgrade(GameUnlocks.ROLE_BORER);
        }
        if (dynasty.getAiPersonality() == AiPersonality.MILITARIST
                && (purchased == GameUnlocks.STAT_ATTACK_1
                || purchased == GameUnlocks.STAT_HEALTH_1
                || purchased == GameUnlocks.STAT_DEFENSE_1)) {
            dynasty.unlockUpgrade(GameUnlocks.STAT_ACID);
            dynasty.unlockUpgrade(GameUnlocks.STAT_SKELETON);
        }
    }

    public static int buildingPriorityScore(Colony colony, Building building) {
        int base = buildingPriorityScore(building);
        if (colony == null || building == null || building.getNameKey() == null) {
            return base;
        }
        String key = building.getNameKey();
        ColonyStatsService stats = colony.getStatsService();
        int antTotal = colony.getAntTotal();
        int waterCap = stats.getWaterCapacity(colony);
        boolean dryBiome = false;
        Dynasty dynasty = colony.getDynasty();
        if (dynasty != null && dynasty.getOwningWorld() != null) {
            Hex hex = dynasty.getOwningWorld().getHexOfColony(colony);
            Biome biome = hex != null ? hex.getBiome() : null;
            dryBiome = biome != null && biome.isIsHumid() <= GameNumbers.BIOME_DRY_HUMIDITY_MAX;
        }
        boolean waterNeed = dryBiome
                || (waterCap > 0 && (colony.getWater() < waterCap * 0.30 || antTotal >= waterCap * 0.55));
        if (waterNeed && (key.startsWith("WATER_RESERVOIR_") || key.equals("PASSIVE_WATER"))) {
            return 6 + buildingTier(building);
        }
        if (key.equals("PASSIVE_LAB")) {
            return 8;
        }
        if (!colony.canEatFungi() && (key.startsWith("MEAT_CHAMBER_") || key.equals("PASSIVE_PROTEIN"))) {
            int meatCap = stats.getProteinCapacity(colony);
            int meatBonus = (meatCap > 0 && colony.getProtein() >= meatCap * 0.75) ? 7 : 12;
            return meatBonus + buildingTier(building);
        }
        if (colony.canEatFungi() && (key.startsWith("MUSHROOM_CHAMBER_") || key.startsWith("PLANT_CHAMBER_") || key.equals("PASSIVE_FARM"))) {
            return 10 + buildingTier(building);
        }
        int eggsCap = stats.getEggsCapacity(colony);
        if (key.startsWith("EGG_CHAMBER_") && eggsCap > 0 && colony.getEggs().size() >= eggsCap * 0.75) {
            return 12 + buildingTier(building);
        }
        if ((key.equals("BUILDING_COMPOSTER") || key.equals("PASSIVE_GRAVE")) && colony.getDeadAnts().size() >= 30) {
            return 14;
        }
        if (key.startsWith("ROYAL_CHAMBER_")
                && colony.hasUpgrade(GameUnlocks.ASSIMILATED_MULTIQUEEN)
                && colony.getQueens().size() >= stats.getQueensCapacity(colony)) {
            return 15 + buildingTier(building);
        }
        return base;
    }

    public static int buildingPriorityScore(Building building) {
        if (building == null) {
            return 1000;
        }
        String key = building.getNameKey();
        if (key == null) {
            return 500;
        }
        if (key.startsWith("RESIN_RESERVOIR_0") || key.startsWith("ROCK_WAREHOUSE_0")) {
            return 5;
        }
        if (key.startsWith("MUSHROOM_CHAMBER_") || key.startsWith("PLANT_CHAMBER_") || key.startsWith("MEAT_CHAMBER_")) {
            return 10 + buildingTier(building);
        }
        if (key.equals("PASSIVE_LAB")) {
            return 15;
        }
        if (key.startsWith("WATER_RESERVOIR_")) {
            return 20 + buildingTier(building);
        }
        if (key.startsWith("RESIN_RESERVOIR_") || key.startsWith("ROCK_WAREHOUSE_")) {
            return 30 + buildingTier(building);
        }
        if (key.startsWith("EGG_CHAMBER_")) {
            return 40 + buildingTier(building);
        }
        if (key.startsWith("ROYAL_CHAMBER_")) {
            return 55 + buildingTier(building);
        }
        if (key.startsWith("PASSIVE_")) {
            return 80;
        }
        return 100 + building.getMineralCost() + building.getResinCost();
    }

    private static int buildingTier(Building building) {
        return Math.max(0, building.getLevel());
    }
}
