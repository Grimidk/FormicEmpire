package com.grimidk.formicempire.classes.entities.dynasty;

import com.grimidk.formicempire.classes.entities.spatial.Room;
import java.util.AbstractList;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Deque;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;
import java.awt.Rectangle;

import com.grimidk.formicempire.classes.entities.services.colony.*;
import com.grimidk.formicempire.classes.entities.services.dynasty.DynastyDiplomacyService;
import com.grimidk.formicempire.classes.entities.services.dynasty.DynastyIntelligenceService;
import com.grimidk.formicempire.classes.constants.critter.Species;
import com.grimidk.formicempire.classes.constants.critter.ant.AntClass;
import com.grimidk.formicempire.classes.constants.critter.ant.AntMod;
import com.grimidk.formicempire.classes.constants.critter.ant.AntModProfile;
import com.grimidk.formicempire.classes.constants.critter.ant.AntModSlot;
import com.grimidk.formicempire.classes.constants.critter.ant.AntRole;
import com.grimidk.formicempire.classes.constants.critter.ant.SpeciesDiet;
import com.grimidk.formicempire.classes.constants.dynasty.colony.ColonyLoyaltyModifier;
import com.grimidk.formicempire.classes.constants.dynasty.Rank;
import com.grimidk.formicempire.classes.constants.critter.ant.AntSpecies;
import com.grimidk.formicempire.classes.constants.misc.ResourceType;
import com.grimidk.formicempire.classes.constants.unlocks.Building;
import com.grimidk.formicempire.classes.constants.unlocks.Upgrade;
import com.grimidk.formicempire.classes.entities.critter.Ant;
import com.grimidk.formicempire.classes.entities.critter.Critter;
import com.grimidk.formicempire.classes.entities.spatial.Dimension;
import com.grimidk.formicempire.classes.infrasctructure.Engine;
import com.grimidk.formicempire.classes.infrasctructure.audio.SfxService;
import com.grimidk.formicempire.classes.infrasctructure.Savefile;
import com.grimidk.formicempire.classes.entities.dynasty.Trade;
import com.grimidk.formicempire.classes.entities.world.Bridge;
import com.grimidk.formicempire.classes.entities.world.Tunnel;
import com.grimidk.formicempire.classes.infrasctructure.World;
import com.grimidk.formicempire.classes.infrasctructure.managers.GlossaryDiscoveryService;
import com.grimidk.formicempire.classes.infrasctructure.managers.TradeManager;
import com.grimidk.formicempire.classes.infrasctructure.i18n.ColonyLogPrefixes;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameNumbers;
import com.grimidk.formicempire.classes.infrasctructure.util.GameRandom;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameUnlocks;
import com.grimidk.formicempire.classes.infrasctructure.registries.SoundEffects;
import com.grimidk.formicempire.classes.infrasctructure.i18n.LanguageStrings;
import com.grimidk.formicempire.classes.infrasctructure.registries.WorldSpaces;
import com.grimidk.formicempire.classes.constants.world.Biome;
import com.grimidk.formicempire.classes.constants.world.Season;
import com.grimidk.formicempire.classes.constants.world.Temperature;
import com.grimidk.formicempire.classes.entities.hunt.HuntExpedition;
import com.grimidk.formicempire.classes.entities.hunt.KnownHuntTarget;
import com.grimidk.formicempire.classes.entities.invasion.InvasionAlert;
import com.grimidk.formicempire.classes.entities.world.Hex;
import com.grimidk.formicempire.classes.entities.world.ResourceSource;

public class Colony {
    
    // --- Basic Data ---
    private final int id;
    private Dynasty dynasty;
    private String name;
    private boolean isPlayer;
    private Rank rank;
    private boolean isActive;
    private boolean automationEnabled = false; 
    private boolean autoBuildEnabled = false;
    private boolean autoTunnelsEnabled = false;
    private boolean autoLogisticsEnabled = false;
    private boolean isCapital = false;
    private int age;
    private int daysWithoutQueen;
    private int loyalty = GameNumbers.DEFAULT_COLONY_LOYALTY;
    private int militaryPower;
    private int activeMilitaryPower;
    private int reserveMilitaryPower;
    
    // --- Population Data ---
    private final Map<AntClass, List<Ant>> antGroups;
    private volatile List<Ant> deadAnts;
    private volatile List<Critter> critters;
    private volatile ColonyPopulationSummary populationSummary;
    
    private final Map<AntRole, Integer> peaceAssignedRoleCounts = createEmptyRoleCountMap();
    private final Map<AntRole, Integer> warAssignedRoleCounts = createEmptyRoleCountMap();
    private final Map<AntRole, Set<Integer>> peaceRoleDisallowedMods = new HashMap<>();
    private final Map<AntRole, Set<Integer>> warRoleDisallowedMods = new HashMap<>();
    private Map<AntRole, Integer> activeRoleCountCache;
    private boolean roleAssignmentDirty = true;
    private int lastRoleAssignmentPopKey = Integer.MIN_VALUE;
    private final Map<Integer, Integer> outgoingColonyDiplomatMissions = new HashMap<>();
    private final Map<Integer, Integer> incomingColonyDiplomatSupport = new HashMap<>();
    private final Map<Integer, Integer> outgoingDynastyDiplomatMissions = new HashMap<>();
    private final Map<Integer, Integer> outgoingDynastySpyMissions = new HashMap<>();
    private int integrationDiplomatsDeployed;
    private int nativeSpeciesId;
    private Boolean affordableResearchCached;
    private Building affordableBuildingCached;
    private boolean affordableBuildingCacheValid;
    private Integer cachedTotalConsumption;
    private int cachedTotalConsumptionKey = Integer.MIN_VALUE;
    private final Set<Building> buildings;
    private volatile int buildingsVersion;

    // --- Resource Data ---
    private double plants;
    private double mushrooms;
    private double protein;
    private double water;
    private double syrups;
    private double resins;
    private double minerals;
    
    private int aphids; 
    private int symbioticMites;
    private int dermestids;
    private int parasiteAnts;
    private int parasiticMites;

    private int pheromoneStormMonthsRemaining;
    private int recentlyConqueredMonthsRemaining;
    private int recentlyIntegratedMonthsRemaining;
    private final Map<String, Integer> loyaltyModifierRemainingDays = new HashMap<>();
    private int creatineDietMonthsRemaining;

    // --- Hatch Rate Data ---
    private float hatchRateWorker;
    private float hatchRateSoldier;
    private float hatchRateMajor;
    private float hatchRateDrone;
    private float hatchRatePrincess;
    private Map<AntClass, Map<AntModSlot, Map<Integer, Float>>> modHatchRates =
            AntModService.defaultModRates();

    // --- Misc. Data ---
    private int totalDeaths;
    private int gameAreaWidth = 1;
    private int gameAreaHeight = 1;
    private long physicsStepSequence;
    private Rectangle lastPhysicsViewport;
    private Dimension lastPhysicsDimension;
    private Building currentBuildingProject = null;
    private Tunnel currentTunnelProject = null;
    private Bridge currentBridgeProject = null;
    private double buildingProgressHours = 0.0;
    private transient int lastAutomationFingerprint = Integer.MIN_VALUE;
    private static final int MAX_EVENT_LOG_SIZE = 200;
    private static final String[] KNOWN_LOG_PREFIXES = {
        ColonyLogPrefixes.INVASION_SUCCESS,
        ColonyLogPrefixes.INVASION_FAILURE,
        ColonyLogPrefixes.HUNT_SUCCESS,
        ColonyLogPrefixes.HUNT_FAILURE,
        ColonyLogPrefixes.DEATH,
        ColonyLogPrefixes.WARNING,
        ColonyLogPrefixes.SUCCESS,
        ColonyLogPrefixes.COMPOST,
        ColonyLogPrefixes.NUPTIAL,
        ColonyLogPrefixes.TRADE,
        ColonyLogPrefixes.DYNASTY,
        ColonyLogPrefixes.WAR,
        ColonyLogPrefixes.FAILURE,
        ColonyLogPrefixes.AUTOMATION,
        ColonyLogPrefixes.PROMOTION,
        ColonyLogPrefixes.INVASION,
        ColonyLogPrefixes.HUNT,
        ColonyLogPrefixes.DISASTER,
        ColonyLogPrefixes.INFO
    };

    public record ColonyEvent(
            int colonyId,
            String colonyName,
            String prefix,
            String body,
            int year,
            int month,
            int day,
            int hour) {
        public String formatDate() {
            return String.format("Y%d M%02d D%02d", year, month, day);
        }
    }

    private final Deque<String> eventLog = new ArrayDeque<>();
    private final Deque<ColonyEvent> recentLogHistory = new ArrayDeque<>();
    private transient String lastLoggedContaminationLevel;
    private final List<com.grimidk.formicempire.classes.entities.hunt.KnownHuntTarget> knownHuntTargets = new ArrayList<>();
    private final List<com.grimidk.formicempire.classes.entities.hunt.HuntExpedition> activeHuntExpeditions = new ArrayList<>();
    private int nextHuntTargetId = 1;
    private final List<InvasionAlert> invasionAlerts = new ArrayList<>();
    private int nextInvasionAlertId = 1;
    private final List<com.grimidk.formicempire.classes.entities.invasion.InvasionDefense> activeInvasionDefenses =
            new ArrayList<>();

    // --- Room Bounds ---
    private Rectangle entranceBounds;
    private Rectangle storageBounds; 
    private Rectangle farmBounds;    
    private Rectangle nurseryBounds; 
    private Rectangle royalBounds;   
    private Rectangle rancherBounds; 
    private Rectangle graverBounds;
    private Rectangle breederBounds; 
    private Rectangle transitBounds; 
    private Rectangle insectPenBounds;

    // --- Service Dependencies ---
    private transient Hex hostHex;
    private transient ColonyStatsService statsService;
    private transient ColonySpatialService spatialService;
    private transient ColonySourceService sourceService;
    private transient ColonyPathfindingService pathfindingService;
    private transient ColonyLabourService labourService;
    private transient ColonyPopulationService populationService;
    private transient ColonyDeathService deathService;
    private transient ColonyPhysicsService physicsService;
    private transient ColonyLocationService locationService;
    private transient ColonyAutomationService automationService;
    private transient ColonyResourceService resourceService;
    private transient ColonyStarterService starterService;
    private transient ColonyCritterHandlingService bugHandlingService;
    private transient ColonyConvoyTransitService convoyTransitService;

    // --- Service Initializer ---
    private void initializeServices() {
        this.statsService = new ColonyStatsService();
        this.spatialService = new ColonySpatialService();
        this.sourceService = new ColonySourceService(spatialService);
        this.pathfindingService = new ColonyPathfindingService(spatialService);
        this.locationService = new ColonyLocationService(spatialService, sourceService, pathfindingService);
        this.labourService = new ColonyLabourService();
        this.populationService = new ColonyPopulationService();
        this.deathService = new ColonyDeathService();
        this.physicsService = new ColonyPhysicsService();
        this.automationService = new ColonyAutomationService(); 
        this.resourceService = new ColonyResourceService();
        this.starterService = ColonyStarterService.shared();
        this.bugHandlingService = new ColonyCritterHandlingService();
        this.convoyTransitService = new ColonyConvoyTransitService();
    }

    // --- Initialization Methods ---
    private void initializeLists() {
        this.antGroups.put(GameConstants.CLASS_EGG, createManagedAntList(null));
        this.antGroups.put(GameConstants.CLASS_LARVA, createManagedAntList(null));
        this.antGroups.put(GameConstants.CLASS_PUPA, createManagedAntList(null));
        this.antGroups.put(GameConstants.CLASS_WORKER, createManagedAntList(null));
        this.antGroups.put(GameConstants.CLASS_SOLDIER, createManagedAntList(null));
        this.antGroups.put(GameConstants.CLASS_MAJOR, createManagedAntList(null));
        this.antGroups.put(GameConstants.CLASS_DRONE, createManagedAntList(null));
        this.antGroups.put(GameConstants.CLASS_PRINCESS, createManagedAntList(null));
        this.antGroups.put(GameConstants.CLASS_QUEEN, createManagedAntList(null));
    }

    private List<Ant> createManagedAntList(List<Ant> source) {
        if (this.isActive) {
            return source == null ? new CopyOnWriteArrayList<>() : new CopyOnWriteArrayList<>(source);
        }
        return source == null ? new ArrayList<>() : new ArrayList<>(source);
    }

    private void syncManagedListsForActiveState() {
        for (Map.Entry<AntClass, List<Ant>> entry : antGroups.entrySet()) {
            List<Ant> existing = entry.getValue();
            if (this.isActive && !(existing instanceof CopyOnWriteArrayList<?>)) {
                entry.setValue(existing == null ? new CopyOnWriteArrayList<>() : new CopyOnWriteArrayList<>(existing));
            } else if (!this.isActive && (existing instanceof CopyOnWriteArrayList<?>)) {
                entry.setValue(new ArrayList<>(existing));
            }
        }
        List<Ant> existingDead = this.deadAnts;
        if (this.isActive && !(existingDead instanceof CopyOnWriteArrayList<?>)) {
            this.deadAnts = existingDead == null ? new CopyOnWriteArrayList<>() : new CopyOnWriteArrayList<>(existingDead);
        } else if (!this.isActive && (existingDead instanceof CopyOnWriteArrayList<?>)) {
            this.deadAnts = new ArrayList<>(existingDead);
        }
        List<Critter> existingCritters = this.critters;
        if (this.isActive && !(existingCritters instanceof CopyOnWriteArrayList<?>)) {
            this.critters = existingCritters == null ? new CopyOnWriteArrayList<>() : new CopyOnWriteArrayList<>(existingCritters);
        } else if (!this.isActive && (existingCritters instanceof CopyOnWriteArrayList<?>)) {
            this.critters = new ArrayList<>(existingCritters);
        }
    }

    private final class SummarizedAntListView extends AbstractList<Ant> {
        private final AntClass antClass;
        private final boolean dead;

        private SummarizedAntListView(AntClass antClass, boolean dead) {
            this.antClass = antClass;
            this.dead = dead;
        }

        private List<Ant> ensureMaterializedList() {
            if (isPopulationSummarized()) {
                materializePopulation();
            }
            return dead ? deadAnts : antGroups.get(antClass);
        }

        @Override
        public int size() {
            ColonyPopulationSummary summary = populationSummary;
            if (summary != null) {
                return dead ? summary.getDeadCount() : summary.getCount(antClass);
            }
            return (dead ? deadAnts : antGroups.get(antClass)).size();
        }

        @Override
        public boolean isEmpty() {
            return size() == 0;
        }

        @Override
        public void clear() {
            ColonyPopulationSummary summary = populationSummary;
            if (summary != null) {
                if (dead) {
                    summary.clearDead();
                } else {
                    summary.clearClass(antClass);
                    invalidateActiveRoleCountCache();
                }
                return;
            }
            (dead ? deadAnts : antGroups.get(antClass)).clear();
        }

        @Override
        public Ant get(int index) {
            return ensureMaterializedList().get(index);
        }

