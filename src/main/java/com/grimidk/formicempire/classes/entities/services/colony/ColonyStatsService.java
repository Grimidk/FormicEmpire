package com.grimidk.formicempire.classes.entities.services.colony;

import com.grimidk.formicempire.classes.constants.critter.ant.AntClass;
import com.grimidk.formicempire.classes.constants.critter.ant.AntModProfile;
import com.grimidk.formicempire.classes.constants.unlocks.Building;
import com.grimidk.formicempire.classes.constants.world.Temperature;
import com.grimidk.formicempire.classes.entities.critter.Ant;
import com.grimidk.formicempire.classes.entities.dynasty.Colony;
import com.grimidk.formicempire.classes.entities.dynasty.ColonyPopulationSummary;
import com.grimidk.formicempire.classes.entities.dynasty.Dynasty;
import com.grimidk.formicempire.classes.entities.services.dynasty.DynastySynergyService;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameNumbers;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameUnlocks;

import java.util.List;
import java.util.Map;

public class ColonyStatsService {

    private static final float[] SPLIT_10_90 = {0.1f, 0.9f};
    private static final float[] SPLIT_20_80 = {0.2f, 0.8f};
    private static final float[] SPLIT_90_10 = {0.9f, 0.1f};
    private static final float[] SPLIT_50_50 = {0.5f, 0.5f};

    private static final StatsSnapshot EMPTY_SNAPSHOT = new StatsSnapshot(
            null, null, 0, 0, 0, 0,
            0, 0, 0, 0, 0, 0, 0, 0, 0,
            0, 0, 0f, 0f, 0f, 1f, 0f, 0.20, 0.0, 0.0, false);

    private volatile StatsSnapshot cachedSnapshot;

    private static final class StatsSnapshot {
        final Colony colony;
        final Dynasty dynasty;
        final int buildingsVersion;
        final int upgradesVersion;
        final int buildingsSize;
        final int upgradesSize;
        final int plantsCapacity;
        final int mushroomsCapacity;
        final int proteinCapacity;
        final int waterCapacity;
        final int syrupsCapacity;
        final int resinsCapacity;
        final int mineralsCapacity;
        final int eggsCapacity;
        final int queensCapacity;
        final int researchSpeed;
        final int passiveLabResearcherBonus;
        final float layingRate;
        final float conversionRate;
        final float collectingRate;
        final float meatEatingEfficiency;
        final float gravingRate;
        final double thirstBaseResistance;
        final double passiveWaterHourly;
        final double passiveProteinHourly;
        final boolean hasRoleHunter;

        StatsSnapshot(
                Colony colony,
                Dynasty dynasty,
                int buildingsVersion,
                int upgradesVersion,
                int buildingsSize,
                int upgradesSize,
                int plantsCapacity,
                int mushroomsCapacity,
                int proteinCapacity,
                int waterCapacity,
                int syrupsCapacity,
                int resinsCapacity,
                int mineralsCapacity,
                int eggsCapacity,
                int queensCapacity,
                int researchSpeed,
                int passiveLabResearcherBonus,
                float layingRate,
                float conversionRate,
                float collectingRate,
                float meatEatingEfficiency,
                float gravingRate,
                double thirstBaseResistance,
                double passiveWaterHourly,
                double passiveProteinHourly,
                boolean hasRoleHunter) {
            this.colony = colony;
            this.dynasty = dynasty;
            this.buildingsVersion = buildingsVersion;
            this.upgradesVersion = upgradesVersion;
            this.buildingsSize = buildingsSize;
            this.upgradesSize = upgradesSize;
            this.plantsCapacity = plantsCapacity;
            this.mushroomsCapacity = mushroomsCapacity;
            this.proteinCapacity = proteinCapacity;
            this.waterCapacity = waterCapacity;
            this.syrupsCapacity = syrupsCapacity;
            this.resinsCapacity = resinsCapacity;
            this.mineralsCapacity = mineralsCapacity;
            this.eggsCapacity = eggsCapacity;
            this.queensCapacity = queensCapacity;
            this.researchSpeed = researchSpeed;
            this.passiveLabResearcherBonus = passiveLabResearcherBonus;
            this.layingRate = layingRate;
            this.conversionRate = conversionRate;
            this.collectingRate = collectingRate;
            this.meatEatingEfficiency = meatEatingEfficiency;
            this.gravingRate = gravingRate;
            this.thirstBaseResistance = thirstBaseResistance;
            this.passiveWaterHourly = passiveWaterHourly;
            this.passiveProteinHourly = passiveProteinHourly;
            this.hasRoleHunter = hasRoleHunter;
        }

        boolean matches(Colony c, Dynasty d, int bVer, int uVer, int bSize, int uSize) {
            return this.colony == c
                    && this.dynasty == d
                    && this.buildingsVersion == bVer
                    && this.upgradesVersion == uVer
                    && this.buildingsSize == bSize
                    && this.upgradesSize == uSize;
        }
    }

    private StatsSnapshot snapshotFor(Colony colony) {
        if (colony == null) {
            return EMPTY_SNAPSHOT;
        }
        Dynasty dynasty = colony.getDynasty();
        int bVer = colony.getBuildingsVersion();
        int bSize = colony.getUnlockedBuildings().size();
        int uVer = dynasty != null ? dynasty.getUpgradesVersion() : 0;
        int uSize = dynasty != null ? dynasty.getUnlockedUpgrades().size() : 0;
        StatsSnapshot snap = this.cachedSnapshot;
        if (snap != null && snap.matches(colony, dynasty, bVer, uVer, bSize, uSize)) {
            return snap;
        }

        int plantsCap = computePlantsCapacity(colony);
        int mushroomsCap = computeMushroomsCapacity(colony);
        int proteinCap = computeProteinCapacity(colony);
        int waterCap = computeWaterCapacity(colony);
        int syrupsCap = computeSyrupsCapacity(colony);
        int resinsCap = computeResinsCapacity(colony);
        int mineralsCap = computeMineralsCapacity(colony);
        int eggsCap = computeEggsCapacity(colony);
        int queensCap = computeQueensCapacity(colony);
        int resSpeed = computeResearchSpeed(colony);
        int labBonus = computePassiveLabResearcherBonus(colony);
        float layRate = computeLayingRate(colony);
        float convRate = computeConversionRate(colony);
        float collRate = computeCollectingRate(colony);
        float meatEff = computeMeatEatingEfficiency(colony);
        float gravRate = computeGravingRate(colony);
        double thirstRes = computeThirstBaseResistance(colony);
        double passiveWater = 0.0;
        if (colony.hasBuilding(GameUnlocks.PASSIVE_WATER)) {
            double dailyPct = colony.hasUpgrade(GameUnlocks.STAT_PASSIVE_1) ? 0.20 : 0.10;
            passiveWater = (waterCap * dailyPct) / 24.0;
        }
        double passiveProtein = 0.0;
        if (colony.hasBuilding(GameUnlocks.PASSIVE_PROTEIN)) {
            passiveProtein = (proteinCap * GameNumbers.WEB_BUILDING_PROTEIN_DAILY_FRACTION) / 24.0;
        }
        boolean hasHunter = colony.hasUpgrade(GameUnlocks.ROLE_HUNTER);

        StatsSnapshot fresh = new StatsSnapshot(
                colony, dynasty, bVer, uVer, bSize, uSize,
                plantsCap, mushroomsCap, proteinCap, waterCap, syrupsCap, resinsCap, mineralsCap, eggsCap, queensCap,
                resSpeed, labBonus, layRate, convRate, collRate, meatEff, gravRate,
                thirstRes, passiveWater, passiveProtein, hasHunter);
        this.cachedSnapshot = fresh;
        return fresh;
    }

