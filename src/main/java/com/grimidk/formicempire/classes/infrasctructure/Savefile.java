package com.grimidk.formicempire.classes.infrasctructure;

import com.grimidk.formicempire.classes.entities.dynasty.War;
import com.grimidk.formicempire.classes.infrasctructure.assets.ClasspathTextFiles;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameNumbers;
import com.grimidk.formicempire.classes.infrasctructure.i18n.LanguageStrings;
import com.grimidk.formicempire.classes.interfaces.ui.AssetStyles;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Savefile implements Serializable {

    private static final long serialVersionUID = 1L;
    public static final int CURRENT_FORMAT_VERSION = 2;

    // --- Global Save Data ---
    private int formatVersion = CURRENT_FORMAT_VERSION;
    private final int id; 
    private String name; 
    private String version;
    private long timestamp;
    private int playTime;
    private int minute;
    private int hour;
    private int day;
    private int month;
    private int year;
    private int worldRadius;
    private int continentCoreRadius;
    private int worldWidth = GameNumbers.WORLD_RECT_WIDTH;
    private int worldHeight = GameNumbers.WORLD_RECT_HEIGHT;
    private String playerDynastyTitleKey;
    private int playerDynastyTitleId;
    private int starterBiomeId = 1;
    private int starterDietId = 1;
    
    // --- Root Summary Data ---
    private int colonyId;
    private String colonyName;
    private int totalAnts;
    private int deadAnts;
    private int workers;
    private int queens;
    
    // --- Resource Summary Data ---
    private int plants;
    private int mushrooms;
    private int protein;
    private int water;
    private int syrups;
    private int resins;
    private int minerals;

    // --- Collections ---
    private List<SavedHex> worldHexes;
    private List<SavedColony> colonies;
    private List<SavedDynasty> dynastys;
    private List<SavedTrade> trades;
    private List<SavedWar> wars;
    private List<SavedWorldHistoryEvent> worldHistory;
    private List<SavedGeographicFeature> geographicFeatures;
    private boolean allowsAchievements = true;
    private boolean spectatorMode = false;
    private boolean globalOutcomeRecorded = false;
    private boolean customWorldGenParams;
    private int genTargetContinents = 3;
    private int genMinIslands = 10;
    private double genContinentalLandPercentage = 0.28;
    private boolean genHasIceCaps = GameNumbers.WORLD_DEFAULT_HAS_ICE_CAPS;
    private double genIceCapPolarLimit = GameNumbers.WORLD_DEFAULT_ICECAP_POLAR_LIMIT;
    private int genTectonicPlateCount = 6;

    public Savefile() {
        this(0, "");
    }

    public Savefile(int id, String name) {
        this.id = id;
        this.name = name;
        this.version = ClasspathTextFiles.load(AssetStyles.META_VERSION, LanguageStrings.VERSION_UNAVAILABLE).trim();
        this.timestamp = System.currentTimeMillis();
        this.worldHexes = new ArrayList<>();
        this.colonies = new ArrayList<>();
        this.dynastys = new ArrayList<>();
        this.trades = new ArrayList<>();
        this.wars = new ArrayList<>();
        this.worldHistory = new ArrayList<>();
        this.geographicFeatures = new ArrayList<>();
        this.minute = 0;
        this.hour = 0;
        this.day = 1;
        this.month = 1;
        this.year = 0; 
        this.worldRadius = 32;
        this.continentCoreRadius = 0;
        this.playerDynastyTitleKey = LanguageStrings.DYNASTY_TITLE_DYNASTY;
    }

    public static class SavedDynasty implements Serializable {
        private static final long serialVersionUID = 1L;
        public int id;
        public String name;
        public String themeBase;
        public int titleId;
        public String titleKey;
        public boolean isPlayer;
        public boolean wildDynasty;
        public String aiPersonality;
        public boolean isDefeated;
        public String rankName;
        public int speciesId;
        public int startingDietId;
        public int researchPoints;
        public int totalNuptialFlights;
        public int diplomatsSentTotal;
        public boolean defaultAutomationEnabled;
        public boolean defaultAutoBuildEnabled;
        public boolean autoDiplomacyEnabled;
        public boolean defaultAutoTunnelsEnabled;
        public boolean defaultAutoLogisticsEnabled;
        public String pactRequestIncomingPolicy = "MANUAL";
        public int lastIncomingPactRequestWorldDay = -1;
        public Map<String, Integer> diplomatSupportToDynasty = new HashMap<>();
        public Map<String, Integer> spySupportToDynasty = new HashMap<>();
        public Map<String, Double> intelligenceToward = new HashMap<>();
        public List<Integer> unlockedUpgradeIds = new ArrayList<>();
        public List<Integer> unlockedSkillIds;
        public List<Integer> announcedRankIds;
        public List<Integer> absorbedDynastyIds = new ArrayList<>();
        public List<Integer> defeatedSpeciesIds = new ArrayList<>();
        public List<Integer> completedAssimilationIds = new ArrayList<>();
        public int currentAssimilationId = -1;
        public double assimilationProgress = 0;
        public int capitalColonyId = -1;
        public double geneticIntegrity = 100.0;
        public int militaryPower;
        public List<Long> knownHexKeys = new ArrayList<>();
        public int exploredHexCount = 0;
        public Map<String, Integer> deathStatistics = new HashMap<>();
        public Map<String, Integer> diplomaticReputations = new HashMap<>();
        public Map<String, String> diplomaticModifierKeys = new HashMap<>();
        public Map<String, List<String>> diplomaticModifierKeySets = new HashMap<>();
        public Map<String, Map<String, Integer>> diplomaticModifierRemainingDays = new HashMap<>();
        public List<Integer> crossDynastyTradeRepGrantedIds = new ArrayList<>();
        public List<Integer> pendingPactRequestFromIds = new ArrayList<>();
        public List<Integer> pendingWarDeclarationFromIds = new ArrayList<>();
        public List<Integer> activeWarDynastyIds = new ArrayList<>();
        public Map<String, Integer> pactBrokenAtWorldMonth = new HashMap<>();
        public Map<String, Integer> pactRequestDeclinedAtWorldMonth = new HashMap<>();
        public Map<String, Integer> tradeRequestDeclinedAtWorldMonth = new HashMap<>();
        public Map<String, Integer> wasAtWarPeacedAtWorldMonth = new HashMap<>();
        public Map<String, Integer> geneticExchangeGrantedAtWorldMonth = new HashMap<>();
        public List<SavedCrossDynastyTradeProposal> pendingTradeProposals = new ArrayList<>();
        public int forcedFlightCooldownDays;
        public List<SavedTunnel> tunnels = new ArrayList<>();
        public List<SavedTunnel> bridges = new ArrayList<>();
        public int originDynastyId;
        public int activeRebellionDynastyId;
        public int pendingRebellionResponseFromId;
        public int integrationTargetDynastyId;
        public double integrationProgressDays;
        public double integrationProgressMonths;
        public boolean integrationDiplomatsManual;
    }

    public static class SavedCrossDynastyTradeProposal implements Serializable {
        private static final long serialVersionUID = 1L;

        public int fromDynastyId;
        public int originColonyId;
        public int destinationColonyId;
        public boolean request;
        public Map<String, Double> loadByResourceId = new HashMap<>();
    }

    public static class SavedColony implements Serializable {
        private static final long serialVersionUID = 1L;
        
        public int id;
        public int dynastyId;
        public String name;
        public String rankName;
        public boolean isPlayer;
        public boolean isCapital;
        public boolean isAutomated;
        public boolean autoBuildEnabled;
        public boolean autoTunnelsEnabled;
        public boolean autoLogisticsEnabled;
        public Map<String, Integer> outgoingColonyDiplomatMissions = new HashMap<>();
        public Map<String, Integer> incomingColonyDiplomatSupport = new HashMap<>();
        public Map<String, Integer> outgoingDynastyDiplomatMissions = new HashMap<>();
        public Map<String, Integer> outgoingDynastySpyMissions = new HashMap<>();
        public int age;
        public int daysWithoutQueen;
        public int q; 
        public int r;        
        public float progress;
        public int totalAnts;
        public int deadAnts;
        public int eggs, pupae, larvae, workers, soldiers, majors, drones, princesses, queens;        
        public int plants, mushrooms, protein, water, syrups, resins, minerals;        
        public float hatchRateWorker, hatchRateSoldier, hatchRateMajor, hatchRateDrone, hatchRatePrincess;
        public Map<String, Double> modHatchRatesFlat = new HashMap<>();
        public Map<String, Integer> workerMods = new HashMap<>();
        public Map<String, Integer> soldierMods = new HashMap<>();
        public Map<String, Integer> majorMods = new HashMap<>();
        public Map<String, Integer> princessMods = new HashMap<>();
        public Map<String, Integer> queenMods = new HashMap<>();
        public Map<String, Integer> eggAges = new HashMap<>();
        public Map<String, Integer> larvaAges = new HashMap<>();
        public Map<String, Integer> pupaAges = new HashMap<>();
        public Map<String, Integer> workerAges = new HashMap<>();
        public Map<String, Integer> soldierAges = new HashMap<>();
        public Map<String, Integer> majorAges = new HashMap<>();
        public Map<String, Integer> droneAges = new HashMap<>();
        public Map<String, Integer> princessAges = new HashMap<>();
        public Map<String, Integer> queenAges = new HashMap<>();
        public int aphids, symbioticMites, dermestids, parasiteAnts, parasiticMites;
        public int pheromoneStormMonthsRemaining;
        public int recentlyConqueredMonthsRemaining;
        public int recentlyIntegratedMonthsRemaining;
        public Map<String, Integer> loyaltyModifierRemainingDays = new HashMap<>();
        public int integrationDiplomatsDeployed;
        public int nativeSpeciesId;
        public int creatineDietMonthsRemaining;
        public int totalDeaths;
        public int loyalty = GameNumbers.DEFAULT_COLONY_LOYALTY;
        public int militaryPower;
        public Map<String, Integer> assignedRoleCounts = new HashMap<>();
        public Map<String, Integer> warAssignedRoleCounts = new HashMap<>();
        public Map<String, Integer> roleDisallowedModsFlat = new HashMap<>();
        public Map<String, Integer> warRoleDisallowedModsFlat = new HashMap<>();
        public Map<String, Integer> localDeathStatistics = new HashMap<>();
        public List<Integer> unlockedBuildingIds = new ArrayList<>();
        public List<SavedResourceSource> savedResourceSources = new ArrayList<>();
        public int nextHuntTargetId = 1;
        public List<SavedHuntTarget> knownHuntTargets = new ArrayList<>();
        public List<SavedHuntExpedition> activeHuntExpeditions = new ArrayList<>();
        public SavedHuntExpedition activeHuntExpedition;
        public int nextInvasionAlertId = 1;
        public List<SavedInvasionAlert> invasionAlerts = new ArrayList<>();
        public List<SavedInvasionDefense> activeInvasionDefenses = new ArrayList<>();
    }

    public static class SavedGeographicFeature implements Serializable {
        private static final long serialVersionUID = 1L;
        public int id;
        public String type;
        public String name;
        public String nameKey;
        public List<int[]> hexCoords = new ArrayList<>();
    }

    public static class SavedInvasionDefense implements Serializable {
        private static final long serialVersionUID = 1L;
        public int alertId;
        public float bugHealth;
        public int tickIndex;
        public int focusTargetIndex;
        public List<SavedHuntPartyMember> party = new ArrayList<>();

        public SavedInvasionDefense(int alertId, float bugHealth, int tickIndex, int focusTargetIndex) {
            this.alertId = alertId;
            this.bugHealth = bugHealth;
            this.tickIndex = tickIndex;
            this.focusTargetIndex = focusTargetIndex;
        }
    }

    public static class SavedInvasionAlert implements Serializable {
        private static final long serialVersionUID = 1L;
        public int id;
        public int speciesId;
        public String scope;
        public int targetColonyId;
        public int deadlineAbsoluteHour;
        public boolean defenseDispatched;

        public SavedInvasionAlert(int id, int speciesId, String scope, int targetColonyId,
                int deadlineAbsoluteHour, boolean defenseDispatched) {
            this.id = id;
            this.speciesId = speciesId;
            this.scope = scope;
            this.targetColonyId = targetColonyId;
            this.deadlineAbsoluteHour = deadlineAbsoluteHour;
            this.defenseDispatched = defenseDispatched;
        }
    }

    public static class SavedHuntPartyMember implements Serializable {
        private static final long serialVersionUID = 1L;
        public int classId;
        public int modProfileCode;
        public int roleId;
        public int slotIndex;
        public int health;
        public float battleHealth;
        public float battleMaxHealth;

        public SavedHuntPartyMember(int classId, int modProfileCode, int roleId, int slotIndex, int health,
                float battleHealth, float battleMaxHealth) {
            this.classId = classId;
            this.modProfileCode = modProfileCode;
            this.roleId = roleId;
            this.slotIndex = slotIndex;
            this.health = health;
            this.battleHealth = battleHealth;
            this.battleMaxHealth = battleMaxHealth;
        }
    }

    public static class SavedHuntExpedition implements Serializable {
        private static final long serialVersionUID = 1L;
        public int targetId;
        public String phase;
        public float travelHoursRemaining;
        public float travelHoursTotal;
        public float bugHealth;
        public int tickIndex;
        public int focusTargetIndex;
        public List<SavedHuntPartyMember> party = new ArrayList<>();

        public SavedHuntExpedition(int targetId, String phase, float travelHoursRemaining, float travelHoursTotal,
                float bugHealth, int tickIndex, int focusTargetIndex) {
            this.targetId = targetId;
            this.phase = phase;
            this.travelHoursRemaining = travelHoursRemaining;
            this.travelHoursTotal = travelHoursTotal;
            this.bugHealth = bugHealth;
            this.tickIndex = tickIndex;
            this.focusTargetIndex = focusTargetIndex;
        }
    }

    public static class SavedHuntTarget implements Serializable {
        private static final long serialVersionUID = 1L;
        public int id;
        public int speciesId;
        public int overworldX;
        public int overworldY;
        public int discoveredWorldDay;
        public int escapeWorldDay;

        public SavedHuntTarget(int id, int speciesId, int overworldX, int overworldY, int discoveredWorldDay,
                int escapeWorldDay) {
            this.id = id;
            this.speciesId = speciesId;
            this.overworldX = overworldX;
            this.overworldY = overworldY;
            this.discoveredWorldDay = discoveredWorldDay;
            this.escapeWorldDay = escapeWorldDay;
        }
    }

    public static class SavedResourceSource implements Serializable {
        private static final long serialVersionUID = 1L;
        public int typeId;
        public int currentQuantity;
        public int initialQuantity;
        public int x;
        public int y;

        public SavedResourceSource(int typeId, int currentQuantity, int initialQuantity, int x, int y) {
            this.typeId = typeId;
            this.currentQuantity = currentQuantity;
            this.initialQuantity = initialQuantity;
            this.x = x;
            this.y = y;
        }
    }
    
    public static class SavedHex implements Serializable {
        private static final long serialVersionUID = 1L;
        public int q;
        public int r;
        public int biomeId;
        public boolean hasColony;
        public int timeOffset;
        public int weatherId;
        public int nonWaterResourceSourcesGenerated;
        public boolean[] riverEdges = new boolean[6];
        public int continentId;
        public int waterDistance;
        public boolean coastal;
        public int elevation;
        public int hydrology;
        public boolean island;
        public int plateId;
        public String faultType;
        public int faultIntensity;
        public int disasterTypeId;
        public int disasterAgeHours;

        public SavedHex(int q, int r, int biomeId, boolean hasColony, int timeOffset, int weatherId) {
            this.q = q;
            this.r = r;
            this.biomeId = biomeId;
            this.hasColony = hasColony;
            this.timeOffset = timeOffset;
            this.weatherId = weatherId;
        }
    }

    public static class SavedTunnel implements Serializable {
        private static final long serialVersionUID = 1L;
        public int qA, rA;
        public int qB, rB;
        public double progress;
        public double totalCost;
        public boolean isComplete;
    }

    public static class SavedWar implements Serializable {
        private static final long serialVersionUID = 1L;
        public int id;
        public int dynastyIdA;
        public int dynastyIdB;
        public int startedWorldMonth;
        public int declaredByDynastyId;
        public String displayName;
        public int militaryPowerAtStartA;
        public int militaryPowerAtStartB;
        public int endedWorldMonth = War.ACTIVE_END_MONTH;
        public int winnerDynastyId;
        public String conclusionKey;
        public int pendingPeaceOfferFromDynastyId;
        public float progressPercent = 50f;
        public int totalStages;
        public int aggressorStagesCaptured;
        public int defenderStagesCaptured;
        public float stageProgress;
        public String stagePhaseKey = GameConstants.WAR_STAGE_ACTIVE_CLASH.getPersistenceKey();
        public int contestedColonyId;
        public int stageAttackerDynastyId;
        public int deployedActiveAttacker;
        public int deployedActiveDefender;
        public int deployedReserveDefender;
        public int aggressorCapitalColonyId;
        public int defenderCapitalColonyId;
        public int redeployHoursRemaining;
        public int stageStartActiveAggressor;
        public int stageStartActiveDefender;
        public String capturedColonyIds = "";
        public String capturedByDynastyIds = "";
        public String dynastyNameA;
        public String dynastyNameB;
        public String winnerDynastyName;
        public boolean rebellionWar;
    }

    public static class SavedWorldHistoryEvent implements Serializable {
        private static final long serialVersionUID = 1L;
        public int year;
        public int month;
        public int day;
        public int hour;
        public int minute;
        public String type;
        public String messageKey;
        public List<String> args = new ArrayList<>();
        public int relatedDynastyId = -1;
        public int relatedColonyId = -1;
        public int relatedWarId = -1;
    }

    public static class SavedTrade implements Serializable {
        private static final long serialVersionUID = 1L;
        public int qOrigin, rOrigin;
        public int qDest, rDest;
        public Map<Integer, Double> load = new HashMap<>();
        public Map<Integer, Double> returnLoad = new HashMap<>();
        public Map<Integer, Integer> transport = new HashMap<>();
        public boolean isRecurrent;
        public boolean isBilateral;
        public int methodId;
        public boolean isActive;
        public int totalHours;
        public int remainingHours;
        public boolean isReturning;
        
        public boolean hasPendingUpdate;
        public Map<Integer, Double> pendingLoad = new HashMap<>();
        public Map<Integer, Double> pendingReturnLoad = new HashMap<>();
        public Map<Integer, Integer> pendingTransport = new HashMap<>();
        public boolean pendingRecurrent;
        public boolean pendingIsBilateral;
        public int pendingMethodId;
    }

    // --- Getters & Setters ---

    public int getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

    public int getPlayTime() { return playTime; }
    public void setPlayTime(int playTime) { this.playTime = playTime; }

    public int getMinute() { return minute; }
    public void setMinute(int minute) { this.minute = minute; }

    public int getHour() { return hour; }
    public void setHour(int hour) { this.hour = hour; }

    public int getDay() { return day; }
    public void setDay(int day) { this.day = day; }

    public int getMonth() { return month; }
    public void setMonth(int month) { this.month = month; }

    public int getYear() { return year; }
    public void setYear(int year) { this.year = year; }

    public int getWorldRadius() { return worldRadius; }
    public void setWorldRadius(int worldRadius) { this.worldRadius = worldRadius; }
    public int getContinentCoreRadius() { return continentCoreRadius; }
    public void setContinentCoreRadius(int continentCoreRadius) { this.continentCoreRadius = continentCoreRadius; }
    public int getWorldWidth() { return worldWidth; }
    public void setWorldWidth(int worldWidth) { this.worldWidth = worldWidth; }
    public int getWorldHeight() { return worldHeight; }
    public void setWorldHeight(int worldHeight) { this.worldHeight = worldHeight; }

    public String getPlayerDynastyTitleKey() { return playerDynastyTitleKey; }
    public void setPlayerDynastyTitleKey(String playerDynastyTitleKey) {
        this.playerDynastyTitleKey = playerDynastyTitleKey;
    }

    public int getPlayerDynastyTitleId() { return playerDynastyTitleId; }
    public void setPlayerDynastyTitleId(int playerDynastyTitleId) {
        this.playerDynastyTitleId = playerDynastyTitleId;
    }

    public int resolvePlayerDynastyTitleId() {
        if (playerDynastyTitleId > 0) {
            return playerDynastyTitleId;
        }
        return GameConstants.getDynastyTitleByKey(
                playerDynastyTitleKey != null ? playerDynastyTitleKey : LanguageStrings.DYNASTY_TITLE_DYNASTY
        ).getId();
    }
    
    public int getColonyId() { return colonyId; }
    public void setColonyId(int colonyId) { this.colonyId = colonyId; }
    
    public String getColonyName() { return colonyName; }
    public void setColonyName(String colonyName) { this.colonyName = colonyName; }
    
    public int getTotalAnts() { return totalAnts; }
    public void setTotalAnts(int totalAnts) { this.totalAnts = totalAnts; }
    
    public int getDeadAnts() { return deadAnts; }
    public void setDeadAnts(int deadAnts) { this.deadAnts = deadAnts; }
    
    public int getWorkers() { return workers; }
    public void setWorkers(int workers) { this.workers = workers; }
    
    public int getQueens() { return queens; }
    public void setQueens(int queens) { this.queens = queens; }
    
    public int getPlants() { return plants; }
    public void setPlants(int plants) { this.plants = plants; }

    public int getMushrooms() { return mushrooms; }   
    public void setMushrooms(int mushrooms) { this.mushrooms = mushrooms; }   

    public int getProtein() { return protein; }
    public void setProtein(int protein) { this.protein = protein; }

    public int getWater() { return water; }
    public void setWater(int water) { this.water = water; }

    public int getSyrups() { return syrups; }
    public void setSyrups(int syrups) { this.syrups = syrups; }

    public int getResins() { return resins; }
    public void setResins(int resins) { this.resins = resins; }

    public int getMinerals() { return minerals; }
    public void setMinerals(int minerals) { this.minerals = minerals; }

    public List<SavedHex> getWorldHexes() { return worldHexes; }
    public void setWorldHexes(List<SavedHex> worldHexes) { this.worldHexes = worldHexes; }

    public List<SavedColony> getColonies() { return colonies; }
    public void setColonies(List<SavedColony> colonies) { this.colonies = colonies; }

    public List<SavedDynasty> getDynastys() { return dynastys; }
    public void setDynastys(List<SavedDynasty> dynastys) { this.dynastys = dynastys; }

    public List<SavedTrade> getTrades() { return trades; }
    public void setTrades(List<SavedTrade> trades) { this.trades = trades; }

    public List<SavedWar> getWars() { return wars; }
    public void setWars(List<SavedWar> wars) { this.wars = wars; }

    public List<SavedWorldHistoryEvent> getWorldHistory() { return worldHistory; }
    public void setWorldHistory(List<SavedWorldHistoryEvent> worldHistory) { this.worldHistory = worldHistory; }

    public List<SavedGeographicFeature> getGeographicFeatures() { return geographicFeatures; }
    public void setGeographicFeatures(List<SavedGeographicFeature> geographicFeatures) { this.geographicFeatures = geographicFeatures; }

    public boolean allowsAchievements() { return allowsAchievements; }

    public void setAllowsAchievements(boolean allowsAchievements) {
        if (!this.allowsAchievements) {
            return;
        }
        this.allowsAchievements = allowsAchievements;
    }

    public void disableAchievements() {
        this.allowsAchievements = false;
    }

    public int getFormatVersion() {
        return formatVersion;
    }

    public void setFormatVersion(int formatVersion) {
        this.formatVersion = formatVersion;
    }

    public boolean isSpectatorMode() {
        return spectatorMode;
    }

    public void setSpectatorMode(boolean spectatorMode) {
        this.spectatorMode = spectatorMode;
    }

    public boolean isGlobalOutcomeRecorded() {
        return globalOutcomeRecorded;
    }

    public void setGlobalOutcomeRecorded(boolean globalOutcomeRecorded) {
        this.globalOutcomeRecorded = globalOutcomeRecorded;
    }

    public int getStarterBiomeId() {
        return starterBiomeId > 0 ? starterBiomeId : 1;
    }

    public void setStarterBiomeId(int starterBiomeId) {
        this.starterBiomeId = starterBiomeId;
    }

    public int getStarterDietId() {
        return starterDietId > 0 ? starterDietId : 1;
    }

    public void setStarterDietId(int starterDietId) {
        this.starterDietId = starterDietId;
    }

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public void setWorldGenerationParams(int targetContinents, int minIslands, double continentalLandPercentage,
            boolean hasIceCaps, double iceCapPolarLimit, int tectonicPlateCount) {
        this.customWorldGenParams = true;
        this.genTargetContinents = targetContinents;
        this.genMinIslands = minIslands;
        this.genContinentalLandPercentage = continentalLandPercentage;
        this.genHasIceCaps = hasIceCaps;
        this.genIceCapPolarLimit = iceCapPolarLimit;
        this.genTectonicPlateCount = tectonicPlateCount;
    }

    public boolean hasCustomWorldGenParams() {
        return customWorldGenParams;
    }

    public int getGenTargetContinents() {
        return genTargetContinents;
    }

    public int getGenMinIslands() {
        return genMinIslands;
    }

    public double getGenContinentalLandPercentage() {
        return genContinentalLandPercentage;
    }

    public boolean isGenHasIceCaps() {
        return genHasIceCaps;
    }

    public double getGenIceCapPolarLimit() {
        return genIceCapPolarLimit;
    }

    public int getGenTectonicPlateCount() {
        return genTectonicPlateCount;
    }
}