        @Override
        public Ant set(int index, Ant element) {
            return ensureMaterializedList().set(index, element);
        }

        @Override
        public void add(int index, Ant element) {
            ensureMaterializedList().add(index, element);
        }

        @Override
        public boolean add(Ant element) {
            return ensureMaterializedList().add(element);
        }

        @Override
        public boolean addAll(Collection<? extends Ant> c) {
            return ensureMaterializedList().addAll(c);
        }

        @Override
        public boolean addAll(int index, Collection<? extends Ant> c) {
            return ensureMaterializedList().addAll(index, c);
        }

        @Override
        public Ant remove(int index) {
            return ensureMaterializedList().remove(index);
        }

        @Override
        public boolean remove(Object o) {
            return ensureMaterializedList().remove(o);
        }

        @Override
        public boolean removeAll(Collection<?> c) {
            return ensureMaterializedList().removeAll(c);
        }

        @Override
        public boolean retainAll(Collection<?> c) {
            return ensureMaterializedList().retainAll(c);
        }

        @Override
        public boolean removeIf(Predicate<? super Ant> filter) {
            return ensureMaterializedList().removeIf(filter);
        }

        @Override
        public boolean contains(Object o) {
            if (isPopulationSummarized() && size() == 0) {
                return false;
            }
            return ensureMaterializedList().contains(o);
        }

        @Override
        public boolean containsAll(Collection<?> c) {
            return ensureMaterializedList().containsAll(c);
        }

        @Override
        public int indexOf(Object o) {
            return ensureMaterializedList().indexOf(o);
        }

        @Override
        public int lastIndexOf(Object o) {
            return ensureMaterializedList().lastIndexOf(o);
        }

        @Override
        public Iterator<Ant> iterator() {
            if (isPopulationSummarized() && size() == 0) {
                return Collections.emptyIterator();
            }
            return ensureMaterializedList().iterator();
        }

        @Override
        public ListIterator<Ant> listIterator() {
            if (isPopulationSummarized() && size() == 0) {
                return Collections.emptyListIterator();
            }
            return ensureMaterializedList().listIterator();
        }

        @Override
        public ListIterator<Ant> listIterator(int index) {
            if (isPopulationSummarized() && size() == 0 && index == 0) {
                return Collections.emptyListIterator();
            }
            return ensureMaterializedList().listIterator(index);
        }

        @Override
        public List<Ant> subList(int fromIndex, int toIndex) {
            return ensureMaterializedList().subList(fromIndex, toIndex);
        }

        @Override
        public Object[] toArray() {
            if (isPopulationSummarized() && size() == 0) {
                return new Object[0];
            }
            return ensureMaterializedList().toArray();
        }

        @Override
        public <T> T[] toArray(T[] a) {
            return ensureMaterializedList().toArray(a);
        }
    }

    public boolean isPopulationSummarized() {
        return populationSummary != null;
    }

    public ColonyPopulationSummary getPopulationSummary() {
        return populationSummary;
    }

    private void installSummarizedViews() {
        antGroups.put(GameConstants.CLASS_EGG, new SummarizedAntListView(GameConstants.CLASS_EGG, false));
        antGroups.put(GameConstants.CLASS_LARVA, new SummarizedAntListView(GameConstants.CLASS_LARVA, false));
        antGroups.put(GameConstants.CLASS_PUPA, new SummarizedAntListView(GameConstants.CLASS_PUPA, false));
        antGroups.put(GameConstants.CLASS_WORKER, new SummarizedAntListView(GameConstants.CLASS_WORKER, false));
        antGroups.put(GameConstants.CLASS_SOLDIER, new SummarizedAntListView(GameConstants.CLASS_SOLDIER, false));
        antGroups.put(GameConstants.CLASS_MAJOR, new SummarizedAntListView(GameConstants.CLASS_MAJOR, false));
        antGroups.put(GameConstants.CLASS_DRONE, new SummarizedAntListView(GameConstants.CLASS_DRONE, false));
        antGroups.put(GameConstants.CLASS_PRINCESS, new SummarizedAntListView(GameConstants.CLASS_PRINCESS, false));
        antGroups.put(GameConstants.CLASS_QUEEN, new SummarizedAntListView(GameConstants.CLASS_QUEEN, false));
        this.deadAnts = new SummarizedAntListView(GameConstants.CLASS_DEAD, true);
    }

    public boolean summarizePopulationIfEligible() {
        if (isActive || runsFullSimulation() || populationSummary != null) {
            return false;
        }
        List<Trade> convertedTrades = convertActiveTradesToCohortBeforeSummarize();
        ColonyPopulationSummary summary = ColonyPopulationSummary.fromMaterialized(antGroups, deadAnts);
        for (Trade trade : convertedTrades) {
            trade.applyCohortTradeReservationsToSummary(summary);
        }
        this.populationSummary = summary;
        installSummarizedViews();
        invalidateActiveRoleCountCache();
        return true;
    }

    private List<Trade> convertActiveTradesToCohortBeforeSummarize() {
        if (dynasty == null) {
            return Collections.emptyList();
        }
        List<Trade> converted = new ArrayList<>();
        TradeManager primary = dynasty.getTradeService() != null ? dynasty.getTradeService().getTradeManager() : null;
        convertTradesInManagerToCohort(primary, converted);
        World world = dynasty.getOwningWorld();
        TradeManager engineTm = world != null && world.getEngine() != null ? world.getEngine().getTradeManager() : null;
        if (engineTm != null && engineTm != primary) {
            convertTradesInManagerToCohort(engineTm, converted);
        }
        return converted;
    }

    private void convertTradesInManagerToCohort(TradeManager tradeManager, List<Trade> converted) {
        if (tradeManager == null) {
            return;
        }
        for (Trade trade : tradeManager.getActiveTrades()) {
            if (trade != null && trade.isActive() && trade.getOrigin() != null && trade.getOrigin().getColony() == this) {
                if (trade.convertMaterializedEscortsToCohort(this)) {
                    converted.add(trade);
                }
            }
        }
    }

    public synchronized void materializePopulation() {
        ColonyPopulationSummary summary = this.populationSummary;
        if (summary == null) {
            return;
        }
        this.populationSummary = null;
        initializeLists();
        this.deadAnts = this.isActive ? new CopyOnWriteArrayList<>() : new ArrayList<>();
        summary.materializeInto(this, this.antGroups, this.deadAnts);
        bindCohortTradesAfterMaterialization();
        runRoleAssignment(resolveEngine());
        if (this.isActive) {
            if (bugHandlingService != null) {
                bugHandlingService.syncParasiticMiteInfections(this);
            }
            if (this.gameAreaWidth > 1 && this.gameAreaHeight > 1) {
                randomizeAllAntPositions();
            }
        }
        invalidateActiveRoleCountCache();
    }

    private void bindCohortTradesAfterMaterialization() {
        if (dynasty == null) {
            return;
        }
        TradeManager primary = dynasty.getTradeService() != null ? dynasty.getTradeService().getTradeManager() : null;
        bindCohortTradesFromManager(primary);
        World world = dynasty.getOwningWorld();
        TradeManager engineTm = world != null && world.getEngine() != null ? world.getEngine().getTradeManager() : null;
        if (engineTm != null && engineTm != primary) {
            bindCohortTradesFromManager(engineTm);
        }
    }

    private void bindCohortTradesFromManager(TradeManager tradeManager) {
        if (tradeManager == null) {
            return;
        }
        for (Trade trade : tradeManager.getActiveTrades()) {
            if (trade != null && trade.isActive() && trade.getOrigin() != null && trade.getOrigin().getColony() == this) {
                trade.bindCohortEscortsAfterMaterialization(this);
            }
        }
    }

    private static Map<AntRole, Integer> createEmptyRoleCountMap() {
        Map<AntRole, Integer> map = new HashMap<>();
        for (AntRole role : GameConstants.getAntRoles()) {
            map.put(role, 0);
        }
        return map;
    }

    private void initializeAssignedRoles() {
        for (AntRole role : GameConstants.getAntRoles()) {
            peaceAssignedRoleCounts.put(role, 0);
            warAssignedRoleCounts.put(role, 0);
        }
    }

    private boolean usesWarEconomyRoles() {
        Dynasty owner = getDynasty();
        return owner != null && owner.isAtWar();
    }

    private Map<AntRole, Integer> activeAssignedRoleCounts() {
        return usesWarEconomyRoles() ? warAssignedRoleCounts : peaceAssignedRoleCounts;
    }

    private static void applySavedRoleCounts(Map<AntRole, Integer> target, Map<String, Integer> saved) {
        if (saved == null || saved.isEmpty()) {
            return;
        }
        for (Map.Entry<String, Integer> entry : saved.entrySet()) {
            AntRole role = GameConstants.getAntRoleByPersistenceKey(entry.getKey());
            if (role != null && entry.getValue() != null) {
                target.put(role, entry.getValue());
            }
        }
    }

    private static void copyRoleCounts(Map<AntRole, Integer> source, Map<AntRole, Integer> destination) {
        for (AntRole role : GameConstants.getAntRoles()) {
            destination.put(role, source.getOrDefault(role, 0));
        }
    }

    private static Map<Integer, Integer> parseIntKeyMap(Map<String, Integer> saved) {
        Map<Integer, Integer> parsed = new HashMap<>();
        if (saved == null) {
            return parsed;
        }
        for (Map.Entry<String, Integer> entry : saved.entrySet()) {
            if (entry.getKey() != null && entry.getValue() != null) {
                parsed.put(Integer.parseInt(entry.getKey()), entry.getValue());
            }
        }
        return parsed;
    }

    private static boolean hasAnyPositiveCount(Map<String, Integer> counts) {
        if (counts == null || counts.isEmpty()) {
            return false;
        }
        for (Integer value : counts.values()) {
            if (value != null && value > 0) {
                return true;
            }
        }
        return false;
    }

    private void loadAssignedRoleCountsFromSave(Savefile.SavedColony savedColony) {
        applySavedRoleCounts(peaceAssignedRoleCounts, savedColony.assignedRoleCounts);
        if (hasAnyPositiveCount(savedColony.warAssignedRoleCounts)) {
            applySavedRoleCounts(warAssignedRoleCounts, savedColony.warAssignedRoleCounts);
        } else if (savedColony.assignedRoleCounts != null && !savedColony.assignedRoleCounts.isEmpty()) {
            applySavedRoleCounts(warAssignedRoleCounts, savedColony.assignedRoleCounts);
        }
        stripWarEconomyExclusiveFromPeace();
        applySavedRoleDisallowedMods(peaceRoleDisallowedMods, savedColony.roleDisallowedModsFlat);
        if (savedColony.warRoleDisallowedModsFlat != null && !savedColony.warRoleDisallowedModsFlat.isEmpty()) {
            applySavedRoleDisallowedMods(warRoleDisallowedMods, savedColony.warRoleDisallowedModsFlat);
        } else if (savedColony.roleDisallowedModsFlat != null && !savedColony.roleDisallowedModsFlat.isEmpty()) {
            copyPeaceRoleModAllowsToWar();
        }
    }

    private static void applySavedRoleDisallowedMods(Map<AntRole, Set<Integer>> target,
            Map<String, Integer> flat) {
        target.clear();
        Map<AntRole, Set<Integer>> loaded = AntModService.unflattenRoleDisallowedMods(flat);
        for (Map.Entry<AntRole, Set<Integer>> entry : loaded.entrySet()) {
            Set<Integer> cleaned = new HashSet<>(entry.getValue());
            for (AntMod forced : entry.getKey().getForcedAllowedMods()) {
                cleaned.remove(forced.getId());
            }
            if (!cleaned.isEmpty()) {
                target.put(entry.getKey(), cleaned);
            }
        }
    }

    private void stripWarEconomyExclusiveFromPeace() {
        for (AntRole role : GameConstants.getAntRoles()) {
            if (GameConstants.isWarEconomyExclusiveRole(role)) {
                peaceAssignedRoleCounts.put(role, 0);
            }
        }
    }
    
    private void initializeDefaults() {
        this.plants = 0;
        this.mushrooms = 0;
        this.protein = 0;           
        this.water = 0;
        this.syrups = 0;
        this.resins = 0;
        this.minerals = 0;
        this.aphids = 0;
        this.symbioticMites = 0;
        this.dermestids = 0;
        this.parasiteAnts = 0;
        this.parasiticMites = 0;
        this.hatchRateWorker = 100.0f;
        this.hatchRateSoldier = 0.0f;
        this.hatchRateMajor = 0.0f;
        this.hatchRateDrone = 0.0f;
        this.hatchRatePrincess = 0.0f;
        this.modHatchRates = AntModService.defaultModRates();
        this.isActive = false;
        this.autoBuildEnabled = false;
        this.autoTunnelsEnabled = false;
        this.autoLogisticsEnabled = false;
        this.loyalty = GameNumbers.DEFAULT_COLONY_LOYALTY;
    }

    private void initializeBuildings() {
        this.buildings.add(GameUnlocks.ROYAL_CHAMBER_0);
        this.buildings.add(GameUnlocks.EGG_CHAMBER_0);
        this.buildings.add(GameUnlocks.MUSHROOM_CHAMBER_0);
        this.buildings.add(GameUnlocks.PLANT_CHAMBER_0);
        this.buildings.add(GameUnlocks.WATER_RESERVOIR_0);
    }
    
    private void loadBuildings(Savefile.SavedColony savedColony) {
        List<Integer> unlockedBuildingIds = savedColony.unlockedBuildingIds; 
        if (unlockedBuildingIds == null || unlockedBuildingIds.isEmpty()) {
            initializeBuildings();
            return;
        }
        Map<Integer, Building> allBuildings = new HashMap<>();
        for (Building up : GameUnlocks.getBuildings()) {
            allBuildings.put(up.getId(), up);
        }
        for (Integer id : unlockedBuildingIds) {
            Building buildingToUnlock = allBuildings.get(id);
            if (buildingToUnlock != null) {
                this.buildings.add(buildingToUnlock);
            }
        }
    }

    // --- Constructors ---
    public Colony(int id, String name, boolean isPlayer) {
        this.id = id;
        this.name = name;
        this.isPlayer = isPlayer;
        this.rank = GameConstants.RANK_COLONY;
        this.automationEnabled = !isPlayer;
        this.totalDeaths = 0;
        this.age = 0;
        this.daysWithoutQueen = 0;
        this.antGroups = new ConcurrentHashMap<>();
        this.deadAnts = new ArrayList<>(); 
        this.critters = new ArrayList<>();
        this.buildings = new HashSet<>();
        
        initializeLists();
        initializeDefaults();
        initializeBuildings();
        initializeAssignedRoles();
        initializeServices(); 
    }