    // --- Capacities ---
    public int getPlantsCapacity(Colony colony) {
        return snapshotFor(colony).plantsCapacity;
    }

    private static int computePlantsCapacity(Colony colony) {
        int base = 0;
        if (colony.hasBuilding(GameUnlocks.PLANT_CHAMBER_5)) base = 400000;
        else if (colony.hasBuilding(GameUnlocks.PLANT_CHAMBER_4)) base = 150000;
        else if (colony.hasBuilding(GameUnlocks.PLANT_CHAMBER_3)) base = 60000;
        else if (colony.hasBuilding(GameUnlocks.PLANT_CHAMBER_2)) base = 25000;
        else if (colony.hasBuilding(GameUnlocks.PLANT_CHAMBER_1)) base = 10000;
        else if (colony.hasBuilding(GameUnlocks.PLANT_CHAMBER_0)) base = 4000;
        if (colony.hasBuilding(GameUnlocks.PLANT_CHAMBER_3_SILK)) {
            base += 60000;
        }
        int result = applyResourceMoundCapacity(colony, base, GameUnlocks.PLANT_MOUND_2, GameUnlocks.PLANT_MOUND_4);
        if (result > 0 && colony != null && colony.hasUpgrade(GameUnlocks.ASSIMILATED_GRANARY)) {
            result = (int) Math.round(result * GameNumbers.ASSIMILATED_GRANARY_PLANT_CAPACITY_MULT);
        }
        return result;
    }

    public int getMushroomsCapacity(Colony colony) {
        return snapshotFor(colony).mushroomsCapacity;
    }

    private static int computeMushroomsCapacity(Colony colony) {
        int base = 0;
        if (colony.hasBuilding(GameUnlocks.MUSHROOM_CHAMBER_5)) base = 600000;
        else if (colony.hasBuilding(GameUnlocks.MUSHROOM_CHAMBER_4)) base = 250000;
        else if (colony.hasBuilding(GameUnlocks.MUSHROOM_CHAMBER_3)) base = 100000;
        else if (colony.hasBuilding(GameUnlocks.MUSHROOM_CHAMBER_2)) base = 40000;
        else if (colony.hasBuilding(GameUnlocks.MUSHROOM_CHAMBER_1)) base = 15000;
        else if (colony.hasBuilding(GameUnlocks.MUSHROOM_CHAMBER_0)) base = 8000;
        if (colony.hasBuilding(GameUnlocks.MUSHROOM_CHAMBER_3_SILK)) {
            base += 100000;
        }
        return applyResourceMoundCapacity(colony, base, GameUnlocks.MUSHROOM_MOUND_2, GameUnlocks.MUSHROOM_MOUND_4);
    }

    public int getProteinCapacity(Colony colony) {
        return snapshotFor(colony).proteinCapacity;
    }

    private static int computeProteinCapacity(Colony colony) {
        int base = 0;
        if (colony.hasBuilding(GameUnlocks.MEAT_CHAMBER_5)) base = 250000;
        else if (colony.hasBuilding(GameUnlocks.MEAT_CHAMBER_4)) base = 100000;
        else if (colony.hasBuilding(GameUnlocks.MEAT_CHAMBER_3)) base = 40000;
        else if (colony.hasBuilding(GameUnlocks.MEAT_CHAMBER_2)) base = 15000;
        else if (colony.hasBuilding(GameUnlocks.MEAT_CHAMBER_1)) base = 5000;
        else if (colony.hasBuilding(GameUnlocks.MEAT_CHAMBER_0)) base = 2000;
        if (colony.hasBuilding(GameUnlocks.MEAT_CHAMBER_3_SILK)) {
            base += 40000;
        }
        return applyResourceMoundCapacity(colony, base, GameUnlocks.MEAT_MOUND_2, GameUnlocks.MEAT_MOUND_4);
    }

    public int getWaterCapacity(Colony colony) {
        return snapshotFor(colony).waterCapacity;
    }

    private static int computeWaterCapacity(Colony colony) {
        int base = 0;
        if (colony.hasBuilding(GameUnlocks.WATER_RESERVOIR_5)) base = 150000;
        else if (colony.hasBuilding(GameUnlocks.WATER_RESERVOIR_4)) base = 60000;
        else if (colony.hasBuilding(GameUnlocks.WATER_RESERVOIR_3)) base = 25000;
        else if (colony.hasBuilding(GameUnlocks.WATER_RESERVOIR_2)) base = 10000;
        else if (colony.hasBuilding(GameUnlocks.WATER_RESERVOIR_1)) base = 2500;
        else if (colony.hasBuilding(GameUnlocks.WATER_RESERVOIR_0)) base = 1000;
        if (colony.hasBuilding(GameUnlocks.WATER_RESERVOIR_3_SILK)) {
            base += 25000;
        }
        return applyResourceMoundCapacity(colony, base, GameUnlocks.WATER_MOUND_2, GameUnlocks.WATER_MOUND_4);
    }

    public int getSyrupsCapacity(Colony colony) {
        return snapshotFor(colony).syrupsCapacity;
    }

    private static int computeSyrupsCapacity(Colony colony) {
        int base = 0;
        if (colony.hasBuilding(GameUnlocks.SYRUP_RESERVOIR_5)) base = 60000;
        else if (colony.hasBuilding(GameUnlocks.SYRUP_RESERVOIR_4)) base = 25000;
        else if (colony.hasBuilding(GameUnlocks.SYRUP_RESERVOIR_3)) base = 10000;
        else if (colony.hasBuilding(GameUnlocks.SYRUP_RESERVOIR_2)) base = 3500;
        else if (colony.hasBuilding(GameUnlocks.SYRUP_RESERVOIR_1)) base = 1200;
        else if (colony.hasBuilding(GameUnlocks.SYRUP_RESERVOIR_0)) base = 500;
        if (colony.hasBuilding(GameUnlocks.SYRUP_RESERVOIR_3_SILK)) {
            base += 10000;
        }
        return applyResourceMoundCapacity(colony, base, GameUnlocks.SYRUP_MOUND_2, GameUnlocks.SYRUP_MOUND_4);
    }