    public Colony(Savefile.SavedColony savedColony) {
        this.id = savedColony.id;
        this.name = savedColony.name;
        this.isPlayer = savedColony.isPlayer;
        
        this.rank = GameConstants.RANK_COLONY;
        this.antGroups = new ConcurrentHashMap<>();
        this.deadAnts = new ArrayList<>();
        this.critters = new ArrayList<>();
        this.buildings = new HashSet<>();

        initializeLists();
        initializeDefaults(); 
        
        this.isCapital = savedColony.isCapital;
        this.automationEnabled = savedColony.isAutomated;
        this.autoBuildEnabled = savedColony.autoBuildEnabled;
        this.autoTunnelsEnabled = savedColony.autoTunnelsEnabled;
        this.autoLogisticsEnabled = savedColony.autoLogisticsEnabled;
        this.age = savedColony.age;
        this.daysWithoutQueen = savedColony.daysWithoutQueen;
        this.loyalty = GameNumbers.clampColonyLoyalty(savedColony.loyalty);
        this.militaryPower = savedColony.militaryPower;
        this.totalDeaths = savedColony.totalDeaths;

        loadBuildings(savedColony);
        initializeAssignedRoles(); 
        initializeServices(); 
        
        if (this.deathService != null && savedColony.localDeathStatistics != null) {
            this.deathService.loadDeathStatistics(savedColony.localDeathStatistics);
        }
        
        loadAssignedRoleCountsFromSave(savedColony);
        copyDiplomatMissionMaps(
                parseIntKeyMap(savedColony.outgoingColonyDiplomatMissions),
                parseIntKeyMap(savedColony.incomingColonyDiplomatSupport),
                parseIntKeyMap(savedColony.outgoingDynastyDiplomatMissions));
        copySpyMissionMaps(parseIntKeyMap(savedColony.outgoingDynastySpyMissions));
        
        this.hatchRateWorker = savedColony.hatchRateWorker;
        this.hatchRateSoldier = savedColony.hatchRateSoldier;
        this.hatchRateMajor = savedColony.hatchRateMajor;
        this.hatchRateDrone = savedColony.hatchRateDrone;
        this.hatchRatePrincess = savedColony.hatchRatePrincess;
        if (savedColony.modHatchRatesFlat != null && !savedColony.modHatchRatesFlat.isEmpty()) {
            this.modHatchRates = AntModService.unflattenModRates(savedColony.modHatchRatesFlat);
        }

        this.populationSummary = ColonyPopulationSummary.fromSavedColony(savedColony);
        installSummarizedViews();
        this.daysWithoutQueen = 0;

        this.plants = savedColony.plants;
        this.mushrooms = savedColony.mushrooms;
        this.protein = savedColony.protein;
        this.water = savedColony.water;
        this.syrups = savedColony.syrups;
        this.resins = savedColony.resins;
        this.minerals = savedColony.minerals;

        this.aphids = savedColony.aphids;
        this.symbioticMites = savedColony.symbioticMites;
        this.dermestids = savedColony.dermestids;

        this.parasiteAnts = savedColony.parasiteAnts;
        this.parasiticMites = savedColony.parasiticMites;
        this.pheromoneStormMonthsRemaining = savedColony.pheromoneStormMonthsRemaining;
        this.recentlyConqueredMonthsRemaining = savedColony.recentlyConqueredMonthsRemaining;
        this.recentlyIntegratedMonthsRemaining = savedColony.recentlyIntegratedMonthsRemaining;
        if (savedColony.loyaltyModifierRemainingDays != null) {
            loyaltyModifierRemainingDays.putAll(savedColony.loyaltyModifierRemainingDays);
        } else {
            migrateLegacyLoyaltyModifierFields();
        }
        this.creatineDietMonthsRemaining = savedColony.creatineDietMonthsRemaining;
        this.integrationDiplomatsDeployed = savedColony.integrationDiplomatsDeployed;
        this.nativeSpeciesId = savedColony.nativeSpeciesId;
        for (int i = 0; i < this.parasiteAnts; i++) {
            Critter p = new Critter(GameConstants.TYPE_PARASITE_ANT);
            p.setDimension(WorldSpaces.UNDERWORLD);
            this.critters.add(p);
        }

        getBugHandlingService().restorePetCountsFromSave(
                this, savedColony.aphids, savedColony.symbioticMites, savedColony.dermestids);
        getBugHandlingService().applyParasiticMiteCountLite(this, savedColony.parasiticMites);

        loadHuntStateFromSave(savedColony);

        this.totalDeaths = savedColony.totalDeaths;
        
        if (savedColony.savedResourceSources != null && this.locationService != null) {
            List<ResourceType> allTypes = GameConstants.getResources();
            
            for (Savefile.SavedResourceSource s : savedColony.savedResourceSources) {
                ResourceType type = null;
                for (ResourceType rt : allTypes) {
                    if (rt.getId() == s.typeId) {
                        type = rt;
                        break;
                    }
                }
                
                if (type != null) {
                    ResourceSource rs = new ResourceSource(
                        type,
                        s.currentQuantity,
                        s.initialQuantity,
                        s.x,
                        s.y
                    );
                    this.locationService.addSource(this, rs);
                }
            }
        }

        rankUp();
    }
        
    // --- Population Initializer ---
    public void addAnts(AntClass type, int count) {
        if (count <= 0) {
            return;
        }
        if (isPopulationSummarized()) {
            if (type == GameConstants.CLASS_DEAD) {
                populationSummary.addDead(count);
            } else {
                populationSummary.addAnts(type, count, 0, AntModProfile.STANDARD_CODE);
                invalidateActiveRoleCountCache();
            }
            return;
        }
        List<Ant> list = getAntsByClass(type);
        populateAntList(list, count, type);
    }

    private void populateAntList(List<Ant> list, int count, AntClass type) {
        for (int i = 0; i < count; i++) {
            Ant newAnt = new Ant(this, type);
            if (type == GameConstants.CLASS_EGG ||
                type == GameConstants.CLASS_LARVA ||
                type == GameConstants.CLASS_PUPA ||
                type == GameConstants.CLASS_QUEEN) {
                newAnt.setDimension(WorldSpaces.UNDERWORLD);
            } 
            else {
                newAnt.setDimension(WorldSpaces.OVERWORLD); 
            }
            list.add(newAnt);
        }
        if (count > 0) {
            invalidateActiveRoleCountCache();
        }
    }
    
    private void randomizeAllAntPositions() {
        if (physicsService == null) initializeServices(); 
        physicsService.randomizeAllAntPositions(this);
    }
    
    // --- Event Log  ---
    public boolean isPlayerLoggingTarget() {
        return isPlayer || belongsToPlayerDynasty();
    }

    public String getLastLoggedContaminationLevel() {
        return lastLoggedContaminationLevel;
    }

    public void setLastLoggedContaminationLevel(String lastLoggedContaminationLevel) {
        this.lastLoggedContaminationLevel = lastLoggedContaminationLevel;
    }

    public void logEvent(String message) {
        if (message == null || message.isEmpty()) {
            return;
        }
        synchronized (eventLog) {
            while (eventLog.size() >= MAX_EVENT_LOG_SIZE) {
                eventLog.removeFirst();
            }
            eventLog.addLast(message);
        }
        recordHistoryEntry(message);
    }

    public void logHistoryOnly(String message) {
        if (message == null || message.isEmpty()) {
            return;
        }
        recordHistoryEntry(message);
    }

    private void recordHistoryEntry(String message) {
        ColonyEvent parsed = parseColonyEvent(this, message);
        synchronized (recentLogHistory) {
            recentLogHistory.addFirst(parsed);
            while (recentLogHistory.size() > MAX_EVENT_LOG_SIZE) {
                recentLogHistory.removeLast();
            }
        }
    }

    public List<ColonyEvent> getRecentLogHistory() {
        synchronized (recentLogHistory) {
            return new ArrayList<>(recentLogHistory);
        }
    }

    static ColonyEvent parseColonyEvent(Colony colony, String message) {
        String prefix = ColonyLogPrefixes.INFO;
        String body = message != null ? message.trim() : "";
        for (String candidate : KNOWN_LOG_PREFIXES) {
            if (body.startsWith(candidate)) {
                prefix = candidate;
                body = body.substring(candidate.length()).trim();
                break;
            }
        }
        World w = (colony != null && colony.dynasty != null) ? colony.dynasty.getOwningWorld() : null;
        int year = w != null ? w.getYear() : 0;
        int month = w != null ? w.getMonth() : 1;
        int day = w != null ? w.getDay() : 1;
        int hour = w != null ? w.getHour() : 0;
        int cid = colony != null ? colony.id : -1;
        String cname = colony != null && colony.name != null ? colony.name : "";
        return new ColonyEvent(cid, cname, prefix, body, year, month, day, hour);
    }

    public List<String> consumeEvents() {
        List<String> consumed;
        synchronized (eventLog) {
            consumed = new ArrayList<>(eventLog);
            eventLog.clear();
        }
        return consumed;
    }

    public List<String> consumeEventsWithPrefix(String prefix) {
        if (prefix == null || prefix.isEmpty()) {
            return List.of();
        }
        List<String> consumed = new ArrayList<>();
        synchronized (eventLog) {
            Iterator<String> it = eventLog.iterator();
            while (it.hasNext()) {
                String msg = it.next();
                if (msg.startsWith(prefix)) {
                    consumed.add(msg);
                    it.remove();
                }
            }
        }
        return consumed;
    }

    // --- Death Tracking Wrapper ---
    public void recordAntDeath(Ant ant, String cause) {
        if (ant == null) return;
        this.totalDeaths++;
        this.deadAnts.add(ant);
        if (deathService != null) {
            deathService.recordDeath(cause, this);
        }
        if (ant.getAntClass() == GameConstants.CLASS_QUEEN) {
            clampCommanderWarAssignment();
        }
    }

    public void recordAntDeathsBatch(List<Ant> ants, String cause) {
        if (ants == null || ants.isEmpty()) return;
        List<Ant> deadBatch = new ArrayList<>(ants.size());
        boolean queenDied = false;
        for (Ant ant : ants) {
            if (ant == null) continue;
            deadBatch.add(ant);
            if (deathService != null) {
                deathService.recordDeath(cause, this);
            }
            if (ant.getAntClass() == GameConstants.CLASS_QUEEN) {
                queenDied = true;
            }
        }
        if (deadBatch.isEmpty()) return;
        this.totalDeaths += deadBatch.size();
        this.deadAnts.addAll(deadBatch);
        if (queenDied) {
            clampCommanderWarAssignment();
        }
    }

    public void recordSummarizedDeaths(
            int count,
            String cause,
            boolean queenDied,
            boolean princessDied,
            boolean checkTrades) {
        if (count <= 0) {
            return;
        }
        this.totalDeaths += count;
        ColonyPopulationSummary summary = this.populationSummary;
        if (summary != null) {
            summary.addDead(count);
        }
        if (deathService != null) {
            deathService.recordDeaths(cause, count, this);
        }
        invalidateActiveRoleCountCache();
        markRoleAssignmentDirty();
        if (checkTrades) {
            handleConvoyEscortCasualty();
        }
        if (queenDied) {
            clampCommanderWarAssignment();
        }
        if (princessDied && dynasty != null) {
            DynastyDiplomacyService diplo = dynasty.getDiplomacyService();
            if (diplo != null) {
                diplo.reconcileDiplomatDeploymentsAfterCasualty(this, null);
            }
            DynastyIntelligenceService intel = dynasty.getIntelligenceService();
            if (intel != null) {
                intel.reconcileSpyDeploymentsAfterCasualty(this);
            }
        }
    }

    public void handleAntCasualtyAftermath(Ant ant, AntClass formerType, AntRole formerRole, boolean wasOnTrade) {
        markRoleAssignmentDirty();
        if (wasOnTrade) {
            ant.setOnTrade(false);
            handleConvoyEscortCasualty();
        }
        if (dynasty != null && formerType == GameConstants.CLASS_PRINCESS) {
            DynastyDiplomacyService diplo = dynasty.getDiplomacyService();
            if (diplo != null) {
                diplo.reconcileDiplomatDeploymentsAfterCasualty(this, formerRole);
            }
            DynastyIntelligenceService intel = dynasty.getIntelligenceService();
            if (intel != null && (formerRole == null || formerRole == GameConstants.ROLE_SPY)) {
                intel.reconcileSpyDeploymentsAfterCasualty(this);
            }
        }
    }

    private void handleConvoyEscortCasualty() {
        if (dynasty == null) {
            return;
        }
        TradeManager primary = dynasty.getTradeService() != null ? dynasty.getTradeService().getTradeManager() : null;
        reconcileTradeEscortsInManager(primary);
        World world = dynasty.getOwningWorld();
        TradeManager engineTm = world != null && world.getEngine() != null ? world.getEngine().getTradeManager() : null;
        if (engineTm != null && engineTm != primary) {
            reconcileTradeEscortsInManager(engineTm);
        }
    }

    private void reconcileTradeEscortsInManager(TradeManager tradeManager) {
        if (tradeManager == null) {
            return;
        }
        for (Trade trade : tradeManager.getActiveTrades()) {
            if (!trade.isActive() || trade.getOrigin() == null || trade.getOrigin().getColony() != this) {
                continue;
            }
            if (!trade.hasSufficientLiveEscorts()) {
                trade.cancelDueToEscortLoss(tradeManager);
            }
        }
    }

    public List<KnownHuntTarget> getKnownHuntTargets() {
        return knownHuntTargets;
    }

    public List<HuntExpedition> getActiveHuntExpeditions() {
        return java.util.Collections.unmodifiableList(activeHuntExpeditions);
    }

    public HuntExpedition getHuntExpeditionForTarget(int targetId) {
        for (HuntExpedition expedition : activeHuntExpeditions) {
            if (expedition.getTargetId() == targetId) {
                return expedition;
            }
        }
        return null;
    }

    public void addHuntExpedition(HuntExpedition expedition) {
        if (expedition != null) {
            activeHuntExpeditions.add(expedition);
        }
    }

    public void removeHuntExpedition(int targetId) {
        activeHuntExpeditions.removeIf(expedition -> expedition.getTargetId() == targetId);
    }

    public int nextHuntTargetId() {
        return nextHuntTargetId++;
    }

    public int getNextHuntTargetIdSeed() {
        return nextHuntTargetId;
    }

    public void setNextHuntTargetIdSeed(int nextHuntTargetId) {
        this.nextHuntTargetId = Math.max(1, nextHuntTargetId);
    }

    private void loadHuntStateFromSave(Savefile.SavedColony savedColony) {
        knownHuntTargets.clear();
        activeHuntExpeditions.clear();
        HuntCreatureCombatService.clear(this);
        setNextHuntTargetIdSeed(savedColony.nextHuntTargetId);
        if (savedColony.knownHuntTargets != null) {
            for (Savefile.SavedHuntTarget savedTarget : savedColony.knownHuntTargets) {
                if (savedTarget == null) {
                    continue;
                }
                knownHuntTargets.add(new KnownHuntTarget(
                        savedTarget.id,
                        savedTarget.speciesId,
                        savedTarget.overworldX,
                        savedTarget.overworldY,
                        savedTarget.discoveredWorldDay,
                        savedTarget.escapeWorldDay));
            }
        }
        ColonyHuntService.restoreExpeditionsFromSave(this, savedColony);
        activeInvasionDefenses.clear();
        ColonyInvasionService.restoreAlertsFromSave(this, savedColony.invasionAlerts, savedColony.nextInvasionAlertId);
        ColonyInvasionService.restoreDefensesFromSave(this, savedColony);
    }

    public List<com.grimidk.formicempire.classes.entities.invasion.InvasionDefense> getActiveInvasionDefenses() {
        return java.util.Collections.unmodifiableList(activeInvasionDefenses);
    }

    public com.grimidk.formicempire.classes.entities.invasion.InvasionDefense getInvasionDefenseForAlert(int alertId) {
        for (com.grimidk.formicempire.classes.entities.invasion.InvasionDefense defense : activeInvasionDefenses) {
            if (defense.getAlertId() == alertId) {
                return defense;
            }
        }
        return null;
    }

    public void addInvasionDefense(com.grimidk.formicempire.classes.entities.invasion.InvasionDefense defense) {
        if (defense != null) {
            activeInvasionDefenses.add(defense);
        }
    }

    public void removeInvasionDefense(int alertId) {
        activeInvasionDefenses.removeIf(defense -> defense.getAlertId() == alertId);
    }

    public void clearInvasionDefenses() {
        activeInvasionDefenses.clear();
    }

    public List<InvasionAlert> getInvasionAlerts() {
        return invasionAlerts;
    }

    public int nextInvasionAlertId() {
        return nextInvasionAlertId++;
    }

    public int getNextInvasionAlertIdSeed() {
        return nextInvasionAlertId;
    }

    public void setNextInvasionAlertIdSeed(int nextInvasionAlertId) {
        this.nextInvasionAlertId = Math.max(1, nextInvasionAlertId);
    }

    // --- Getters/Setters ---
    public int getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public boolean isCapital() { return isCapital; }
    public void setCapital(boolean isCapital) { this.isCapital = isCapital; }

    private boolean isDynastyCapital() {
        if (dynasty != null) {
            Colony capitalColony = dynasty.getCapital();
            return capitalColony != null && capitalColony == this;
        }
        return isCapital;
    }
    public int getAge() { return age; }
    public void setAge(int age) { this.age = age; }
    public int getDaysWithoutQueen() { return daysWithoutQueen; }
    public void setDaysWithoutQueen(int days) { this.daysWithoutQueen = days; }

    public int getLoyalty() { return loyalty; }

    public int getMilitaryPower() { return militaryPower; }

    public void setMilitaryPower(int militaryPower) {
        this.militaryPower = Math.max(0, militaryPower);
    }

    public int getActiveMilitaryPower() {
        return activeMilitaryPower;
    }

    public void setActiveMilitaryPower(int activeMilitaryPower) {
        this.activeMilitaryPower = Math.max(0, activeMilitaryPower);
    }

    public int getReserveMilitaryPower() {
        return reserveMilitaryPower;
    }

    public void setReserveMilitaryPower(int reserveMilitaryPower) {
        this.reserveMilitaryPower = Math.max(0, reserveMilitaryPower);
    }

    public void setLoyalty(int loyalty) {
        this.loyalty = GameNumbers.clampColonyLoyalty(loyalty);
    }

    public int getLoyaltyModifierBonus(TradeManager tradeManager, World world) {
        int bonus = 0;
        if (tradeManager != null && world != null && participatesInActiveTrade(tradeManager, world)) {
            bonus += GameConstants.LOYALTY_MODIFIER_TRADE.getLoyaltyDelta();
        }
        if (world != null && dynasty != null && hasCompleteTunnel(world)) {
            bonus += GameConstants.LOYALTY_MODIFIER_TUNNEL.getLoyaltyDelta();
        }
        if (isDynastyCapital()) {
            bonus += GameConstants.LOYALTY_MODIFIER_CAPITAL.getLoyaltyDelta();
        }
        for (Map.Entry<String, Integer> entry : loyaltyModifierRemainingDays.entrySet()) {
            ColonyLoyaltyModifier modifier = GameConstants.getColonyLoyaltyModifierByKey(entry.getKey());
            if (modifier != null) {
                bonus += modifier.getLoyaltyDelta();
            }
        }
        bonus += getMilitaryLoyaltyAdjustment();
        bonus += getDistanceFromCapitalLoyaltyAdjustment(world);
        return bonus;
    }

    private int getDistanceFromCapitalLoyaltyAdjustment(World world) {
        if (isDynastyCapital() || dynasty == null || world == null) {
            return 0;
        }
        if (dynasty.hasUpgrade(GameUnlocks.ASSIMILATED_SUPERCOLONY)) {
            return 0;
        }
        Colony capital = dynasty.getCapital();
        if (capital == null || capital == this) {
            return 0;
        }
        int tiles = world.colonyHexDistance(this, capital);
        return GameNumbers.getCapitalDistanceLoyaltyPenalty(tiles);
    }

    public int getCapitalHexDistance(World world) {
        if (isDynastyCapital() || dynasty == null || world == null) {
            return 0;
        }
        Colony capital = dynasty.getCapital();
        if (capital == null || capital == this) {
            return -1;
        }
        return world.colonyHexDistance(this, capital);
    }

    private int getMilitaryLoyaltyAdjustment() {
        if (isDynastyCapital() || dynasty == null) {
            return 0;
        }
        Colony capital = dynasty.getCapital();
        if (capital == null || capital == this) {
            return 0;
        }
        return ColonyMilitaryService.getMilitaryLoyaltyAdjustment(
                getMilitaryPower(), capital.getMilitaryPower(), isDynastyCapital());
    }

    public int getEffectiveLoyalty(TradeManager tradeManager, World world) {
        return GameNumbers.clampColonyLoyalty(
                loyalty + getLoyaltyModifierBonus(tradeManager, world) + getDiplomatLoyaltyBonus());
    }

    public int getDiplomatLoyaltyBonus() {
        if (dynasty == null || incomingColonyDiplomatSupport.isEmpty()) {
            return 0;
        }
        DynastyDiplomacyService diplo = dynasty.getDiplomacyService();
        if (diplo == null) {
            return 0;
        }
        int gainPer = diplo.getDiplomatStabilityGainPerAnt();
        int diplomats = incomingColonyDiplomatSupport.values().stream().mapToInt(Integer::intValue).sum();
        return diplomats * gainPer;
    }

    public String buildLoyaltyModifierTooltip(TradeManager tradeManager, World world) {
        StringBuilder sb = new StringBuilder("<html>");
        sb.append(LanguageStrings.get(LanguageStrings.LOYALTY_TOOLTIP_BASE))
                .append(": ")
                .append(loyalty)
                .append("<br>");

        if (isDynastyCapital()) {
            appendLoyaltyModifierLine(sb, GameConstants.LOYALTY_MODIFIER_CAPITAL);
        }
        if (tradeManager != null && world != null && participatesInActiveTrade(tradeManager, world)) {
            appendLoyaltyModifierLine(sb, GameConstants.LOYALTY_MODIFIER_TRADE);
        }
        if (world != null && dynasty != null && hasCompleteTunnel(world)) {
            appendLoyaltyModifierLine(sb, GameConstants.LOYALTY_MODIFIER_TUNNEL);
        }
        for (Map.Entry<String, Integer> entry : loyaltyModifierRemainingDays.entrySet()) {
            ColonyLoyaltyModifier modifier = GameConstants.getColonyLoyaltyModifierByKey(entry.getKey());
            if (modifier != null) {
                appendLoyaltyModifierLine(sb, modifier);
            }
        }
        int militaryAdj = getMilitaryLoyaltyAdjustment();
        if (militaryAdj != 0) {
            sb.append(LanguageStrings.format(
                    LanguageStrings.LOYALTY_MODIFIER_LINE,
                    LanguageStrings.get(LanguageStrings.LOYALTY_MODIFIER_MILITARY_VS_CAPITAL),
                    LanguageStrings.formatSigned(militaryAdj))).append("<br>");
        }
        int distanceAdj = getDistanceFromCapitalLoyaltyAdjustment(world);
        if (distanceAdj != 0) {
            int tiles = getCapitalHexDistance(world);
            sb.append(LanguageStrings.format(
                    LanguageStrings.LOYALTY_MODIFIER_DISTANCE_LINE,
                    LanguageStrings.get(LanguageStrings.LOYALTY_MODIFIER_DISTANCE_FROM_CAPITAL),
                    tiles,
                    LanguageStrings.formatSigned(distanceAdj))).append("<br>");
        }
        int diplomatAdj = getDiplomatLoyaltyBonus();
        if (diplomatAdj != 0) {
            sb.append(LanguageStrings.format(
                    LanguageStrings.LOYALTY_MODIFIER_LINE,
                    LanguageStrings.get(LanguageStrings.LOYALTY_MODIFIER_DIPLOMAT_MISSION),
                    LanguageStrings.formatSigned(diplomatAdj))).append("<br>");
        }

        sb.append(LanguageStrings.get(LanguageStrings.LOYALTY_TOOLTIP_EFFECTIVE))
                .append(": ")
                .append(LanguageStrings.formatNumber(getEffectiveLoyalty(tradeManager, world)));
        sb.append("</html>");
        return sb.toString();
    }

    private static void appendLoyaltyModifierLine(StringBuilder sb, ColonyLoyaltyModifier modifier) {
        sb.append(LanguageStrings.format(
                LanguageStrings.LOYALTY_MODIFIER_LINE,
                modifier.getName(),
                LanguageStrings.formatSigned(modifier.getLoyaltyDelta()))).append("<br>");
    }

    public boolean participatesInActiveTrade(TradeManager tradeManager, World world) {
        if (tradeManager == null || world == null) {
            return false;
        }
        Hex colonyHex = world.getHexOfColony(this);
        if (colonyHex == null) {
            return false;
        }
        for (Trade trade : tradeManager.getActiveTrades()) {
            if (!trade.isActive()) {
                continue;
            }
            Hex originHex = trade.getOrigin();
            Hex destinationHex = trade.getDestination();
            if (originHex == colonyHex || destinationHex == colonyHex) {
                return true;
            }
        }
        return false;
    }

    public boolean hasCompleteTunnel(World world) {
        if (dynasty == null || world == null) {
            return false;
        }
        Hex colonyHex = world.getHexOfColony(this);
        if (colonyHex == null) {
            return false;
        }
        for (Tunnel tunnel : dynasty.getTunnels()) {
            if (tunnel.isComplete() && (tunnel.getHexA() == colonyHex || tunnel.getHexB() == colonyHex)) {
                return true;
            }
        }
        return false;
    }
    
    public Dynasty getDynasty() { return dynasty; }
    public void setDynasty(Dynasty dynasty) { 
        this.dynasty = dynasty; 
        if (dynasty != null) {
            this.isPlayer = dynasty.isPlayer();
            if (!dynasty.getColonies().contains(this)) {
                dynasty.addColony(this); 
            }
            refreshAntStats();
        }
    }

    public AntSpecies getSpecies() {
        if (nativeSpeciesId > 0) {
            AntSpecies nativeSpecies = GameConstants.getSpeciesById(nativeSpeciesId);
            if (nativeSpecies != null) {
                return nativeSpecies;
            }
        }
        return dynasty != null ? dynasty.getSpecies() : GameConstants.SPECIES_OMNI;
    }

    public void setSpecies(AntSpecies species) {
        if (dynasty != null) {
            dynasty.setSpecies(species);
        }
    }

    public SpeciesDiet getDiet() {
        if (dynasty != null) {
            return dynasty.getDiet();
        }
        AntSpecies s = getSpecies();
        return s != null && s.getDiet() != null ? s.getDiet() : GameConstants.DIET_FUNGIVOROUS;
    }

    public boolean isCarnivorous() {
        return getDiet() == GameConstants.DIET_CARNIVOROUS;
    }

    public boolean isFungivorous() {
        return getDiet() == GameConstants.DIET_FUNGIVOROUS;
    }

    public boolean isOmnivorous() {
        return getDiet() == GameConstants.DIET_OMNIVOROUS;
    }

    public boolean canEatFungi() {
        SpeciesDiet diet = getDiet();
        return diet == GameConstants.DIET_FUNGIVOROUS || diet == GameConstants.DIET_OMNIVOROUS;
    }

    public boolean canEatMeat() {
        SpeciesDiet diet = getDiet();
        return diet == GameConstants.DIET_CARNIVOROUS || diet == GameConstants.DIET_OMNIVOROUS;
    }

    public int getNativeSpeciesId() {
        return nativeSpeciesId;
    }

    public void setNativeSpeciesId(int nativeSpeciesId) {
        this.nativeSpeciesId = Math.max(0, nativeSpeciesId);
    }

    public int getIntegrationDiplomatsDeployed() {
        return integrationDiplomatsDeployed;
    }

    public void setIntegrationDiplomatsDeployed(int integrationDiplomatsDeployed) {
        this.integrationDiplomatsDeployed = Math.max(0, integrationDiplomatsDeployed);
    }
    
    public int getResearchPoints() { 
        return dynasty != null ? dynasty.getResearchPoints() : 0; 
    }
    public void setResearchPoints(int points) { 
        if (dynasty != null) dynasty.setResearchPoints(points); 
    }
    public void addResearchPoints(int amount) {
        if (dynasty != null) dynasty.addResearchPoints(amount);
    }
    
    public boolean hasUpgrade(Upgrade upgrade) {
        return dynasty != null && dynasty.hasUpgrade(upgrade);
    }
    public void unlockUpgrade(Upgrade upgrade) {
        if (dynasty != null) {
            dynasty.unlockUpgrade(upgrade);
        }
    }
    public Set<Upgrade> getUnlockedUpgrades() {
        return dynasty != null ? dynasty.getUnlockedUpgrades() : new HashSet<>();
    }
    
    public boolean isPlayer() { return isPlayer; }
    public void setIsPlayer(boolean isPlayer) { this.isPlayer = isPlayer; }

    public boolean belongsToPlayerDynasty() {
        return dynasty != null && dynasty.isPlayer();
    }

    public Rank getRank() { return rank; }
    public void setRank(Rank rank) { this.rank = rank; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean isActive) {
        if (this.isActive != isActive) {
            this.isActive = isActive;
            if (isActive) {
                materializePopulation();
                syncManagedListsForActiveState();
            } else {
                syncManagedListsForActiveState();
                if (dynasty != null && dynasty.getOwningWorld() != null) {
                    summarizePopulationIfEligible();
                }
            }
        }
    }

    public boolean runsFullSimulation() {
        return isActive && isPlayer;
    }

    public boolean isAutomationEnabled() { return automationEnabled; }
    public void setAutomationEnabled(boolean automationEnabled) { this.automationEnabled = automationEnabled; }
    public boolean isAutoBuildEnabled() { return autoBuildEnabled; }
    public void setAutoBuildEnabled(boolean autoBuildEnabled) { this.autoBuildEnabled = autoBuildEnabled; }
    public boolean isAutoTunnelsEnabled() { return autoTunnelsEnabled; }
    public void setAutoTunnelsEnabled(boolean autoTunnelsEnabled) { this.autoTunnelsEnabled = autoTunnelsEnabled; }
    public boolean isAutoLogisticsEnabled() { return autoLogisticsEnabled; }
    public void setAutoLogisticsEnabled(boolean autoLogisticsEnabled) { this.autoLogisticsEnabled = autoLogisticsEnabled; }