    public int getResinsCapacity(Colony colony) {
        return snapshotFor(colony).resinsCapacity;
    }

    private static int computeResinsCapacity(Colony colony) {
        int base = 0;
        if (colony.hasBuilding(GameUnlocks.RESIN_RESERVOIR_5)) base = 20000;
        else if (colony.hasBuilding(GameUnlocks.RESIN_RESERVOIR_4)) base = 7500;
        else if (colony.hasBuilding(GameUnlocks.RESIN_RESERVOIR_3)) base = 3000;
        else if (colony.hasBuilding(GameUnlocks.RESIN_RESERVOIR_2)) base = 1200;
        else if (colony.hasBuilding(GameUnlocks.RESIN_RESERVOIR_1)) base = 500;
        else if (colony.hasBuilding(GameUnlocks.RESIN_RESERVOIR_0)) base = 200;
        if (colony.hasBuilding(GameUnlocks.RESIN_RESERVOIR_3_SILK)) {
            base += 3000;
        }
        return applyResourceMoundCapacity(colony, base, GameUnlocks.RESIN_MOUND_2, GameUnlocks.RESIN_MOUND_4);
    }

    public int getMineralsCapacity(Colony colony) {
        return snapshotFor(colony).mineralsCapacity;
    }

    private static int computeMineralsCapacity(Colony colony) {
        int base = 0;
        if (colony.hasBuilding(GameUnlocks.ROCK_WAREHOUSE_5)) base = 15000;
        else if (colony.hasBuilding(GameUnlocks.ROCK_WAREHOUSE_4)) base = 6000;
        else if (colony.hasBuilding(GameUnlocks.ROCK_WAREHOUSE_3)) base = 2500;
        else if (colony.hasBuilding(GameUnlocks.ROCK_WAREHOUSE_2)) base = 750;
        else if (colony.hasBuilding(GameUnlocks.ROCK_WAREHOUSE_1)) base = 250;
        else if (colony.hasBuilding(GameUnlocks.ROCK_WAREHOUSE_0)) base = 100;
        if (colony.hasBuilding(GameUnlocks.ROCK_WAREHOUSE_3_SILK)) {
            base += 2500;
        }
        return applyResourceMoundCapacity(colony, base, GameUnlocks.ROCK_MOUND_2, GameUnlocks.ROCK_MOUND_4);
    }

    public int getEggsCapacity(Colony colony) {
        return snapshotFor(colony).eggsCapacity;
    }

    private static int computeEggsCapacity(Colony colony) {
        int base = 0;
        if (colony.hasBuilding(GameUnlocks.EGG_CHAMBER_5)) base = 3000;
        else if (colony.hasBuilding(GameUnlocks.EGG_CHAMBER_4)) base = 1200;
        else if (colony.hasBuilding(GameUnlocks.EGG_CHAMBER_3)) base = 500;
        else if (colony.hasBuilding(GameUnlocks.EGG_CHAMBER_2)) base = 150;
        else if (colony.hasBuilding(GameUnlocks.EGG_CHAMBER_1)) base = 80;
        else if (colony.hasBuilding(GameUnlocks.EGG_CHAMBER_0)) base = 50;
        if (colony.hasBuilding(GameUnlocks.EGG_CHAMBER_3_SILK)) {
            base += 500;
        }
        return base;
    }

    public int getQueensCapacity(Colony colony) {
        return snapshotFor(colony).queensCapacity;
    }

    private static int computeQueensCapacity(Colony colony) {
        boolean canMultiQueen = colony.hasUpgrade(GameUnlocks.ASSIMILATED_MULTIQUEEN);
        
        if (colony.hasBuilding(GameUnlocks.ROYAL_CHAMBER_5)) return canMultiQueen ? 40 : 1;
        if (colony.hasBuilding(GameUnlocks.ROYAL_CHAMBER_4)) return canMultiQueen ? 20 : 1;
        if (colony.hasBuilding(GameUnlocks.ROYAL_CHAMBER_3)) return canMultiQueen ? 10 : 1;
        if (colony.hasBuilding(GameUnlocks.ROYAL_CHAMBER_2)) return canMultiQueen ? 4 : 1;
        if (colony.hasBuilding(GameUnlocks.ROYAL_CHAMBER_1)) return canMultiQueen ? 2 : 1;
        if (colony.hasBuilding(GameUnlocks.ROYAL_CHAMBER_0)) return 1; 
        return 0;
    }

    public static int countHiveMounds(Colony colony) {
        if (colony == null) {
            return 0;
        }
        int count = 0;
        Building[] mounds = {
            GameUnlocks.MUSHROOM_MOUND_2, GameUnlocks.MUSHROOM_MOUND_4,
            GameUnlocks.PLANT_MOUND_2, GameUnlocks.PLANT_MOUND_4,
            GameUnlocks.WATER_MOUND_2, GameUnlocks.WATER_MOUND_4,
            GameUnlocks.MEAT_MOUND_2, GameUnlocks.MEAT_MOUND_4,
            GameUnlocks.SYRUP_MOUND_2, GameUnlocks.SYRUP_MOUND_4,
            GameUnlocks.ROCK_MOUND_2, GameUnlocks.ROCK_MOUND_4,
            GameUnlocks.RESIN_MOUND_2, GameUnlocks.RESIN_MOUND_4
        };
        for (Building m : mounds) {
            if (colony.hasBuilding(m)) {
                count++;
            }
        }
        return count;
    }

    public static int countResourceMounds(Colony colony, Building mound2, Building mound4) {
        if (colony == null) {
            return 0;
        }
        int count = 0;
        if (colony.hasBuilding(mound2)) {
            count++;
        }
        if (colony.hasBuilding(mound4)) {
            count++;
        }
        return count;
    }

    private static int applyResourceMoundCapacity(Colony colony, int base, Building mound2, Building mound4) {
        if (base <= 0) {
            return 0;
        }
        int mounds = countResourceMounds(colony, mound2, mound4);
        if (mounds <= 0) {
            return base;
        }
        double bonus = (GameNumbers.HIVEBUILD_CAPACITY_BONUS_PER_MOUND + GameNumbers.HIVEBUILD_STORAGE_BONUS_PER_MOUND) * mounds;
        return (int) Math.round(base * (1.0 + bonus));
    }

    public static double woodburrowTimeMult(Dynasty dynasty) {
        if (dynasty != null && dynasty.hasUpgrade(GameUnlocks.ASSIMILATED_WOODBURROW)) {
            return GameNumbers.WOODBURROW_TIME_MULT;
        }
        return 1.0;
    }