    public int getDeployedDiplomatCount() {
        int total = 0;
        for (int count : outgoingColonyDiplomatMissions.values()) {
            total += count;
        }
        for (int count : outgoingDynastyDiplomatMissions.values()) {
            total += count;
        }
        total += integrationDiplomatsDeployed;
        return total;
    }

    public Map<Integer, Integer> getOutgoingColonyDiplomatMissions() {
        return outgoingColonyDiplomatMissions;
    }

    public Map<Integer, Integer> getIncomingColonyDiplomatSupport() {
        return incomingColonyDiplomatSupport;
    }

    public Map<Integer, Integer> getOutgoingDynastyDiplomatMissions() {
        return outgoingDynastyDiplomatMissions;
    }

    public int getDeployedSpyCount() {
        int total = 0;
        for (int count : outgoingDynastySpyMissions.values()) {
            total += count;
        }
        return total;
    }

    public Map<Integer, Integer> getOutgoingDynastySpyMissions() {
        return outgoingDynastySpyMissions;
    }

    public void copySpyMissionMaps(Map<Integer, Integer> outgoingDynasty) {
        outgoingDynastySpyMissions.clear();
        if (outgoingDynasty != null) {
            outgoingDynastySpyMissions.putAll(outgoingDynasty);
        }
    }

    public void copyDiplomatMissionMaps(
            Map<Integer, Integer> outgoingColony,
            Map<Integer, Integer> incomingColony,
            Map<Integer, Integer> outgoingDynasty) {
        outgoingColonyDiplomatMissions.clear();
        incomingColonyDiplomatSupport.clear();
        outgoingDynastyDiplomatMissions.clear();
        if (outgoingColony != null) {
            outgoingColonyDiplomatMissions.putAll(outgoingColony);
        }
        if (incomingColony != null) {
            incomingColonyDiplomatSupport.putAll(incomingColony);
        }
        if (outgoingDynasty != null) {
            outgoingDynastyDiplomatMissions.putAll(outgoingDynasty);
        }
    }

    public Map<AntClass, List<Ant>> getAntGroups() { return antGroups; }

    public List<Ant> getAntsByClass(AntClass type) {
        if (type == GameConstants.CLASS_DEAD) {
            return deadAnts;
        }
        List<Ant> list = antGroups.get(type);
        if (list != null) {
            return list;
        }
        return Collections.emptyList();
    }
    public List<Ant> getEggs() { return antGroups.get(GameConstants.CLASS_EGG); }
    public void setEggs(List<Ant> eggs) {
        materializePopulation();
        antGroups.put(GameConstants.CLASS_EGG, createManagedAntList(eggs));
        invalidateActiveRoleCountCache();
    }
    public List<Ant> getLarvae() { return antGroups.get(GameConstants.CLASS_LARVA); }
    public void setLarvae(List<Ant> larvae) {
        materializePopulation();
        antGroups.put(GameConstants.CLASS_LARVA, createManagedAntList(larvae));
        invalidateActiveRoleCountCache();
    }
    public List<Ant> getPupae() { return antGroups.get(GameConstants.CLASS_PUPA); }
    public void setPupae(List<Ant> pupae) {
        materializePopulation();
        antGroups.put(GameConstants.CLASS_PUPA, createManagedAntList(pupae));
        invalidateActiveRoleCountCache();
    }
    public List<Ant> getWorkers() { return antGroups.get(GameConstants.CLASS_WORKER); }
    public void setWorkers(List<Ant> workers) {
        materializePopulation();
        antGroups.put(GameConstants.CLASS_WORKER, createManagedAntList(workers));
        invalidateActiveRoleCountCache();
    }
    public List<Ant> getSoldiers() { return antGroups.get(GameConstants.CLASS_SOLDIER); }
    public void setSoldiers(List<Ant> soldiers) {
        materializePopulation();
        antGroups.put(GameConstants.CLASS_SOLDIER, createManagedAntList(soldiers));
        invalidateActiveRoleCountCache();
    }
    public List<Ant> getMajors() { return antGroups.get(GameConstants.CLASS_MAJOR); }
    public void setMajors(List<Ant> majors) {
        materializePopulation();
        antGroups.put(GameConstants.CLASS_MAJOR, createManagedAntList(majors));
        invalidateActiveRoleCountCache();
    }
    public List<Ant> getDrones() { return antGroups.get(GameConstants.CLASS_DRONE); }
    public void setDrones(List<Ant> drones) {
        materializePopulation();
        antGroups.put(GameConstants.CLASS_DRONE, createManagedAntList(drones));
        invalidateActiveRoleCountCache();
    }
    public List<Ant> getPrincesses() { return antGroups.get(GameConstants.CLASS_PRINCESS); }
    public void setPrincesses(List<Ant> princesses) {
        materializePopulation();
        antGroups.put(GameConstants.CLASS_PRINCESS, createManagedAntList(princesses));
        invalidateActiveRoleCountCache();
    }
    public List<Ant> getQueens() { return antGroups.get(GameConstants.CLASS_QUEEN); }
    public void setQueens(List<Ant> queens) {
        materializePopulation();
        antGroups.put(GameConstants.CLASS_QUEEN, createManagedAntList(queens));
        invalidateActiveRoleCountCache();
    }
    public List<Ant> getDeadAnts() { return deadAnts; }
    public void setDeadAnts(List<Ant> deadAnts) {
        if (deadAnts == null || deadAnts.isEmpty()) {
            this.deadAnts.clear();
            return;
        }
        materializePopulation();
        this.deadAnts.clear();
        this.deadAnts.addAll(deadAnts);
    }

    public int getCasteCount(AntClass type) {
        if (type == GameConstants.CLASS_DEAD) {
            return getDeadAntCount();
        }
        ColonyPopulationSummary summary = this.populationSummary;
        if (summary != null) {
            return summary.getCount(type);
        }
        List<Ant> list = antGroups.get(type);
        return list != null ? list.size() : 0;
    }

    public int getDeadAntCount() {
        ColonyPopulationSummary summary = this.populationSummary;
        if (summary != null) {
            return summary.getDeadCount();
        }
        return deadAnts != null ? deadAnts.size() : 0;
    }

    public Map<String, Integer> exportModCountsForSave(AntClass type) {
        ColonyPopulationSummary summary = this.populationSummary;
        if (summary != null) {
            return summary.exportModCountsForSave(type);
        }
        return AntModService.aggregateModCounts(getAntsByClass(type));
    }

    public Map<String, Integer> exportAgeCountsForSave(AntClass type) {
        ColonyPopulationSummary summary = this.populationSummary;
        if (summary != null) {
            return summary.exportAgeCountsForSave(type);
        }
        return ColonyPopulationService.aggregateAgeCounts(getAntsByClass(type));
    }
    
    public List<Critter> getCritters() { return critters; }
    
    public int getAntTotal() {
        ColonyPopulationSummary summary = this.populationSummary;
        if (summary != null) {
            return summary.getTotalLiving();
        }
        int total = 0;
        for (List<Ant> list : antGroups.values()) {
            if (list != null) {
                total += list.size();
            }
        }
        return total;
    }

    public boolean hasBuilding(Building building) { return this.buildings.contains(building); }
    public int getBuildingsVersion() { return this.buildingsVersion; }
    public void unlockBuilding(Building building) {
        if (this.buildings.add(building)) {
            this.buildingsVersion++;
        }
        GlossaryDiscoveryService glossary = resolveGlossary();
        if (glossary != null && building != null) {
            glossary.discover(GlossaryDiscoveryService.Category.BUILDING, building.getId());
        }
        invalidateAffordableAlertCache();
    }

    private GlossaryDiscoveryService resolveGlossary() {
        if (!isPlayerLoggingTarget() || dynasty == null || dynasty.getOwningWorld() == null
                || dynasty.getOwningWorld().getEngine() == null) {
            return null;
        }
        return dynasty.getOwningWorld().getEngine().getGlossaryDiscoveryService();
    }
    public Set<Building> getUnlockedBuildings() { return this.buildings; }

    public List<Building> downgradeEligibleBuildings(int maxRooms) {
        List<Building> downgraded = new ArrayList<>();
        if (maxRooms <= 0 || buildings.isEmpty()) {
            return downgraded;
        }
        List<Building> candidates = new ArrayList<>();
        for (Building b : buildings) {
            if (b == null || b.getRequirement() == null) {
                continue;
            }
            if (b.getTierIndex() < 1 || b.getTierIndex() >= 3) {
                continue;
            }
            boolean hasChildUnlocked = false;
            for (Building other : buildings) {
                if (other != b && other.getRequirement() == b) {
                    hasChildUnlocked = true;
                    break;
                }
            }
            if (!hasChildUnlocked) {
                candidates.add(b);
            }
        }
        if (candidates.isEmpty()) {
            return downgraded;
        }
        Collections.shuffle(candidates, new java.util.Random(GameRandom.nextInt(Integer.MAX_VALUE)));
        int toDamage = Math.min(maxRooms, candidates.size());
        for (int i = 0; i < toDamage; i++) {
            Building target = candidates.get(i);
            if (this.buildings.remove(target)) {
                downgraded.add(target);
            }
        }
        if (!downgraded.isEmpty()) {
            this.buildingsVersion++;
            invalidateAffordableAlertCache();
        }
        return downgraded;
    }
    public Building getCurrentBuildingProject() { return currentBuildingProject; }
    public void setCurrentBuildingProject(Building b) {
        this.currentBuildingProject = b;
        invalidateAffordableAlertCache();
    }
    public Tunnel getCurrentTunnelProject() { return currentTunnelProject; }
    public void setCurrentTunnelProject(Tunnel t) { this.currentTunnelProject = t; }
    public Bridge getCurrentBridgeProject() { return currentBridgeProject; }
    public void setCurrentBridgeProject(Bridge b) { this.currentBridgeProject = b; }
    public double getBuildingProgressHours() { return buildingProgressHours; }
    public void setBuildingProgressHours(double d) { this.buildingProgressHours = d; }

    public boolean startBuildingProject(Building building) {
        if (building == null || currentBuildingProject != null) return false;
        Engine eng = (getDynasty() != null && getDynasty().getOwningWorld() != null)
                ? getDynasty().getOwningWorld().getEngine()
                : null;
        boolean instant = eng != null && eng.isInstantBuildings();
        if (!instant && !building.isAvailableFor(getDynasty())) return false;
        if (!GameUnlocks.meetsBuildingUnlockRequirement(this, building)) return false;
        if (building.getRequirement() != null && !hasBuilding(building.getRequirement())) return false;
        if (!instant) {
            if (getMinerals() < building.getMineralCost()
                    || getResins() < building.getResinCost()
                    || getPlants() < building.getPlantCost()) {
                return false;
            }
            resourceService.consumeResource(this, GameConstants.RESOURCE_ROCK, building.getMineralCost());
            resourceService.consumeResource(this, GameConstants.RESOURCE_RESIN, building.getResinCost());
            resourceService.consumeResource(this, GameConstants.RESOURCE_PLANT, building.getPlantCost());
            setCurrentBuildingProject(building);
            this.buildingProgressHours = 0.0;
            if (isPlayer()) {
                SfxService.play(SoundEffects.BUILDING);
            }
            return true;
        }
        unlockBuilding(building);
        if (isPlayer()) {
            SfxService.play(SoundEffects.BUILDING_END);
        }
        if (eng != null) {
            eng.applySandboxTaintToActiveWorld();
        }
        return true;
    }
    
    // --- Resource Getters/Setters ---
    public int getPlants() { return (int) plants; }
    public int getMushrooms() { return (int) mushrooms; }
    public int getProtein() { return (int) protein; }
    public int getWater() { return (int) water; }
    public int getSyrups() { return (int) syrups; }
    public int getResins() { return (int) resins; }
    public int getMinerals() { return (int) minerals; }

    public double getPlantsPrecise() { return plants; }
    public double getMushroomsPrecise() { return mushrooms; }
    public double getProteinPrecise() { return protein; }
    public double getWaterPrecise() { return water; }
    public double getSyrupsPrecise() { return syrups; }
    public double getResinsPrecise() { return resins; }
    public double getMineralsPrecise() { return minerals; }
    
    public void setPlants(double plants) { 
        this.plants = Math.max(0, plants);
        invalidateAffordableAlertCache();
    }
    public void setMushrooms(double mushrooms) { 
        this.mushrooms = Math.max(0, mushrooms); 
    }
    public void setProtein(double protein) { 
        this.protein = Math.max(0, protein); 
    }
    public void setWater(double water) { 
        this.water = Math.max(0, water); 
    }
    public void setSyrups(double syrups) { 
        this.syrups = Math.max(0, syrups); 
    }
    public void setResins(double resins) {
        this.resins = Math.max(0, resins);
        invalidateAffordableAlertCache();
    }
    public void setMinerals(double minerals) {
        this.minerals = Math.max(0, minerals);
        invalidateAffordableAlertCache();
    }

    public int getAphids() { return aphids; }
    public void setAphids(int count) {
        getBugHandlingService().setCount(this, GameConstants.TYPE_APHID, count);
    }

    public int getSymbioticMites() { return symbioticMites; }
    public void setSymbioticMites(int count) {
        getBugHandlingService().setCount(this, GameConstants.TYPE_SYMBIOTIC_MITE, count);
    }

    public int getDermestids() { return dermestids; }
    public void setDermestids(int count) {
        getBugHandlingService().setCount(this, GameConstants.TYPE_DERMESTID, count);
    }

    public void applyPetBugCount(Species type, int count) {
        if (type == GameConstants.TYPE_APHID) {
            this.aphids = count;
        } else if (type == GameConstants.TYPE_SYMBIOTIC_MITE) {
            this.symbioticMites = count;
        } else if (type == GameConstants.TYPE_DERMESTID) {
            this.dermestids = count;
        }
    }

    public void applyParasiteAntCount(int count) {
        this.parasiteAnts = count;
    }

    public ColonyCritterHandlingService getBugHandlingService() {
        return bugHandlingService;
    }

    public ColonyConvoyTransitService getConvoyTransitService() {
        return convoyTransitService;
    }

    public int getParasiteAnts() { return parasiteAnts; }
    public void setParasiteAnts(int count) {
        getBugHandlingService().setParasiteAntCount(this, count);
    }

    public int getParasiticMites() { return parasiticMites; }

    public void setParasiticMites(int count) {
        getBugHandlingService().setParasiticMiteCount(this, count);
    }

    public void applyParasiticMiteCount(int count) {
        this.parasiticMites = Math.max(0, count);
    }

    public int getParasiticMiteSlowedAntCount() {
        return getBugHandlingService().getParasiticMiteSlowedAntCount(this);
    }

    public String getParasiteAntCountDisplay(boolean fuzzEnabled) {
        if (!hasUpgrade(GameUnlocks.ROLE_POLICE)) {
            return "???";
        }
        int actual = getParasiteAnts();
        
        if (!fuzzEnabled) {
            return String.valueOf(actual);
        }

        if (actual == 0) return "~0";
        
        double fuzz = GameRandom.nextDouble() * 0.2; 
        boolean up = GameRandom.nextDouble() > 0.5;
        
        int display = actual;
        if (up) display += (int)(actual * fuzz);
        else display -= (int)(actual * fuzz);
        
        if (display < 0) display = 0;
        
        return "~" + display;
    }