    public double getEffectiveBuildTime(Colony colony, Building building) {
        if (building == null) {
            return 0;
        }
        Dynasty dynasty = colony != null ? colony.getDynasty() : null;
        return building.getBuildTime() * woodburrowTimeMult(dynasty);
    }

    public static double getTunnelWorkRequired(Dynasty dynasty) {
        return GameNumbers.TUNNEL_WORK_REQUIRED * woodburrowTimeMult(dynasty);
    }

    public static double getBridgeWorkRequired(Dynasty dynasty, int hexDistance) {
        return GameNumbers.BRIDGE_WORK_REQUIRED_PER_HEX * Math.max(1, hexDistance) * woodburrowTimeMult(dynasty);
    }
    public int getAphidCapacity(Colony colony) {
        if (colony.hasUpgrade(GameUnlocks.ROLE_RANCHER)) return 10;
        return 0;
    }
    public int getSourceCapacity(Colony colony) {
        if (colony.hasUpgrade(GameUnlocks.STAT_LOGISTICS_1)) return 5;
        return 1;
    }

    // --- Trade ---
    public double getBaseTradeCapacity(Colony colony) { return 50.0; }

    public double getBaseTradeSecurity(Colony colony) { return 0.5; }

    public double getConvoySecurityMitigationPercent(Colony colony, double totalSec, double dangerFactor) {
        double mitigationPercent = 100.0;
        if (dangerFactor > 0) {
            mitigationPercent = Math.min(100.0, (totalSec / (10.0 + dangerFactor * 50.0)) * 100.0);
        }
        if (hasLocsense(colony)) {
            mitigationPercent = Math.min(100.0,
                    mitigationPercent + GameNumbers.ASSIMILATED_LOCSENSE_CONVOY_SECURITY_FLAT);
        }
        return mitigationPercent;
    }

    public float getLocsenseSpeedMultiplier(Colony colony) {
        return hasLocsense(colony) ? GameNumbers.ASSIMILATED_LOCSENSE_SPEED_MULT : 1f;
    }

    public float getHeatresistSpeedMultiplier(Colony colony) {
        return colony != null && colony.hasUpgrade(GameUnlocks.ASSIMILATED_HEATRESIST)
                ? GameNumbers.ASSIMILATED_HEATRESIST_SPEED_MULT
                : 1f;
    }

    private static boolean hasLocsense(Colony colony) {
        return colony != null && colony.hasUpgrade(GameUnlocks.ASSIMILATED_LOCSENSE);
    }

    // --- Limits ---
    public int getSpreadingLimit(Colony colony) {
        if (colony.hasUpgrade(GameUnlocks.ABILITY_SPREAD_2)) return 9999;
        if (colony.hasUpgrade(GameUnlocks.ABILITY_SPREAD)) return 1;
        return 0;
    }

    // --- Rates ---
    public int getResearchSpeed(Colony colony) {
        return snapshotFor(colony).researchSpeed;
    }

    private static int computeResearchSpeed(Colony colony) {
        if (colony.hasUpgrade(GameUnlocks.STAT_RESEARCH_3)) return 8;
        if (colony.hasUpgrade(GameUnlocks.STAT_RESEARCH_2)) return 4;
        if (colony.hasUpgrade(GameUnlocks.STAT_RESEARCH_1)) return 2;
        if (colony.hasUpgrade(GameUnlocks.ROLE_RESEARCHER)) return 1;
        return 0;
    }

    public int getPassiveLabResearcherBonus(Colony colony) {
        return snapshotFor(colony).passiveLabResearcherBonus;
    }

    private static int computePassiveLabResearcherBonus(Colony colony) {
        if (colony == null || !colony.hasBuilding(GameUnlocks.PASSIVE_LAB)) {
            return 0;
        }
        return colony.hasUpgrade(GameUnlocks.STAT_PASSIVE_1) ? 2 : 1;
    }

    public int getEffectiveResearcherCount(Colony colony) {
        if (colony == null) {
            return 0;
        }
        return colony.getAssignedRoleCount(GameConstants.ROLE_RESEARCHER) + getPassiveLabResearcherBonus(colony);
    }

    public int getHourlyResearchPoints(Colony colony) {
        if (colony == null) {
            return 0;
        }
        int researchers = getEffectiveResearcherCount(colony);
        int assistants = colony.getAssignedRoleCount(GameConstants.ROLE_ASSISTANT);
        if (researchers <= 0 && assistants <= 0) {
            return 0;
        }
        int speed = getResearchSpeed(colony);
        int queenGain = researchers * speed;
        int assistantGain = (int) (assistants * (speed / (double) GameNumbers.RESEARCH_ASSISTANT_EFFICIENCY_DIVISOR));
        return queenGain + assistantGain;
    }

    public int getDailyResearchPoints(Colony colony) {
        return getHourlyResearchPoints(colony) * 24;
    }
    public int getGrowthTime(Colony colony) {
        if (colony.hasUpgrade(GameUnlocks.STAT_GROWTH_3)) return 1;
        if (colony.hasUpgrade(GameUnlocks.STAT_GROWTH_2)) return 2;
        if (colony.hasUpgrade(GameUnlocks.STAT_GROWTH_1)) return 3;
        if (colony.hasUpgrade(GameUnlocks.TYPE_EGG)) return 4;
        return 0;
    }
    public float getLayingRate(Colony colony) {
        return snapshotFor(colony).layingRate;
    }

    private static float computeLayingRate(Colony colony) {
        if (colony.hasUpgrade(GameUnlocks.STAT_LAYING_3)) return 6f;
        if (colony.hasUpgrade(GameUnlocks.STAT_LAYING_2)) return 4f;
        if (colony.hasUpgrade(GameUnlocks.STAT_LAYING_1)) return 2f;
        if (colony.hasUpgrade(GameUnlocks.ROLE_LAYER)) return 1f;
        return 0f;
    }
    public float getConversionRate(Colony colony) {
        return snapshotFor(colony).conversionRate;
    }

    private static float computeConversionRate(Colony colony) {
        if (colony.hasUpgrade(GameUnlocks.STAT_FARMING_3)) return 0.8f;
        if (colony.hasUpgrade(GameUnlocks.STAT_FARMING_2)) return 0.4f;
        if (colony.hasUpgrade(GameUnlocks.STAT_FARMING_1)) return 0.2f;
        if (colony.hasUpgrade(GameUnlocks.ROLE_FARMER)) return 0.1f;
        return 0f;
    }

    public float getMeatEatingEfficiency(Colony colony) {
        return snapshotFor(colony).meatEatingEfficiency;
    }

    private static float computeMeatEatingEfficiency(Colony colony) {
        if (colony == null) {
            return 1f;
        }
        if (colony.hasUpgrade(GameUnlocks.STAT_CARNIVORY_3)) return 8f;
        if (colony.hasUpgrade(GameUnlocks.STAT_CARNIVORY_2)) return 4f;
        if (colony.hasUpgrade(GameUnlocks.STAT_CARNIVORY_1)) return 2f;
        return 1f;
    }
    public float getNursingRate(Colony colony) {
        if (colony.hasUpgrade(GameUnlocks.ROLE_NURSE)) return 10f;
        return 0f;
    }
    public float getGravingRate(Colony colony) {
        return snapshotFor(colony).gravingRate;
    }

    private static float computeGravingRate(Colony colony) {
        if (colony.hasUpgrade(GameUnlocks.STAT_GRAVING_3)) return 24f;
        if (colony.hasUpgrade(GameUnlocks.STAT_GRAVING_2)) return 16f;
        if (colony.hasUpgrade(GameUnlocks.STAT_GRAVING_1)) return 10f;
        if (colony.hasUpgrade(GameUnlocks.ROLE_GRAVER)) return 5f;
        return 0f;
    }
    public float getCollectingRate(Colony colony) {
        return snapshotFor(colony).collectingRate;
    }

    private static float computeCollectingRate(Colony colony) {
        if (colony.hasUpgrade(GameUnlocks.ROLE_FORAGER)) return 1f;
        return 0f;
    }

    public float getHuntingRate(Colony colony) {
        StatsSnapshot snap = snapshotFor(colony);
        if (!snap.hasRoleHunter) {
            return 0f;
        }
        float base = snap.collectingRate;
        return colony.canEatMeat() ? base * GameNumbers.HUNTER_MEAT_COLLECTING_MULT : base;
    }
    public float getParasiteDetection(Colony colony) {
        if (colony.hasUpgrade(GameUnlocks.STAT_POLICING_3)) return 0.55f;
        if (colony.hasUpgrade(GameUnlocks.STAT_POLICING_2)) return 0.35f;
        if (colony.hasUpgrade(GameUnlocks.STAT_POLICING_1)) return 0.2f;
        if (colony.hasUpgrade(GameUnlocks.ROLE_POLICE)) return 0.1f;
        return 0f;
    }
    public float getScoutingRate(Colony colony) {
        if (colony.hasUpgrade(GameUnlocks.STAT_SCOUTING_3)) return 0.8f;
        if (colony.hasUpgrade(GameUnlocks.STAT_SCOUTING_2)) return 0.4f;
        if (colony.hasUpgrade(GameUnlocks.STAT_SCOUTING_1)) return 0.2f;
        if (colony.hasUpgrade(GameUnlocks.ROLE_SCOUT) || colony.hasUpgrade(GameUnlocks.ROLE_EXPLORER)) return 0.1f;
        return 0f;
    }

    public double getConstructionEfficiency(Colony colony) {
        int builderCount = colony.getAssignedRoleCount(GameConstants.ROLE_BUILDER);
        int craneCount = 0;
        if (colony.hasUpgrade(GameUnlocks.ROLE_CRANE)) {
            craneCount = colony.getAssignedRoleCount(GameConstants.ROLE_CRANE);
        }
        int totalPower = builderCount + (craneCount * 25);
        return totalPower / 100.0;
    }

    public float getContaminationMitigation(Colony colony) {
        if (colony.hasUpgrade(GameUnlocks.STAT_CONTAMINATION_3)) return 0.4f; 
        if (colony.hasUpgrade(GameUnlocks.STAT_CONTAMINATION_2)) return 0.6f;
        if (colony.hasUpgrade(GameUnlocks.STAT_CONTAMINATION_1)) return 0.8f;
        return 1.0f; 
    }
    public int getThirstResistance(Colony colony, Temperature temp) {
        int resistance = 20; 
        if (colony.hasUpgrade(GameUnlocks.ASSIMILATED_HEATRESIST)) resistance = 80;
        else if (colony.hasUpgrade(GameUnlocks.STAT_THIRST_2)) resistance = 60;
        else if (colony.hasUpgrade(GameUnlocks.STAT_THIRST_1)) resistance = 40;
        
        if (temp != null) {
            if (temp == GameConstants.TEMP_WARM) resistance /= 2;
            else if (temp == GameConstants.TEMP_HOT) resistance /= 4;
            else if (temp == GameConstants.TEMP_BURNING) resistance /= 8;
        }
        return resistance;
    }

    // --- Stats ---
    public int getBaseHealth(Colony colony) {
        return resolveBaseHealth(colony != null ? colony.getDynasty() : null);
    }

    public static int resolveBaseHealth(Dynasty dynasty) {
        if (dynasty == null || !dynasty.hasUpgrade(GameUnlocks.STAT_SKELETON)) {
            return 0;
        }
        float bonus = 0f;
        if (dynasty.hasUpgrade(GameUnlocks.STAT_HEALTH_1)) {
            bonus += GameNumbers.STAT_HEALTH_1_BONUS;
        }
        if (dynasty.hasUpgrade(GameUnlocks.STAT_HEALTH_2)) {
            bonus += GameNumbers.STAT_HEALTH_2_BONUS;
        }
        return Math.round(GameNumbers.MILITARY_BASELINE_HEALTH * (1f + bonus));
    }

    public static boolean isInCryobiosis(Colony colony, Temperature currentTemp) {
        return colony != null
                && colony.hasUpgrade(GameUnlocks.ASSIMILATED_COLDRESIST)
                && (currentTemp == GameConstants.TEMP_FREEZING || currentTemp == GameConstants.TEMP_COLD);
    }

    public int getBaseTempRes(Colony colony) {
        int base = (colony != null && colony.hasUpgrade(GameUnlocks.STAT_LONGEVITY)) ? 25 : 0;
        if (colony != null && colony.hasUpgrade(GameUnlocks.ASSIMILATED_COLDRESIST)) {
            base += GameNumbers.ASSIMILATED_COLDRESIST_TEMP_RES_BONUS;
        }
        return base;
    }
    public int getBaseRegen(Colony colony) {
        return colony.hasUpgrade(GameUnlocks.STAT_SKELETON) ? GameNumbers.ANT_REGEN_PERCENT_BASE : 0;
    }
    public int getBaseConsumption(Colony colony) { return colony.hasUpgrade(GameUnlocks.STAT_LONGEVITY) ? 1 : 0; }
    public int getBaseLifespan(Colony colony) {
        if (colony == null) {
            return GameNumbers.LIFESPAN_BASE_DAYS;
        }
        if (colony.hasUpgrade(GameUnlocks.STAT_LONGEVITY_3)) {
            return GameNumbers.LIFESPAN_UPGRADE_3_DAYS;
        }
        if (colony.hasUpgrade(GameUnlocks.STAT_LONGEVITY_2)) {
            return GameNumbers.LIFESPAN_UPGRADE_2_DAYS;
        }
        if (colony.hasUpgrade(GameUnlocks.STAT_LONGEVITY)) {
            return GameNumbers.LIFESPAN_BASE_DAYS;
        }
        return GameNumbers.LIFESPAN_NO_UPGRADE_DAYS;
    }