    public void setGameAreaDimensions(int width, int height) {
        boolean firstTimeUpdate = (this.gameAreaWidth == 1 && this.gameAreaHeight == 1 && width > 1 && height > 1);
        this.gameAreaWidth = width;
        this.gameAreaHeight = height;
        if (firstTimeUpdate) {
            randomizeAllAntPositions();
        }
    }
    public int getGameAreaWidth() { return this.gameAreaWidth; }
    public int getGameAreaHeight() { return this.gameAreaHeight; }

    public int getAssignedRoleCount(AntRole role) {
        return activeAssignedRoleCounts().getOrDefault(role, 0);
    }

    public void setAssignedRoleCount(AntRole role, int count) {
        if (count >= 0) {
            int previous = activeAssignedRoleCounts().getOrDefault(role, 0);
            if (previous != count) {
                activeAssignedRoleCounts().put(role, count);
                markRoleAssignmentDirty();
                reconcileDiplomatDeploymentsIfNeeded(role, previous, count, true);
            }
        }
    }

    private void reconcileDiplomatDeploymentsIfNeeded(AntRole role, int previous, int next, boolean activeEconomy) {
        if (!activeEconomy || dynasty == null || next >= previous) {
            return;
        }
        if (role == GameConstants.ROLE_DIPLOMAT) {
            DynastyDiplomacyService diplo = dynasty.getDiplomacyService();
            if (diplo != null) {
                diplo.reconcileDiplomatDeployments(this, next);
            }
        } else if (role == GameConstants.ROLE_SPY) {
            DynastyIntelligenceService intel = dynasty.getIntelligenceService();
            if (intel != null) {
                intel.reconcileSpyDeployments(this, next);
            }
        }
    }

    public Map<AntRole, Integer> getAssignedRoleCounts() {
        return activeAssignedRoleCounts();
    }

    public int getPeaceAssignedRoleCount(AntRole role) {
        return peaceAssignedRoleCounts.getOrDefault(role, 0);
    }

    public void setPeaceAssignedRoleCount(AntRole role, int count) {
        if (GameConstants.isWarEconomyExclusiveRole(role)) {
            count = 0;
        }
        if (count >= 0) {
            int previous = peaceAssignedRoleCounts.getOrDefault(role, 0);
            if (previous != count) {
                peaceAssignedRoleCounts.put(role, count);
                markRoleAssignmentDirty();
                reconcileDiplomatDeploymentsIfNeeded(role, previous, count, !usesWarEconomyRoles());
            }
        }
    }

    public Map<AntRole, Integer> getPeaceAssignedRoleCounts() {
        return peaceAssignedRoleCounts;
    }

    public int getWarAssignedRoleCount(AntRole role) {
        return warAssignedRoleCounts.getOrDefault(role, 0);
    }

    public void setWarAssignedRoleCount(AntRole role, int count) {
        if (count < 0) {
            return;
        }
        if (role == GameConstants.ROLE_COMMANDER) {
            count = Math.min(count, getMaxAssignableCommanders());
        }
        int previous = warAssignedRoleCounts.getOrDefault(role, 0);
        if (previous != count) {
            warAssignedRoleCounts.put(role, count);
            markRoleAssignmentDirty();
            reconcileDiplomatDeploymentsIfNeeded(role, previous, count, usesWarEconomyRoles());
        }
    }

    public int getMaxAssignableCommanders() {
        int livingQueens;
        ColonyPopulationSummary summary = this.populationSummary;
        if (summary != null) {
            livingQueens = summary.getCount(GameConstants.CLASS_QUEEN);
        } else {
            livingQueens = 0;
            if (getQueens() != null) {
                for (Ant queen : getQueens()) {
                    if (queen != null && queen.isAlive()) {
                        livingQueens++;
                    }
                }
            }
        }
        if (livingQueens < GameNumbers.TRIGGER_COMMANDER_MIN_QUEENS_IN_COLONY) {
            return 0;
        }
        return GameNumbers.COMMANDER_MAX_PER_COLONY;
    }

    public void clampCommanderWarAssignment() {
        int max = getMaxAssignableCommanders();
        int current = getWarAssignedRoleCount(GameConstants.ROLE_COMMANDER);
        if (current > max) {
            setWarAssignedRoleCount(GameConstants.ROLE_COMMANDER, max);
        }
    }

    public Map<AntRole, Integer> getWarAssignedRoleCounts() {
        return warAssignedRoleCounts;
    }

    public void copyPeaceRolesToWar() {
        for (AntRole role : GameConstants.getAntRoles()) {
            if (GameConstants.isWarEconomyExclusiveRole(role)) {
                continue;
            }
            warAssignedRoleCounts.put(role, peaceAssignedRoleCounts.getOrDefault(role, 0));
        }
        copyPeaceRoleModAllowsToWar();
        markRoleAssignmentDirty();
    }

    public void copyPeaceRoleModAllowsToWar() {
        warRoleDisallowedMods.clear();
        for (Map.Entry<AntRole, Set<Integer>> entry : peaceRoleDisallowedMods.entrySet()) {
            if (GameConstants.isWarEconomyExclusiveRole(entry.getKey())) {
                continue;
            }
            warRoleDisallowedMods.put(entry.getKey(), new HashSet<>(entry.getValue()));
        }
    }

    public boolean isRoleModAllowed(AntRole role, AntMod mod) {
        return isRoleModAllowed(role, mod, usesWarEconomyRoles());
    }

    public boolean isPeaceRoleModAllowed(AntRole role, AntMod mod) {
        return isRoleModAllowed(role, mod, false);
    }

    public boolean isWarRoleModAllowed(AntRole role, AntMod mod) {
        return isRoleModAllowed(role, mod, true);
    }

    private boolean isRoleModAllowed(AntRole role, AntMod mod, boolean war) {
        if (role == null || mod == null || mod.isNone()) {
            return true;
        }
        if (role.isModForcedAllowed(mod)) {
            return true;
        }
        Map<AntRole, Set<Integer>> disallowed = war ? warRoleDisallowedMods : peaceRoleDisallowedMods;
        Set<Integer> blocked = disallowed.get(role);
        return blocked == null || !blocked.contains(mod.getId());
    }

    public void setRoleModAllowed(AntRole role, AntMod mod, boolean allowed) {
        if (usesWarEconomyRoles()) {
            setWarRoleModAllowed(role, mod, allowed);
        } else {
            setPeaceRoleModAllowed(role, mod, allowed);
        }
    }

    public void setPeaceRoleModAllowed(AntRole role, AntMod mod, boolean allowed) {
        setRoleModAllowed(role, mod, allowed, peaceRoleDisallowedMods);
    }

    public void setWarRoleModAllowed(AntRole role, AntMod mod, boolean allowed) {
        setRoleModAllowed(role, mod, allowed, warRoleDisallowedMods);
    }

    private void setRoleModAllowed(AntRole role, AntMod mod, boolean allowed,
            Map<AntRole, Set<Integer>> disallowedByRole) {
        if (role == null || mod == null || mod.isNone()) {
            return;
        }
        if (role.isModForcedAllowed(mod)) {
            allowed = true;
        }
        Set<Integer> blocked = disallowedByRole.computeIfAbsent(role, ignored -> new HashSet<>());
        boolean changed;
        if (allowed) {
            changed = blocked.remove(mod.getId());
            if (blocked.isEmpty()) {
                disallowedByRole.remove(role);
            }
        } else {
            changed = blocked.add(mod.getId());
        }
        if (changed) {
            markRoleAssignmentDirty();
        }
    }

    public Set<Integer> getAllowedSpecialModIdsForRole(AntRole role) {
        return getAllowedSpecialModIdsForRole(role, usesWarEconomyRoles());
    }

    public Set<Integer> getPeaceAllowedSpecialModIdsForRole(AntRole role) {
        return getAllowedSpecialModIdsForRole(role, false);
    }

    public Set<Integer> getWarAllowedSpecialModIdsForRole(AntRole role) {
        return getAllowedSpecialModIdsForRole(role, true);
    }

    private Set<Integer> getAllowedSpecialModIdsForRole(AntRole role, boolean war) {
        Set<Integer> allowed = new HashSet<>();
        for (AntMod mod : GameConstants.getAntMods()) {
            if (mod.isNone()) {
                continue;
            }
            if (isRoleModAllowed(role, mod, war)) {
                allowed.add(mod.getId());
            }
        }
        return AntModService.effectiveAllowedModIds(role, allowed);
    }

    public Map<String, Integer> flattenPeaceRoleDisallowedMods() {
        return AntModService.flattenRoleDisallowedMods(peaceRoleDisallowedMods);
    }

    public Map<String, Integer> flattenWarRoleDisallowedMods() {
        return AntModService.flattenRoleDisallowedMods(warRoleDisallowedMods);
    }

    public void refreshRoleAssignmentForWarState(Engine engine) {
        invalidateActiveRoleCountCache();
        runRoleAssignment(engine);
        ColonyMilitaryService.refreshColonyMilitaryPower(this);
        Dynasty owner = getDynasty();
        if (owner != null) {
            ColonyMilitaryService.refreshDynastyMilitaryPower(owner);
        }
    }

    public void invalidateActiveRoleCountCache() {
        activeRoleCountCache = null;
        invalidateTotalConsumptionCache();
    }

    private int totalConsumptionCacheKey() {
        int key = listSize(getLarvae());
        key = 31 * key + listSize(getWorkers());
        key = 31 * key + listSize(getSoldiers());
        key = 31 * key + listSize(getMajors());
        key = 31 * key + listSize(getDrones());
        key = 31 * key + listSize(getPrincesses());
        key = 31 * key + listSize(getQueens());
        key = 31 * key + getParasiteAnts();
        key = 31 * key + Float.floatToIntBits(getBaseConsumption());
        return key;
    }

    public void invalidateTotalConsumptionCache() {
        cachedTotalConsumption = null;
    }

    public void markRoleAssignmentDirty() {
        roleAssignmentDirty = true;
    }

    public boolean isRoleAssignmentDirty() {
        return roleAssignmentDirty;
    }

    private int roleBearingPopulationKey() {
        return listSize(getWorkers())
                + 31 * listSize(getSoldiers())
                + 961 * listSize(getMajors())
                + 29791 * listSize(getPrincesses())
                + 923521 * listSize(getQueens());
    }

    private static int listSize(List<Ant> list) {
        return list != null ? list.size() : 0;
    }

    private boolean needsRoleAssignment() {
        return roleAssignmentDirty || roleBearingPopulationKey() != lastRoleAssignmentPopKey;
    }

    private void clearRoleAssignmentDirty() {
        roleAssignmentDirty = false;
        lastRoleAssignmentPopKey = roleBearingPopulationKey();
    }

    public void invalidateAffordableAlertCache() {
        affordableResearchCached = null;
        affordableBuildingCacheValid = false;
        affordableBuildingCached = null;
    }

    public boolean hasAffordableResearch() {
        if (affordableResearchCached == null) {
            affordableResearchCached = computeHasAffordableResearch();
        }
        return affordableResearchCached;
    }

    public Building getAffordableBuildingForAlert() {
        if (!affordableBuildingCacheValid) {
            affordableBuildingCached = computeAffordableBuildingForAlert();
            affordableBuildingCacheValid = true;
        }
        return affordableBuildingCached;
    }

    private boolean computeHasAffordableResearch() {
        if (!hasUpgrade(GameUnlocks.ABILITY_RESEARCH)) {
            return false;
        }
        int researchPoints = getResearchPoints();
        for (Upgrade upgrade : GameUnlocks.getUpgrades()) {
            if (!hasUpgrade(upgrade) && upgrade.getCost() > 0
                    && GameUnlocks.isUpgradeRequirementMet(this, upgrade)
                    && GameUnlocks.meetsExtraAutomationPrerequisites(getDynasty(), upgrade)
                    && upgrade.isAvailableFor(getDynasty())
                    && researchPoints >= upgrade.getCost()) {
                return true;
            }
        }
        return false;
    }

    private Building computeAffordableBuildingForAlert() {
        if (!hasUpgrade(GameUnlocks.ABILITY_BUILD) || currentBuildingProject != null) {
            return null;
        }
        int minerals = getMinerals();
        int resins = getResins();
        int plants = getPlants();
        for (Building building : GameUnlocks.getBuildings()) {
            if (!hasBuilding(building) && minerals >= building.getMineralCost()
                    && resins >= building.getResinCost()
                    && plants >= building.getPlantCost()
                    && (building.getRequirement() == null || hasBuilding(building.getRequirement()))
                    && building.isAvailableFor(getDynasty())
                    && GameUnlocks.meetsBuildingUnlockRequirement(this, building)) {
                return building;
            }
        }
        return null;
    }

    public int getActiveRoleCount(AntRole role) {
        ColonyPopulationSummary summary = this.populationSummary;
        if (summary != null) {
            if (role == null || role.getAntClass() == null) {
                return 0;
            }
            return Math.min(getAssignedRoleCount(role), summary.getAvailableForTrade(role.getAntClass()));
        }
        if (activeRoleCountCache == null) {
            rebuildActiveRoleCountCache();
        }
        return activeRoleCountCache.getOrDefault(role, 0);
    }

    private void rebuildActiveRoleCountCache() {
        Map<AntRole, Integer> counts = new HashMap<>();
        for (List<Ant> group : antGroups.values()) {
            for (Ant ant : group) {
                if (ant.isAlive() && !ant.isOnTrade() && ant.getRole() != null) {
                    counts.merge(ant.getRole(), 1, Integer::sum);
                }
            }
        }
        activeRoleCountCache = counts;
    }
    
    public float getHatchRateWorker() { return hatchRateWorker; }
    public void setHatchRateWorker(float hatchRateWorker) { this.hatchRateWorker = hatchRateWorker; }
    public float getHatchRateSoldier() { return hatchRateSoldier; }
    public void setHatchRateSoldier(float hatchRateSoldier) { this.hatchRateSoldier = hatchRateSoldier; }
    public float getHatchRateMajor() { return hatchRateMajor; }
    public void setHatchRateMajor(float hatchRateMajor) { this.hatchRateMajor = hatchRateMajor; }
    public float getHatchRateDrone() { return hatchRateDrone; }
    public void setHatchRateDrone(float hatchRateDrone) { this.hatchRateDrone = hatchRateDrone; }
    public float getHatchRatePrincess() { return hatchRatePrincess; }
    public void setHatchRatePrincess(float hatchRatePrincess) { this.hatchRatePrincess = hatchRatePrincess; }
    