    public int getAntLifespan(Colony colony, AntClass antClass) {
        int baseDays = getBaseLifespan(colony);
        if (antClass == GameConstants.CLASS_WORKER) {
            return GameNumbers.calculateLifespan(baseDays, GameNumbers.LIFESPAN_MULT_WORKER);
        }
        if (antClass == GameConstants.CLASS_SOLDIER) {
            return GameNumbers.calculateLifespan(baseDays, GameNumbers.LIFESPAN_MULT_SOLDIER);
        }
        if (antClass == GameConstants.CLASS_MAJOR) {
            return GameNumbers.calculateLifespan(baseDays, GameNumbers.LIFESPAN_MULT_MAJOR);
        }
        if (antClass == GameConstants.CLASS_DRONE) {
            return GameNumbers.calculateLifespan(baseDays, GameNumbers.LIFESPAN_MULT_DRONE);
        }
        if (antClass == GameConstants.CLASS_PRINCESS) {
            return GameNumbers.calculateLifespan(baseDays, GameNumbers.LIFESPAN_MULT_PRINCESS);
        }
        if (antClass == GameConstants.CLASS_QUEEN) {
            return GameNumbers.calculateLifespan(baseDays, GameNumbers.LIFESPAN_MULT_QUEEN);
        }
        return baseDays;
    }

    public int getAntLifespan(Colony colony, Ant ant) {
        if (ant == null) {
            return getBaseLifespan(colony);
        }
        return getAntLifespan(colony, ant.getAntClass());
    }

    public static float getAssimilatedDamageMultiplier(Dynasty dynasty) {
        if (dynasty == null) {
            return 1f;
        }
        if (DynastySynergyService.isActive(dynasty, GameUnlocks.SUPER_VENOM_SYNERGY)) {
            return GameNumbers.ASSIMILATED_DAMAGE_SYNERGY_FIRE_DEADLY;
        }
        float mult = 1f;
        if (dynasty.hasUpgrade(GameUnlocks.ASSIMILATED_FIREVENOM)) {
            mult += GameNumbers.ASSIMILATED_DAMAGE_ADD_FIRE;
        }
        if (dynasty.hasUpgrade(GameUnlocks.ASSIMILATED_DEADLYVENOM)) {
            mult += GameNumbers.ASSIMILATED_DAMAGE_ADD_DEADLY;
        }
        return mult;
    }

    public static float getAssimilatedAttackSpeedMultiplier(Dynasty dynasty) {
        if (dynasty != null && dynasty.hasUpgrade(GameUnlocks.ASSIMILATED_FASTBITE)) {
            return GameNumbers.ASSIMILATED_ATTACK_SPEED_MULT_FASTBITE;
        }
        return 1f;
    }

    public static float getCombatAttackUpgradeMultiplier(Dynasty dynasty) {
        if (dynasty == null) {
            return 1f;
        }
        float bonus = 0f;
        if (dynasty.hasUpgrade(GameUnlocks.STAT_ATTACK_1)) {
            bonus += GameNumbers.STAT_ATTACK_1_BONUS;
        }
        if (dynasty.hasUpgrade(GameUnlocks.STAT_ATTACK_2)) {
            bonus += GameNumbers.STAT_ATTACK_2_BONUS;
        }
        return 1f + bonus;
    }

    public int getBaseAttack(Colony colony) {
        return resolveBaseAttack(colony != null ? colony.getDynasty() : null);
    }

    public static int resolveBaseAttack(Dynasty dynasty) {
        if (dynasty == null || !dynasty.hasUpgrade(GameUnlocks.STAT_ACID)) {
            return 0;
        }
        float mult = getAssimilatedDamageMultiplier(dynasty) * getCombatAttackUpgradeMultiplier(dynasty);
        return Math.round(GameNumbers.MILITARY_BASELINE_ATTACK * mult);
    }

    public int getBaseAttackSpeed(Colony colony) {
        return resolveBaseAttackSpeed(colony != null ? colony.getDynasty() : null);
    }

    public static int resolveBaseAttackSpeed(Dynasty dynasty) {
        if (dynasty == null || !dynasty.hasUpgrade(GameUnlocks.STAT_ACID)) {
            return 0;
        }
        int base = Math.round(GameNumbers.MILITARY_BASELINE_ATTACK_SPEED
                * getAssimilatedAttackSpeedMultiplier(dynasty));
        if (dynasty.hasUpgrade(GameUnlocks.STAT_ATTACK_SPEED_1)) {
            base += GameNumbers.STAT_ATTACK_SPEED_1_FLAT;
        }
        return base;
    }

    public int getBaseDefense(Colony colony) {
        return resolveBaseDefense(colony != null ? colony.getDynasty() : null);
    }

    public static int resolveBaseDefense(Dynasty dynasty) {
        if (dynasty == null) {
            return 0;
        }
        int defense = 0;
        if (dynasty.hasUpgrade(GameUnlocks.STAT_DEFENSE_1)) {
            defense += GameNumbers.STAT_DEFENSE_FLAT_BONUS;
        }
        if (dynasty.hasUpgrade(GameUnlocks.STAT_DEFENSE_2)) {
            defense += GameNumbers.STAT_DEFENSE_FLAT_BONUS;
        }
        return defense;
    }

    public int getBaseEvasionChance(Colony colony) {
        return resolveBaseEvasionChance(colony != null ? colony.getDynasty() : null);
    }

    public static int resolveBaseEvasionChance(Dynasty dynasty) {
        if (dynasty == null) {
            return (int) GameNumbers.BASE_EVASION_PERCENT;
        }
        int evasion = (int) GameNumbers.BASE_EVASION_PERCENT;
        if (dynasty.hasUpgrade(GameUnlocks.ASSIMILATED_HEATRESIST)) {
            evasion += GameNumbers.ASSIMILATED_HEATRESIST_EVASION_BONUS;
        }
        return Math.round(GameNumbers.clampEvasionPercent(evasion));
    }
    public int getBaseSpeed(Colony colony) { return colony.hasUpgrade(GameUnlocks.STAT_ACID) ? 1 : 0; }
    public int getBaseSize(Colony colony){ return colony.hasUpgrade(GameUnlocks.STAT_LONGEVITY) ? 1 : 0; }
    
    public double getPassiveWaterHourly(Colony colony) {
        return snapshotFor(colony).passiveWaterHourly;
    }

    public double getPassiveProteinHourly(Colony colony) {
        return snapshotFor(colony).passiveProteinHourly;
    }

    // --- Production/Consumption Aggregates ---
    public float[] getForagerSplit(Colony colony) {
        int farmerCount = getEffectiveFarmerCount(colony);
        float convertRate = getConversionRate(colony);
        int plantsNeededPerHour = (int)(farmerCount * convertRate * 60); 
        
        int waterNeed = getWaterConsumption(colony);
        int waterCap = getWaterCapacity(colony);
        boolean lowPlants = colony.getPlants() < (plantsNeededPerHour * 24);
        boolean waterFull = colony.getWater() >= waterCap;
        boolean plantsFull = colony.getPlants() >= getPlantsCapacity(colony);
        boolean criticalWater = !waterFull && colony.getWater() < Math.max(waterNeed * 3, (int) (waterCap * 0.15));

        if (criticalWater) {
            return SPLIT_10_90;
        }
        if (!colony.canEatFungi() && !waterFull && colony.getWater() < (int) (waterCap * 0.6)) {
            return SPLIT_20_80;
        }

        if ((lowPlants && !plantsFull) || (!plantsFull && waterFull)) {
            return SPLIT_90_10; 
        } else if (plantsFull && !waterFull) {
            return SPLIT_10_90; 
        }
        return SPLIT_50_50;
    }
    
    public int getEffectiveFarmerCount(Colony colony) {
        if (!colony.hasUpgrade(GameUnlocks.ROLE_FARMER)) {
            return 0;
        }
        int count = colony.runsFullSimulation()
                ? colony.getActiveRoleCount(GameConstants.ROLE_FARMER)
                : colony.getAssignedRoleCount(GameConstants.ROLE_FARMER);
        if (colony.hasBuilding(GameUnlocks.PASSIVE_FARM)) {
            if (colony.hasUpgrade(GameUnlocks.STAT_PASSIVE_1)) count += 2;
            else count += 1;
        }
        return count;
    }

    public double getPlantProductionHourly(Colony colony) {
        int foragerCount = colony.getAssignedRoleCount(GameConstants.ROLE_FORAGER);
        float split = getForagerSplit(colony)[0];
        return foragerCount * split * getCollectingRate(colony);
    }

    public double getExtrafloralNectarHourly(Colony colony) {
        if (colony == null || !colony.hasUpgrade(GameUnlocks.ASSIMILATED_SYMBIOSIS)) {
            return 0.0;
        }
        return getPlantProductionHourly(colony) * GameNumbers.ASSIMILATED_SYMBIOSIS_NECTAR_RATIO;
    }
    
    public double getWaterProductionHourly(Colony colony) {
        int foragerCount = colony.getAssignedRoleCount(GameConstants.ROLE_FORAGER);
        float split = getForagerSplit(colony)[1];
        StatsSnapshot snap = snapshotFor(colony);
        return (foragerCount * split * snap.collectingRate) + snap.passiveWaterHourly;
    }

    public double getProteinProductionHourly(Colony colony) {
        int hunterCount = colony.getAssignedRoleCount(GameConstants.ROLE_HUNTER);
        return (hunterCount * getHuntingRate(colony)) + snapshotFor(colony).passiveProteinHourly;
    }

    public double getMineralProductionHourly(Colony colony) {
        int minerCount = colony.getAssignedRoleCount(GameConstants.ROLE_MINER);
        return minerCount * getCollectingRate(colony) * GameNumbers.MINING_GATHER_SUCCESS_CHANCE;
    }

    public double getFungiProductionHourly(Colony colony) {
        if (!colony.hasUpgrade(GameUnlocks.STAT_SCOUTING_2)) {
            return 0;
        }
        int foragerCount = colony.getAssignedRoleCount(GameConstants.ROLE_FORAGER);
        return foragerCount * getCollectingRate(colony) * 0.25;
    }

    public double getResinProductionHourly(Colony colony) {
        if (!colony.hasUpgrade(GameUnlocks.STAT_SCOUTING_3) || !colony.hasUpgrade(GameUnlocks.ABILITY_RESIN)) {
            return 0;
        }
        int foragerCount = colony.getAssignedRoleCount(GameConstants.ROLE_FORAGER);
        return foragerCount * getCollectingRate(colony) * 0.15;
    }

    
    public int getPlantProduction(Colony colony) {
        return (int) (getPlantProductionHourly(colony) * 24.0);
    }

    public int getWaterProduction(Colony colony) {
        return (int) (getWaterProductionHourly(colony) * 24.0);
    }

    public int getProteinProduction(Colony colony) {
        return (int) (getProteinProductionHourly(colony) * 24.0);
    }
    
    public int getMineralProduction(Colony colony) {
        return (int) (getMineralProductionHourly(colony) * 24.0);
    }
    
    public int getMineralConsumption(Colony colony) {
        return 0;
    }
    
    public int getPlantConsumption(Colony colony) {
        int farmerCount = getEffectiveFarmerCount(colony);
        double demand = farmerCount * getConversionRate(colony) * 1440.0;
        int available = getPlantProduction(colony) + colony.getPlants();
        return Math.min((int)demand, available);
    }
    
    private static double computeThirstBaseResistance(Colony colony) {
        double baseResistance = 0.20;
        if (colony.hasUpgrade(GameUnlocks.ASSIMILATED_HEATRESIST)) baseResistance = 0.80;
        else if (colony.hasUpgrade(GameUnlocks.STAT_THIRST_2)) baseResistance = 0.60;
        else if (colony.hasUpgrade(GameUnlocks.STAT_THIRST_1)) baseResistance = 0.40;
        return baseResistance;
    }

    public int getWaterConsumption(Colony colony) {
        int adultAnts = 0;
        adultAnts += colony.getWorkers().size();
        adultAnts += colony.getSoldiers().size();
        adultAnts += colony.getMajors().size();
        adultAnts += colony.getDrones().size();
        adultAnts += colony.getPrincesses().size();
        adultAnts += colony.getQueens().size();

        double baseResistance = snapshotFor(colony).thirstBaseResistance;
        
        double consumption = adultAnts * (1.0 - baseResistance);
        if (adultAnts > 0 && consumption < 1.0) return 1;
        
        return (int) Math.ceil(consumption);
    }

    public int getProteinConsumption(Colony colony) {
        if (!colony.canEatFungi()) {
            float meatEff = Math.max(1f, getMeatEatingEfficiency(colony));
            return (int) Math.ceil(colony.getTotalConsumption() / meatEff);
        }
        if (colony.canEatMeat()) {
            return 0;
        }
        int farmerCount = getEffectiveFarmerCount(colony);
        double demand = farmerCount * getConversionRate(colony) * 1440.0;
        int available = getProteinProduction(colony) + colony.getProtein();
        return Math.min((int)demand, available);
    }