    public float getHatchRate(AntClass type) {
        if (type == GameConstants.CLASS_WORKER) return hatchRateWorker;
        if (type == GameConstants.CLASS_SOLDIER) return hatchRateSoldier;
        if (type == GameConstants.CLASS_MAJOR) return hatchRateMajor;
        if (type == GameConstants.CLASS_DRONE) return hatchRateDrone;
        if (type == GameConstants.CLASS_PRINCESS) return hatchRatePrincess;
        return 0f;
    }
    public void setHatchRate(AntClass type, float rate) {
        if (type == GameConstants.CLASS_WORKER) this.hatchRateWorker = rate;
        else if (type == GameConstants.CLASS_SOLDIER) this.hatchRateSoldier = rate;
        else if (type == GameConstants.CLASS_MAJOR) this.hatchRateMajor = rate;
        else if (type == GameConstants.CLASS_DRONE) this.hatchRateDrone = rate;
        else if (type == GameConstants.CLASS_PRINCESS) this.hatchRatePrincess = rate;
    }

    public Map<AntClass, Map<AntModSlot, Map<Integer, Float>>> getModHatchRates() {
        return modHatchRates;
    }

    public void setModHatchRates(Map<AntClass, Map<AntModSlot, Map<Integer, Float>>> modHatchRates) {
        this.modHatchRates = AntModService.deepCopyRates(modHatchRates);
    }

    public float getModHatchRate(AntClass type, AntModSlot slot, int digit) {
        if (type == null) {
            return digit == AntMod.DIGIT_NONE ? 100f : 0f;
        }
        Map<AntModSlot, Map<Integer, Float>> typeRates = modHatchRates.get(type);
        if (typeRates == null) {
            return digit == AntMod.DIGIT_NONE ? 100f : 0f;
        }
        Map<Integer, Float> slotRates = typeRates.get(slot);
        if (slotRates == null) {
            return digit == AntMod.DIGIT_NONE ? 100f : 0f;
        }
        return slotRates.getOrDefault(digit, 0f);
    }

    public void setModHatchRate(AntClass type, AntModSlot slot, int digit, float rate) {
        if (type == null) {
            return;
        }
        modHatchRates.computeIfAbsent(type, ignored -> new EnumMap<>(AntModService.defaultRatesForClass()))
                .computeIfAbsent(slot, ignored -> new HashMap<>())
                .put(digit, rate);
    }

    public int getTotalDeaths () { return totalDeaths; }
    public void setTotalDeaths (int totalDeaths) { this.totalDeaths = totalDeaths; }
    
    // --- Room Bounds Getters/Setters ---
    public void setRoomBounds(Rectangle entrance, Rectangle storage, Rectangle farm, Rectangle nursery, Rectangle royal, Rectangle rancher, Rectangle graver, Rectangle breeder, Rectangle transit) {
        this.entranceBounds = entrance;
        this.storageBounds = storage;
        this.farmBounds = farm;
        this.nurseryBounds = nursery;
        this.royalBounds = royal;
        this.rancherBounds = rancher;
        this.graverBounds = graver;
        this.breederBounds = breeder;
        this.transitBounds = transit;
    }

    public void setRoomBounds(Rectangle entrance, Rectangle storage, Rectangle farm, Rectangle nursery, Rectangle royal, Rectangle rancher, Rectangle graver) {
        setRoomBounds(entrance, storage, farm, nursery, royal, rancher, graver, null, null);
    }

    public Rectangle getEntranceBounds() { return entranceBounds; }
    public Rectangle getStorageBounds() { return storageBounds; }
    public Rectangle getFarmBounds() { return farmBounds; }
    public Rectangle getNurseryBounds() { return nurseryBounds; }
    public Rectangle getRoyalBounds() { return royalBounds; }
    public Rectangle getRancherBounds() { return rancherBounds; }
    public Rectangle getGraverBounds() { return graverBounds; }
    public Rectangle getInsectPenBounds() { return insectPenBounds; }
    public void setInsectPenBounds(Rectangle insectPenBounds) { this.insectPenBounds = insectPenBounds; }
    public Rectangle getBreederBounds() { return breederBounds; }
    public Rectangle getTransitBounds() { return transitBounds; }    
    public Rectangle getTargetRoomForAnt(Ant ant) {
        AntRole role = ant.getRole();
        if (ant.getAntClass() == GameConstants.CLASS_QUEEN) return royalBounds;
        if (ant.getAntClass() == GameConstants.CLASS_EGG || ant.getAntClass() == GameConstants.CLASS_LARVA || ant.getAntClass() == GameConstants.CLASS_PUPA) return nurseryBounds;
        if (ant.getAntClass() == GameConstants.CLASS_DRONE) return breederBounds;
        if (role == GameConstants.ROLE_NURSE) return nurseryBounds;
        if (role == GameConstants.ROLE_FARMER) return farmBounds;
        if (role == GameConstants.ROLE_RANCHER && rancherBounds != null) return rancherBounds;
        if (role == GameConstants.ROLE_GRAVER && graverBounds != null) return graverBounds;
        if (role == GameConstants.ROLE_BREEDER && breederBounds != null) return breederBounds;
        if (role == GameConstants.ROLE_ASSISTANT && royalBounds != null) return royalBounds;
        if (role == GameConstants.ROLE_CATCHER && insectPenBounds != null) return insectPenBounds;
        return null;
    }

    // --- Public getters for services ---
    public Hex getHostHex() { return this.hostHex; }
    public void setHostHex(Hex hostHex) { this.hostHex = hostHex; }

    public ColonyStatsService getStatsService() { return this.statsService; }
    public ColonySpatialService getSpatialService() { return this.spatialService; }
    public ColonySourceService getSourceService() { return this.sourceService; }
    public ColonyPathfindingService getPathfindingService() { return this.pathfindingService; }
    public ColonyLabourService getLabourService() { return this.labourService; }
    public ColonyPopulationService getPopulationService() { return this.populationService; }
    public ColonyDeathService getDeathService() { return this.deathService; }
    public ColonyPhysicsService getPhysicsService() { return this.physicsService; }
    public ColonyLocationService getLocationService() { return this.locationService; }
    public ColonyAutomationService getAutomationService() { return this.automationService; }
    public ColonyResourceService getResourceService() { return this.resourceService; }
    public ColonyStarterService getStarterService() { return this.starterService; }

    public int getTotalConsumption() {
        int key = totalConsumptionCacheKey();
        if (cachedTotalConsumption != null && cachedTotalConsumptionKey == key) {
            return cachedTotalConsumption;
        }
        int value = statsService.getTotalConsumption(this);
        cachedTotalConsumption = value;
        cachedTotalConsumptionKey = key;
        return value;
    }
    public int getTotalProduction(){ return statsService.getTotalProduction(this); }
    public int getPlantsCapacity() { return statsService.getPlantsCapacity(this); }
    public int getMushroomsCapacity() { return statsService.getMushroomsCapacity(this); }
    public int getProteinCapacity() { return statsService.getProteinCapacity(this); }
    public int getWaterCapacity() { return statsService.getWaterCapacity(this); }
    public int getSyrupsCapacity() { return statsService.getSyrupsCapacity(this); }
    public int getResinsCapacity() { return statsService.getResinsCapacity(this); }
    public int getMineralsCapacity() { return statsService.getMineralsCapacity(this); }
    public int getEggsCapacity() { return statsService.getEggsCapacity(this); }
    public int getQueensCapacity() { return statsService.getQueensCapacity(this); }
    public int getAphidCapacity() { return statsService.getAphidCapacity(this); }
    public int getResearchSpeed() { return statsService.getResearchSpeed(this); }
    public int getGrowthTime() { return statsService.getGrowthTime(this); }
    public float getLayingRate() { return statsService.getLayingRate(this); }
    public float getConversionRate() { return statsService.getConversionRate(this); }
    public float getNursingRate() { return statsService.getNursingRate(this); }
    public float getGravingRate() { return statsService.getGravingRate(this); }
    public float getCollectingRate() { return statsService.getCollectingRate(this); }
    public float getParasiteDetection() { return statsService.getParasiteDetection(this); }
    public int getBaseHealth() { return statsService.getBaseHealth(this); }
    public int getBaseTempRes() { return statsService.getBaseTempRes(this); }
    public int getBaseRegen() { return statsService.getBaseRegen(this); }
    public int getBaseConsumption() { return statsService.getBaseConsumption(this); }
    public int getBaseLifespan() { return statsService.getBaseLifespan(this); }
    public int getAntLifespan(AntClass antClass) { return statsService.getAntLifespan(this, antClass); }
    public int getAntLifespan(Ant ant) { return statsService.getAntLifespan(this, ant); }
    public int getBaseAttack() { return statsService.getBaseAttack(this); }
    public int getBaseAttackSpeed() { return statsService.getBaseAttackSpeed(this); }
    public int getBaseDefense() { return statsService.getBaseDefense(this); }
    public int getBaseEvasionChance() { return statsService.getBaseEvasionChance(this); }
    public int getBaseSpeed() { return statsService.getBaseSpeed(this); }
    public int getSourceCapacity() { return statsService.getSourceCapacity(this); }
    public double getConstructionEfficiency() { return statsService.getConstructionEfficiency(this); }


    // --- Simulation Logic Methods ---
    public void runRoleAssignment() {
        runRoleAssignment(null);
    }

    public void runRoleAssignment(Engine engine) {
        if (isPopulationSummarized()) {
            invalidateActiveRoleCountCache();
            clearRoleAssignmentDirty();
            return;
        }
        populationService.runRoleAssignment(this, engine);
        clearRoleAssignmentDirty();
    }

    public void runRoleAssignmentIfNeeded(Engine engine) {
        if (roleAssignmentDirty) {
            runRoleAssignment(engine);
            clearRoleAssignmentDirty();
        }
    }

    public void runRoleAssignmentForPopulationDrift(Engine engine) {
        if (roleBearingPopulationKey() != lastRoleAssignmentPopKey) {
            runRoleAssignment(engine);
            clearRoleAssignmentDirty();
        }
    }

    private Engine resolveEngine() {
        if (dynasty == null || dynasty.getOwningWorld() == null) {
            return null;
        }
        return dynasty.getOwningWorld().getEngine();
    }
    public void runHatching(){ populationService.runHatching(this); }
    public void rankUp() { populationService.rankUp(this); }
    public void runLaying() { labourService.runLaying(this); }
    public void runAging(){ populationService.runAging(this); }
    public void runNursing() { labourService.runNursing(this); }
    public void runNuptial(World world, Hex currentHex) { labourService.runNuptial(this, world, currentHex); }
    public void runEating(Temperature currentTemp){ populationService.runEating(this, currentTemp); }
    public void runGraveKeeping() { labourService.runGraveKeeping(this); }
    public void runResearch() { labourService.runResearch(this); }
    public void runBuilding() { labourService.runBuilding(this); }
    public void runContamination() { populationService.runContamination(this); }
    public void runCollecting() { labourService.runCollecting(this); }
    public void runConverting() { labourService.runConverting(this); }
    public void runRanching() { labourService.runRanching(this); }
    public void runHerding(Biome biome) {
        labourService.runCaughtBugs(this, biome);
    }
    public void runScoutting(Biome biome, Hex currentHex) { labourService.runScoutting(this, biome, currentHex); }
    public void runComposting() { labourService.runComposting(this); }
    public void runParasitation(Biome biome, Season season) {
        populationService.runParasitation(this, biome, season);
    }
    public void runPolicing() { labourService.runPolicing(this); }
    
    public int getNuptialFlightCost() {
        int base = GameNumbers.FORCED_FLIGHT_BASE_COST;
        int colonyCount = (dynasty != null) ? dynasty.getColonies().size() : 1;
        long scaledCost = (long) base * (1L + (long) colonyCount * colonyCount);
        
        if (scaledCost > Integer.MAX_VALUE - 100000) {
            return Integer.MAX_VALUE - 100000;
        }
        
        return (int) scaledCost;
    }

    public void forceNuptialFlight(World world, Hex currentHex) {
        if (!hasUpgrade(GameUnlocks.ABILITY_FORCED_FLIGHT)) return;
        
        int cost = getNuptialFlightCost();
        Engine eng = (getDynasty() != null && getDynasty().getOwningWorld() != null)
                ? getDynasty().getOwningWorld().getEngine()
                : (world != null ? world.getEngine() : null);
        boolean free = eng != null && eng.isFreeAbilities();
        if (!free && getResearchPoints() < cost) return;

        if (!ColonyLabourService.meetsNuptialRequirements(this)) {
            logEvent(ColonyLogPrefixes.INFO + " " + LanguageStrings.get(LanguageStrings.LOG_FORCE_FLIGHT_BLOCKED));
            return;
        }

        if (!free) {
            addResearchPoints(-cost);
        } else if (eng != null) {
            eng.applySandboxTaintToActiveWorld();
        }
        this.labourService.runNuptial(this, world, currentHex);
    }

    public boolean isPheromoneStormActive() {
        return hasActiveLoyaltyModifier(GameConstants.LOYALTY_MODIFIER_PHEROMONE_STORM.getNameKey());
    }

    public int getPheromoneStormMonthsRemaining() {
        return GameNumbers.daysToMonthsCeil(
                getLoyaltyModifierRemainingDays(GameConstants.LOYALTY_MODIFIER_PHEROMONE_STORM.getNameKey()));
    }

    public boolean isRecentlyConquered() {
        return hasActiveLoyaltyModifier(GameConstants.LOYALTY_MODIFIER_RECENTLY_CONQUERED.getNameKey());
    }

    public int getRecentlyConqueredMonthsRemaining() {
        return GameNumbers.daysToMonthsCeil(
                getLoyaltyModifierRemainingDays(GameConstants.LOYALTY_MODIFIER_RECENTLY_CONQUERED.getNameKey()));
    }

    public void setRecentlyConqueredMonthsRemaining(int months) {
        applyLoyaltyModifier(GameConstants.LOYALTY_MODIFIER_RECENTLY_CONQUERED, GameNumbers.monthsToDays(months));
    }

    public boolean isRecentlyIntegrated() {
        return hasActiveLoyaltyModifier(GameConstants.LOYALTY_MODIFIER_RECENTLY_INTEGRATED.getNameKey());
    }

    public int getRecentlyIntegratedMonthsRemaining() {
        return GameNumbers.daysToMonthsCeil(
                getLoyaltyModifierRemainingDays(GameConstants.LOYALTY_MODIFIER_RECENTLY_INTEGRATED.getNameKey()));
    }

    public void setRecentlyIntegratedMonthsRemaining(int months) {
        applyLoyaltyModifier(GameConstants.LOYALTY_MODIFIER_RECENTLY_INTEGRATED, GameNumbers.monthsToDays(months));
    }

    public boolean hasActiveLoyaltyModifier(String modifierKey) {
        if (modifierKey == null) {
            return false;
        }
        Integer remaining = loyaltyModifierRemainingDays.get(modifierKey);
        return remaining != null
                && (remaining == GameNumbers.MODIFIER_PERMANENT || remaining > 0);
    }

    public int getLoyaltyModifierRemainingDays(String modifierKey) {
        return loyaltyModifierRemainingDays.getOrDefault(modifierKey, 0);
    }

    public void applyLoyaltyModifier(ColonyLoyaltyModifier modifier) {
        if (modifier == null) {
            return;
        }
        applyLoyaltyModifier(modifier, GameNumbers.initialModifierRemainingDays(modifier));
    }