    public int getTotalProduction(Colony colony){
        int antBread = colony.hasUpgrade(GameUnlocks.ASSIMILATED_GRANARY)
                ? (int) Math.round(getPlantProduction(colony) * GameNumbers.ASSIMILATED_GRANARY_ANT_BREAD_EFFICIENCY)
                : 0;
        if (!colony.canEatFungi()) {
            return Math.round(getProteinProduction(colony) * getMeatEatingEfficiency(colony)) + antBread;
        }
        int farmerCount = getEffectiveFarmerCount(colony);
        double potentialOutput = farmerCount * getConversionRate(colony) * 1440.0;
        
        if (colony.canEatMeat()) {
            int plantInput = getPlantProduction(colony) + colony.getPlants();
            int fungiOutput = Math.min((int) potentialOutput, plantInput);
            return fungiOutput + Math.round(getProteinProduction(colony) * getMeatEatingEfficiency(colony)) + antBread;
        }

        int sustainableInput = getPlantProduction(colony) + colony.getPlants() + ((getProteinProduction(colony) + colony.getProtein()) * 2);
                               
        return Math.max(Math.min((int)potentialOutput, sustainableInput), antBread);
    }

    public int getTotalConsumption(Colony colony){
        ColonyPopulationSummary summary = colony.getPopulationSummary();
        if (summary != null) {
            float base = getBaseConsumption(colony);
            int totalConsumption = 0;
            for (int i = 0; i < 9; i++) {
                AntClass antClass = ColonyPopulationSummary.classAt(i);
                if (antClass == GameConstants.CLASS_EGG || antClass == GameConstants.CLASS_PUPA) {
                    continue;
                }
                int count = summary.getCount(antClass);
                if (count <= 0) {
                    continue;
                }
                if (!AntModService.isEligibleClass(antClass)) {
                    int perAnt = Math.max(1, (int) Math.ceil(base * antClass.getConsumptionMult()));
                    totalConsumption += count * perAnt;
                    continue;
                }
                Map<Integer, Integer> modCounts = summary.getModCountsSnapshot(antClass);
                for (Map.Entry<Integer, Integer> entry : modCounts.entrySet()) {
                    int c = entry.getValue() != null ? entry.getValue() : 0;
                    if (c <= 0) {
                        continue;
                    }
                    AntModProfile profile = AntModProfile.fromCode(entry.getKey());
                    float consumption = base * antClass.getConsumptionMult() * AntModService.consumptionMult(profile);
                    totalConsumption += c * Math.max(1, (int) Math.ceil(consumption));
                }
            }
            return totalConsumption;
        }
        int totalConsumption = 0;
        for (Map.Entry<AntClass, List<Ant>> entry : colony.getAntGroups().entrySet()) {
            AntClass antClass = entry.getKey();
            if (antClass == GameConstants.CLASS_EGG || antClass == GameConstants.CLASS_PUPA) {
                continue;
            }
            for (Ant ant : entry.getValue()) {
                if (ant == null || !ant.isAlive()) {
                    continue;
                }
                totalConsumption += Math.max(1, (int) Math.ceil(ant.getConsumption()));
            }
        }
        return totalConsumption;
    }

    public int getModFoodOverhead(Colony colony) {
        if (colony == null) {
            return 0;
        }
        int base = getBaseConsumption(colony);
        ColonyPopulationSummary summary = colony.getPopulationSummary();
        if (summary != null) {
            int overhead = 0;
            for (int i = 0; i < 9; i++) {
                AntClass type = ColonyPopulationSummary.classAt(i);
                if (!AntModService.isEligibleClass(type) || summary.getCount(type) <= 0) {
                    continue;
                }
                float baseline = base * type.getConsumptionMult();
                Map<Integer, Integer> modCounts = summary.getModCountsSnapshot(type);
                for (Map.Entry<Integer, Integer> entry : modCounts.entrySet()) {
                    int code = entry.getKey();
                    int c = entry.getValue() != null ? entry.getValue() : 0;
                    if (c <= 0 || code == AntModProfile.STANDARD_CODE) {
                        continue;
                    }
                    float consumption = base * type.getConsumptionMult() * AntModService.consumptionMult(AntModProfile.fromCode(code));
                    overhead += c * Math.max(0, (int) Math.ceil(consumption - baseline));
                }
            }
            return overhead;
        }
        int overhead = 0;
        for (Map.Entry<AntClass, List<Ant>> entry : colony.getAntGroups().entrySet()) {
            AntClass type = entry.getKey();
            if (type == null || !AntModService.isEligibleClass(type)) {
                continue;
            }
            float baseline = base * type.getConsumptionMult();
            for (Ant ant : entry.getValue()) {
                if (ant == null || !ant.isAlive()) {
                    continue;
                }
                overhead += Math.max(0, (int) Math.ceil(ant.getConsumption() - baseline));
            }
        }
        return overhead;
    }

    public int getSubtypeFoodOverhead(Colony colony) {
        return getModFoodOverhead(colony);
    }

    public double getAverageAntAge(Colony colony, AntClass antClass) {
        if (colony == null || antClass == null) {
            return 0.0;
        }
        ColonyPopulationSummary summary = colony.getPopulationSummary();
        if (summary != null) {
            int count = summary.getCount(antClass);
            return count > 0 ? (double) summary.getAgeSum(antClass) / count : 0.0;
        }
        List<Ant> ants = colony.getAntsByClass(antClass);
        if (ants == null || ants.isEmpty()) {
            return 0.0;
        }
        long sum = 0;
        int count = 0;
        for (Ant ant : ants) {
            if (ant != null && ant.isAlive()) {
                sum += ant.getAge();
                count++;
            }
        }
        return count > 0 ? (double) sum / count : 0.0;
    }

    public double getAverageAntAge(Colony colony) {
        if (colony == null) {
            return 0.0;
        }
        ColonyPopulationSummary summary = colony.getPopulationSummary();
        if (summary != null) {
            int total = summary.getTotalLiving();
            if (total <= 0) {
                return 0.0;
            }
            long sum = 0;
            for (int i = 0; i < 9; i++) {
                sum += summary.getAgeSum(ColonyPopulationSummary.classAt(i));
            }
            return (double) sum / total;
        }
        if (colony.getAntGroups() == null) {
            return 0.0;
        }
        long sum = 0;
        int count = 0;
        for (Map.Entry<AntClass, List<Ant>> entry : colony.getAntGroups().entrySet()) {
            List<Ant> ants = entry.getValue();
            if (ants == null) {
                continue;
            }
            for (Ant ant : ants) {
                if (ant != null && ant.isAlive()) {
                    sum += ant.getAge();
                    count++;
                }
            }
        }
        return count > 0 ? (double) sum / count : 0.0;
    }
}