    public void applyLoyaltyModifier(ColonyLoyaltyModifier modifier, int remainingDays) {
        if (modifier == null || remainingDays == 0) {
            return;
        }
        loyaltyModifierRemainingDays.put(modifier.getNameKey(), remainingDays);
        GlossaryDiscoveryService glossary = resolveGlossary();
        if (glossary != null) {
            glossary.discover(GlossaryDiscoveryService.Category.LOYALTY_MODIFIER, modifier.getId());
        }
    }

    public Map<String, Integer> copyLoyaltyModifierRemainingDays() {
        return new HashMap<>(loyaltyModifierRemainingDays);
    }

    private void migrateLegacyLoyaltyModifierFields() {
        if (pheromoneStormMonthsRemaining > 0) {
            applyLoyaltyModifier(
                    GameConstants.LOYALTY_MODIFIER_PHEROMONE_STORM,
                    GameNumbers.monthsToDays(pheromoneStormMonthsRemaining));
        }
        if (recentlyConqueredMonthsRemaining > 0) {
            applyLoyaltyModifier(
                    GameConstants.LOYALTY_MODIFIER_RECENTLY_CONQUERED,
                    GameNumbers.monthsToDays(recentlyConqueredMonthsRemaining));
        }
        if (recentlyIntegratedMonthsRemaining > 0) {
            applyLoyaltyModifier(
                    GameConstants.LOYALTY_MODIFIER_RECENTLY_INTEGRATED,
                    GameNumbers.monthsToDays(recentlyIntegratedMonthsRemaining));
        }
        pheromoneStormMonthsRemaining = 0;
        recentlyConqueredMonthsRemaining = 0;
        recentlyIntegratedMonthsRemaining = 0;
    }

    public void tickLoyaltyModifierDays() {
        List<String> expired = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : loyaltyModifierRemainingDays.entrySet()) {
            int remaining = entry.getValue();
            if (remaining == GameNumbers.MODIFIER_PERMANENT) {
                continue;
            }
            if (remaining <= 1) {
                expired.add(entry.getKey());
            } else {
                entry.setValue(remaining - 1);
            }
        }
        for (String key : expired) {
            loyaltyModifierRemainingDays.remove(key);
            if (GameConstants.LOYALTY_MODIFIER_PHEROMONE_STORM.getNameKey().equals(key)) {
                logEvent(ColonyLogPrefixes.INFO + " "
                        + LanguageStrings.get(LanguageStrings.LOG_PHEROMONE_STORM_ENDED));
            }
        }
    }

    public boolean isCreatineDietActive() {
        return creatineDietMonthsRemaining > 0;
    }

    public int getCreatineDietMonthsRemaining() {
        return creatineDietMonthsRemaining;
    }

    public boolean activatePheromoneStorm() {
        if (!hasUpgrade(GameUnlocks.ABILITY_PHEROMONE_STORM) || isPheromoneStormActive()) {
            return false;
        }
        Engine eng = (getDynasty() != null && getDynasty().getOwningWorld() != null)
                ? getDynasty().getOwningWorld().getEngine()
                : null;
        boolean free = eng != null && eng.isFreeAbilities();
        int cost = GameNumbers.PHEROMONE_STORM_SYRUP_COST;
        if (!free && getSyrups() < cost) {
            return false;
        }
        if (!free) {
            setSyrups(getSyrupsPrecise() - cost);
        } else {
            eng.applySandboxTaintToActiveWorld();
        }
        applyLoyaltyModifier(GameConstants.LOYALTY_MODIFIER_PHEROMONE_STORM);
        logEvent(ColonyLogPrefixes.INFO + " "
                + LanguageStrings.format(LanguageStrings.LOG_PHEROMONE_STORM_STARTED_FMT,
                        GameConstants.LOYALTY_MODIFIER_PHEROMONE_STORM.getLoyaltyDelta(),
                        GameNumbers.PHEROMONE_STORM_DURATION_MONTHS));
        return true;
    }

    public boolean activateCreatineDiet() {
        if (!hasUpgrade(GameUnlocks.ABILITY_CREATINE_DIET) || isCreatineDietActive()) {
            return false;
        }
        Engine eng = (getDynasty() != null && getDynasty().getOwningWorld() != null)
                ? getDynasty().getOwningWorld().getEngine()
                : null;
        boolean free = eng != null && eng.isFreeAbilities();
        int cost = GameNumbers.CREATINE_DIET_PROTEIN_COST;
        if (!free && getProtein() < cost) {
            return false;
        }
        if (!free) {
            setProtein(getProteinPrecise() - cost);
        } else {
            eng.applySandboxTaintToActiveWorld();
        }
        creatineDietMonthsRemaining = GameNumbers.CREATINE_DIET_DURATION_MONTHS;
        logEvent(ColonyLogPrefixes.INFO + " "
                + LanguageStrings.format(LanguageStrings.LOG_CREATINE_DIET_STARTED_FMT,
                        GameNumbers.CREATINE_DIET_DURATION_MONTHS));
        return true;
    }

    private void tickAbilityDurations() {
        if (creatineDietMonthsRemaining > 0) {
            creatineDietMonthsRemaining--;
            if (creatineDietMonthsRemaining == 0) {
                logEvent(ColonyLogPrefixes.INFO + " " + LanguageStrings.get(LanguageStrings.LOG_CREATINE_DIET_ENDED));
            }
        }
    }
    
    public void runPhysics(Dimension activeDimension) {
        runPhysics(activeDimension, null);
    }

    public void runPhysics(Dimension activeDimension, Rectangle viewportPanelBounds) {
        if (!this.isActive) {
            return;
        }
        physicsStepSequence++;
        this.lastPhysicsViewport = viewportPanelBounds;
        this.lastPhysicsDimension = activeDimension;
        convoyTransitService.runConvoyPhysics(this);
        physicsService.runPhysics(this, activeDimension, viewportPanelBounds, physicsStepSequence);
    }

    // --- Job Schedulers ---
    public void runMinutelyJobs() {
        if (this.runsFullSimulation()) {
            this.runConverting();
        }
        if (this.isActive) {
            physicsService.tickAntSpriteAnimMinutes(this, lastPhysicsDimension, lastPhysicsViewport);
        }
    }

    public void runHourlyJobs(Biome biome, Engine engine) {
        if (this.age < 7) {
            return;
        }

        Season season = engine != null && engine.getWorld() != null ? engine.getWorld().getSeason() : null;

        if (this.runsFullSimulation()) {
            if (this.automationEnabled) {
                this.automationService.runAutomation(this, biome, season);
            }
            this.runRoleAssignmentIfNeeded(engine);
            this.runRoleAssignmentForPopulationDrift(engine);
            this.runLaying();
            this.runResearch();
            this.runRanching();
            this.runBuilding();
            this.labourService.runTunnelConstruction(this);
            this.labourService.runBridgeConstruction(this);
            this.runCollecting();
            ColonyHuntService.tickExpeditions(this);
            World invasionWorld = dynasty != null ? dynasty.getOwningWorld() : null;
            if (invasionWorld != null) {
                ColonyInvasionService.tickInvasions(this, invasionWorld.getDay(), invasionWorld.getHour());
            }
            physicsService.rollAntSpriteAnimHourly(this, lastPhysicsDimension, lastPhysicsViewport);
        } else {
            int worldHour = engine != null && engine.getWorld() != null ? engine.getWorld().getHour() : 0;
            if (this.automationEnabled) {
                int fp = automationFingerprint(biome, season);
                if (worldHour == 0 || fp != lastAutomationFingerprint) {
                    this.automationService.runAutomation(this, biome, season);
                    lastAutomationFingerprint = fp;
                }
            } else {
                lastAutomationFingerprint = Integer.MIN_VALUE;
            }
            if (this.isActive) {
                this.runRoleAssignmentIfNeeded(engine);
                this.runRoleAssignmentForPopulationDrift(engine);
            }
            this.labourService.runTunnelConstruction(this);
            this.labourService.runBridgeConstruction(this);
            ColonyJobRules.runHourlyLite(this, biome);
            if (this.isActive) {
                physicsService.rollAntSpriteAnimHourly(this, lastPhysicsDimension, lastPhysicsViewport);
            }
        }
    }

    public void runDailyJobs(Temperature currentTemp, Biome biome, Hex currentHex) {
        if (this.age < 7) {
            this.age++;
            if (this.age >= 7) {
                matureColony();
                if (!this.isActive && !this.runsFullSimulation()
                        && dynasty != null && dynasty.getOwningWorld() != null) {
                    summarizePopulationIfEligible();
                }
            }
            ColonyMilitaryService.refreshColonyMilitaryPower(this);
            return;
        }

        if (this.getQueens().isEmpty()) {
            this.daysWithoutQueen++;
            if (this.daysWithoutQueen == 1 || this.daysWithoutQueen == 6) {
                this.logEvent(ColonyLogPrefixes.WARNING + " "
                    + LanguageStrings.format(LanguageStrings.LOG_WARNING_NO_QUEEN_FMT, this.daysWithoutQueen));
            }
        } else {
            this.daysWithoutQueen = 0;
        }

        if (this.automationEnabled) {
            this.automationService.runDailyAutomation(this, currentHex);
        } else if (this.autoBuildEnabled) {
            this.automationService.runAutoBuild(this);
        }

        tickLoyaltyModifierDays();

        if (this.runsFullSimulation()) {
            this.runRoleAssignmentForPopulationDrift(resolveEngine());
            this.rankUp();
            this.runEating(currentTemp); 
            this.runHatching();
            this.runAging();
            this.runNursing();
            this.runComposting();
            this.runGraveKeeping();
            this.runHerding(biome); 
            this.runScoutting(biome, currentHex);
            World huntWorld = dynasty != null ? dynasty.getOwningWorld() : null;
            int worldDay = huntWorld != null ? huntWorld.getDay() : 0;
            ColonyHuntService.runScoutBugDiscovery(this, biome, currentHex, worldDay);
            ColonyHuntService.tickEscapedTargets(this, worldDay);
            this.runContamination();
            this.runPolicing(); 
        } else {
            World world = dynasty != null ? dynasty.getOwningWorld() : null;
            if (!this.isActive && world != null) {
                summarizePopulationIfEligible();
            }
            int worldDay = world != null ? world.getDay() : 0;
            if (!this.isPlayer() && world != null
                    && !GameNumbers.runsNpcDailyWorkToday(worldDay, this.getId())) {
                ColonyJobRules.runDailyLiteEssential(this, currentTemp);
                if (hasUpgrade(GameUnlocks.ROLE_SCOUT) && isMissingCriticalSource()) {
                    this.runScoutting(biome, currentHex);
                }
            } else {
                ColonyJobRules.runDailyLite(this, currentTemp, biome, currentHex);
            }
        }

        this.age++;
        ColonyMilitaryService.refreshColonyMilitaryPower(this);
    }

    private boolean isMissingCriticalSource() {
        if (locationService == null) {
            return false;
        }
        if (locationService.getTotalQuantityAvailable(GameConstants.RESOURCE_WATER) <= 0) {
            return true;
        }
        if (canEatFungi() && locationService.getTotalQuantityAvailable(GameConstants.RESOURCE_PLANT) <= 0) {
            return true;
        }
        return !canEatFungi() && locationService.getTotalQuantityAvailable(GameConstants.RESOURCE_MEAT) <= 0;
    }

    private int automationFingerprint(Biome biome, Season season) {
        int eggsSize = getEggs().size();
        int brood = eggsSize + getLarvae().size() + getPupae().size();
        float nursingRate = Math.max(1f, statsService.getNursingRate(this));
        int nurseBuckets = (int) Math.ceil(brood / nursingRate);
        int deadSize = getDeadAnts().size();
        int deadBucket = deadSize >= 50 ? 10 + (deadSize / 50) : deadSize / 5;
        int h = 17;
        h = 31 * h + getWorkers().size();
        h = 31 * h + getSoldiers().size();
        h = 31 * h + getMajors().size();
        h = 31 * h + getPrincesses().size();
        h = 31 * h + getQueens().size();
        h = 31 * h + Math.min(eggsSize, 40);
        h = 31 * h + nurseBuckets;
        h = 31 * h + deadBucket;
        h = 31 * h + parasiteAnts;
        h = 31 * h + parasiticMites;
        h = 31 * h + symbioticMites;
        h = 31 * h + aphids;
        h = 31 * h + (currentBuildingProject != null ? 1 : 0);
        h = 31 * h + (currentTunnelProject != null ? 2 : 0);
        h = 31 * h + (currentBridgeProject != null ? 4 : 0);
        h = 31 * h + (autoTunnelsEnabled ? 8 : 0);
        h = 31 * h + (dynasty != null && dynasty.isAtWar() ? 16 : 0);
        h = 31 * h + (dynasty != null ? dynasty.getColonies().size() : 0);
        h = 31 * h + (dynasty != null ? dynasty.getUnlockedUpgrades().size() : 0);
        h = 31 * h + (water < statsService.getWaterCapacity(this) * 0.2 ? 1 : 0);
        h = 31 * h + (mushrooms < statsService.getMushroomsCapacity(this) * 0.2 ? 2 : 0);
        h = 31 * h + (protein < statsService.getProteinCapacity(this) * 0.4 ? 4 : 0);
        h = 31 * h + (minerals >= statsService.getMineralsCapacity(this) ? 8 : 0);
        h = 31 * h + (eggsSize >= statsService.getEggsCapacity(this) ? 16 : 0);
        h = 31 * h + (isMissingCriticalSource() ? 32 : 0);
        h = 31 * h + (biome != null ? biome.getId() : 0);
        h = 31 * h + (season != null ? season.getId() : 0);
        return h;
    }

    public void matureColony() {
        starterService.matureColony(this);
    }
    
    public void configureWorker(int index, AntRole role, Dimension dim) {
        if (this.getWorkers() != null && index < this.getWorkers().size()) {
            Ant worker = this.getWorkers().get(index);
            worker.setRole(role);
            worker.setDimension(dim);
        }
    }

    public void runMonthlyJobs(Season season, Biome biome) {
        tickAbilityDurations();
        if (this.runsFullSimulation()) {
            this.runParasitation(biome, season);
            getBugHandlingService().runMonthlyParasiticMites(this, biome, season);
        } else {
            ColonyJobRules.runMonthlyLite(this, biome, season);
        }
    }

    public void runYearlyJobs(World world, Hex currentHex) {
        this.runNuptial(world, currentHex);
    }
    
    public void refreshAntStats() {
        if (isPopulationSummarized()) {
            invalidateTotalConsumptionCache();
            return;
        }
        for (List<Ant> list : antGroups.values()) {
            for (Ant a : list) {
                a.updateStatsFromColony(this);
            }
        }
        invalidateTotalConsumptionCache();
    }

    public double getAverageAntAge(AntClass antClass) {
        return statsService != null ? statsService.getAverageAntAge(this, antClass) : 0.0;
    }

    public double getAverageAntAge() {
        return statsService != null ? statsService.getAverageAntAge(this) : 0.0;
    }
}
