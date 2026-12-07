package com.grimidk.formicempire.classes.entities.dynasty;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.List;

import com.grimidk.formicempire.classes.constants.critter.ant.AntClass;
import com.grimidk.formicempire.classes.entities.world.Bridge;
import com.grimidk.formicempire.classes.entities.world.Hex;
import com.grimidk.formicempire.classes.entities.critter.Ant;
import com.grimidk.formicempire.classes.infrasctructure.managers.TradeManager;
import com.grimidk.formicempire.classes.constants.misc.ResourceType;
import com.grimidk.formicempire.classes.constants.dynasty.TradeMethod;
import com.grimidk.formicempire.classes.entities.services.colony.ColonyConvoyTransitService;
import com.grimidk.formicempire.classes.entities.services.colony.ColonyResourceService;
import com.grimidk.formicempire.classes.entities.services.dynasty.DynastyTradeAutomation;
import com.grimidk.formicempire.classes.infrasctructure.i18n.ColonyLogPrefixes;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameNumbers;
import com.grimidk.formicempire.classes.infrasctructure.i18n.LanguageStrings;
import com.grimidk.formicempire.classes.entities.world.Tunnel;

public class Trade {

    private final Hex origin;
    private final Hex destination;
    private final Map<ResourceType, Double> load;
    private final Map<ResourceType, Double> returnLoad;
    private final Map<AntClass, Integer> transport;
    private final List<Ant> antsOnTrip;
    private final Map<AntClass, Integer> cohortReservedAnts = new HashMap<>();
    private boolean isRecurrent;
    private boolean isBilateral;
    private TradeMethod method;
    private boolean isActive;
    
    private int totalHours;
    private int remainingHours;
    private boolean isReturning;

    private double tunnelBearingRadians;

    private Map<ResourceType, Double> pendingLoad;
    private Map<ResourceType, Double> pendingReturnLoad;
    private Map<AntClass, Integer> pendingTransport;
    private Boolean pendingRecurrent;
    private Boolean pendingIsBilateral;
    private TradeMethod pendingMethod;
    private boolean hasPendingUpdate;

    public Trade(Hex origin, Hex destination, Map<ResourceType, Double> load, Map<ResourceType, Double> returnLoad, Map<AntClass, Integer> transport, boolean isRecurrent, boolean isBilateral, TradeMethod method) {
        this.origin = origin;
        this.destination = destination;
        this.load = new HashMap<>(load);
        this.returnLoad = returnLoad != null ? new HashMap<>(returnLoad) : new HashMap<>();
        this.transport = new HashMap<>(transport);
        this.antsOnTrip = new ArrayList<>();
        this.isRecurrent = isRecurrent;
        this.isBilateral = isBilateral;
        this.method = method;
        this.isActive = true;
        this.isReturning = false;
        this.hasPendingUpdate = false;
        calculateHours();
    }

    private void calculateHours() {
        int hexDistance = getHexDistance();
        float baseHours = 168f * (1f + GameNumbers.TRADE_DISTANCE_TIME_FACTOR * Math.max(0, hexDistance - 1));

        float methodSpeed = method.getSpeedMult();
        
        float workerSpeed = GameConstants.CLASS_WORKER.getSpeedMult();
        float totalAntSpeed = 0;
        int totalAnts = 0;
        
        for (Map.Entry<AntClass, Integer> entry : transport.entrySet()) {
            totalAntSpeed += entry.getKey().getSpeedMult() * entry.getValue();
            totalAnts += entry.getValue();
        }
        
        float avgAntSpeed = (totalAnts > 0) ? (totalAntSpeed / totalAnts) : workerSpeed;
        float speedFactor = methodSpeed * (avgAntSpeed / workerSpeed);
        
        Colony originColony = origin.getColony();
        if (originColony != null && originColony.getDynasty() != null) {
            Tunnel tunnel = originColony.getDynasty().getTunnelBetween(origin, destination);
            if (tunnel != null && tunnel.isComplete()) {
                speedFactor *= 1.5f;
            }
            Bridge bridge = originColony.getDynasty().getBridgeBetween(origin, destination);
            if (bridge != null && bridge.isComplete()) {
                speedFactor *= GameNumbers.BRIDGE_SPEED_MULT;
            }
            speedFactor *= originColony.getStatsService().getLocsenseSpeedMultiplier(originColony);
            speedFactor *= originColony.getStatsService().getHeatresistSpeedMultiplier(originColony);
        }

        this.totalHours = Math.max(1, Math.round(baseHours / speedFactor));
        this.remainingHours = this.totalHours;
    }

    public boolean startTrip() {
        Colony originColony = origin.getColony();
        if (originColony == null) {
            isActive = false;
            return false;
        }

        if (antsOnTrip.isEmpty() && cohortReservedAnts.isEmpty()) {
            ColonyPopulationSummary summary = originColony.getPopulationSummary();
            if (summary != null) {
                for (Map.Entry<AntClass, Integer> entry : transport.entrySet()) {
                    if (summary.getAvailableForTrade(entry.getKey()) < entry.getValue()) {
                        if (originColony.isPlayerLoggingTarget()) {
                            originColony.logEvent(ColonyLogPrefixes.TRADE + " "
                                + String.format(LanguageStrings.get(LanguageStrings.LOG_TRADE_CANCELLED_FMT),
                                    entry.getKey().getName()));
                        }
                        isActive = false;
                        return false;
                    }
                }
                for (Map.Entry<AntClass, Integer> entry : transport.entrySet()) {
                    int needed = entry.getValue();
                    if (needed > 0) {
                        summary.reserveTrade(entry.getKey(), needed);
                        cohortReservedAnts.put(entry.getKey(), needed);
                    }
                }
                if (!cohortReservedAnts.isEmpty()) {
                    originColony.markRoleAssignmentDirty();
                }
            } else {
                for (Map.Entry<AntClass, Integer> entry : transport.entrySet()) {
                    List<Ant> colonyAnts = originColony.getAntsByClass(entry.getKey());
                    int needed = entry.getValue();
                    int availableCount = 0;
                    for (Ant ant : colonyAnts) {
                        if (ant != null && !ant.isOnTrade() && ant.isAlive()) {
                            availableCount++;
                            if (availableCount >= needed) {
                                break;
                            }
                        }
                    }
                    if (availableCount < needed) {
                        if (originColony.isPlayerLoggingTarget()) {
                            originColony.logEvent(ColonyLogPrefixes.TRADE + " "
                                + String.format(LanguageStrings.get(LanguageStrings.LOG_TRADE_CANCELLED_FMT),
                                    entry.getKey().getName()));
                        }
                        isActive = false;
                        return false;
                    }
                }

                for (Map.Entry<AntClass, Integer> entry : transport.entrySet()) {
                    List<Ant> colonyAnts = originColony.getAntsByClass(entry.getKey());
                    int needed = entry.getValue();
                    int found = 0;
                    for (Ant ant : colonyAnts) {
                        if (found >= needed) break;
                        if (ant != null && !ant.isOnTrade() && ant.isAlive()) {
                            ant.setOnTrade(true);
                            antsOnTrip.add(ant);
                            found++;
                        }
                    }
                    if (found > 0) {
                        originColony.markRoleAssignmentDirty();
                    }
                }
            }
        }

        ColonyResourceService resService = originColony.getResourceService();
        for (Map.Entry<ResourceType, Double> entry : load.entrySet()) {
            resService.consumeResource(originColony, entry.getKey(), entry.getValue());
        }

        if (!antsOnTrip.isEmpty()) {
            originColony.getConvoyTransitService().beginConvoyTransit(originColony, this);
        }
        
        this.isReturning = false;
        this.remainingHours = this.totalHours;
        return true;
    }

    public void tick() {
        if (!isActive) return;

        if (!hasSufficientLiveEscorts()) {
            cancelDueToEscortLoss();
            return;
        }

        remainingHours--;
        if (remainingHours <= 0) {
            if (!isReturning) {
                deliverLoad();
                if (isBilateral) {
                    pickupReturnLoad();
                }
                isReturning = true;
                remainingHours = totalHours;
                Colony originColony = origin.getColony();
                if (originColony != null && !antsOnTrip.isEmpty()) {
                    originColony.getConvoyTransitService().onReturnLegStarted(originColony, this);
                }
            } else {
                if (isBilateral) {
                    deliverReturnLoad();
                }

                if (hasPendingUpdate) {
                    releaseAnts();
                    applyPendingUpdate();
                } else {
                    completeReturn();
                }

                if (isRecurrent) {
                    if (!startTrip()) {
                        Colony originColony = origin.getColony();
                        if (originColony != null && originColony.isPlayerLoggingTarget()) {
                            Colony destColony = destination.getColony();
                            String destName = destColony != null ? destColony.getName() : "?";
                            originColony.logEvent(ColonyLogPrefixes.TRADE + " "
                                    + LanguageStrings.format(LanguageStrings.LOG_TRADE_ESCORT_LOSS_FMT, destName));
                        }
                    }
                } else {
                    isActive = false;
                }
            }
        }
    }

    private void deliverLoad() {
        Colony dest = destination.getColony();
        Colony originColony = origin.getColony();
        double securityFactor = computeSecurityFactor();
        if (dest == null) {
            if (originColony != null) {
                ColonyResourceService originRes = originColony.getResourceService();
                for (Map.Entry<ResourceType, Double> entry : load.entrySet()) {
                    originRes.addResource(originColony, entry.getKey(), entry.getValue() * securityFactor);
                }
            }
            return;
        }

        Map<ResourceType, Double> overflow = null;
        ColonyResourceService destRes = dest.getResourceService();
        for (Map.Entry<ResourceType, Double> entry : load.entrySet()) {
            double intended = entry.getValue() * securityFactor;
            if (intended <= 0) {
                continue;
            }
            double added = destRes.addResource(dest, entry.getKey(), intended);
            double leftover = intended - added;
            if (leftover > 0) {
                if (overflow == null) {
                    overflow = new HashMap<>();
                }
                overflow.put(entry.getKey(), leftover);
            }
        }

        if (originColony != null && originColony.isPlayerLoggingTarget()) {
            if (overflow != null && !overflow.isEmpty()) {
                returnOverflowToOrigin(originColony, overflow);
                originColony.logEvent(ColonyLogPrefixes.TRADE + " "
                        + LanguageStrings.format(LanguageStrings.LOG_TRADE_OVERFLOW_RETURN_FMT, dest.getName()));
            } else {
                String msg = ColonyLogPrefixes.TRADE + " "
                        + LanguageStrings.format(LanguageStrings.LOG_TRADE_ARRIVED_FMT, dest.getName());
                if (isRecurrent) {
                    originColony.logHistoryOnly(msg);
                } else {
                    originColony.logEvent(msg);
                }
            }
        } else if (originColony != null && overflow != null && !overflow.isEmpty()) {
            returnOverflowToOrigin(originColony, overflow);
        }
    }

    private void returnOverflowToOrigin(Colony originColony, Map<ResourceType, Double> overflow) {
        if (originColony == null || overflow == null || overflow.isEmpty()) {
            return;
        }
        ColonyResourceService originRes = originColony.getResourceService();
        for (Map.Entry<ResourceType, Double> entry : overflow.entrySet()) {
            originRes.addResource(originColony, entry.getKey(), entry.getValue());
        }
    }

    private void pickupReturnLoad() {
        Colony destColony = destination.getColony();
        if (destColony != null && !returnLoad.isEmpty()) {
            ColonyResourceService resService = destColony.getResourceService();
            for (Map.Entry<ResourceType, Double> entry : returnLoad.entrySet()) {
                resService.consumeResource(destColony, entry.getKey(), entry.getValue());
            }
            if (destColony.isPlayerLoggingTarget()) {
                String msg = ColonyLogPrefixes.TRADE + " "
                        + LanguageStrings.format(LanguageStrings.LOG_TRADE_CONVOY_RETURN_FMT,
                                origin.getColony().getName());
                if (isRecurrent) {
                    destColony.logHistoryOnly(msg);
                } else {
                    destColony.logEvent(msg);
                }
            }
        }
    }

    private void deliverReturnLoad() {
        Colony originColony = origin.getColony();
        if (originColony != null) {
            double securityFactor = computeSecurityFactor();
            ColonyResourceService originRes = originColony.getResourceService();
            for (Map.Entry<ResourceType, Double> entry : returnLoad.entrySet()) {
                originRes.addResource(originColony, entry.getKey(), entry.getValue() * securityFactor);
            }
            if (originColony.isPlayerLoggingTarget()) {
                String msg = ColonyLogPrefixes.TRADE + " "
                        + LanguageStrings.format(LanguageStrings.LOG_TRADE_BILATERAL_RETURN_FMT, returnLoad.size());
                if (isRecurrent) {
                    originColony.logHistoryOnly(msg);
                } else {
                    originColony.logEvent(msg);
                }
            }
        }
    }

    public int getHexDistance() {
        if (origin == null || destination == null) {
            return 1;
        }
        return Math.max(1, GameNumbers.axialHexDistance(origin.getQ(), origin.getR(), destination.getQ(), destination.getR()));
    }

    public double getEffectiveDangerFactor() {
        int hexDistance = getHexDistance();
        return method.getDangerFactor() + Math.max(0, hexDistance - 1) * GameNumbers.TRADE_DISTANCE_RISK_PER_HEX;
    }

    private double computeSecurityFactor() {
        Colony originColony = origin != null ? origin.getColony() : null;
        if (originColony == null) {
            return 1.0;
        }
        double totalSec = DynastyTradeAutomation.computeTotalTransportSecurity(originColony, transport);
        double dangerFactor = getEffectiveDangerFactor();
        double mitigationPercent = originColony.getStatsService()
                .getConvoySecurityMitigationPercent(originColony, totalSec, dangerFactor);
        return mitigationPercent / 100.0;
    }

    private void completeReturn() {
        if (!isRecurrent) {
            releaseAnts();
        }
    }

    private void releaseAnts() {
        Colony originColony = origin != null ? origin.getColony() : null;
        if (originColony != null && !antsOnTrip.isEmpty()) {
            originColony.getConvoyTransitService().restoreConvoyAnts(originColony, this);
        }
        if (!cohortReservedAnts.isEmpty()) {
            if (originColony != null) {
                ColonyPopulationSummary summary = originColony.getPopulationSummary();
                if (summary != null) {
                    for (Map.Entry<AntClass, Integer> entry : cohortReservedAnts.entrySet()) {
                        summary.releaseTrade(entry.getKey(), entry.getValue());
                    }
                }
                originColony.markRoleAssignmentDirty();
            }
            cohortReservedAnts.clear();
        }
        if (!antsOnTrip.isEmpty() && originColony != null) {
            originColony.markRoleAssignmentDirty();
        }
        for (Ant ant : antsOnTrip) {
            ant.setOnTrade(false);
        }
        antsOnTrip.clear();
    }

    public void bindCohortEscortsAfterMaterialization(Colony originColony) {
        if (originColony == null || cohortReservedAnts.isEmpty()) {
            return;
        }
        for (Map.Entry<AntClass, Integer> entry : cohortReservedAnts.entrySet()) {
            List<Ant> colonyAnts = originColony.getAntsByClass(entry.getKey());
            int needed = entry.getValue();
            int found = 0;
            for (Ant ant : colonyAnts) {
                if (found >= needed) {
                    break;
                }
                if (ant != null && ant.isAlive() && !ant.isOnTrade()) {
                    ant.setOnTrade(true);
                    antsOnTrip.add(ant);
                    found++;
                }
            }
        }
        cohortReservedAnts.clear();
    }

    public boolean convertMaterializedEscortsToCohort(Colony originColony) {
        if (originColony == null || antsOnTrip.isEmpty()) {
            return false;
        }
        Map<AntClass, Integer> counts = new HashMap<>(4);
        for (Ant ant : antsOnTrip) {
            if (ant != null) {
                if (ant.isAlive()) {
                    counts.merge(ant.getAntClass(), 1, Integer::sum);
                }
                ant.setOnTrade(false);
            }
        }
        antsOnTrip.clear();
        for (Map.Entry<AntClass, Integer> entry : counts.entrySet()) {
            cohortReservedAnts.merge(entry.getKey(), entry.getValue(), Integer::sum);
        }
        return !counts.isEmpty();
    }

    public void applyCohortTradeReservationsToSummary(ColonyPopulationSummary summary) {
        if (summary == null || cohortReservedAnts.isEmpty()) {
            return;
        }
        for (Map.Entry<AntClass, Integer> entry : cohortReservedAnts.entrySet()) {
            summary.reserveTrade(entry.getKey(), entry.getValue());
        }
    }

    public void cancel() {
        if (isActive) {
            if (!isReturning) {
                Colony originColony = origin.getColony();
                if (originColony != null) {
                    for (Map.Entry<ResourceType, Double> entry : load.entrySet()) {
                        originColony.getResourceService().addResource(originColony, entry.getKey(), entry.getValue());
                    }
                    Colony destColony = destination.getColony();
                    originColony.logEvent(ColonyLogPrefixes.TRADE + " "
                        + String.format(LanguageStrings.get(LanguageStrings.LOG_TRADE_ROUTE_CANCELLED_FMT),
                            destColony != null ? destColony.getName() : "?"));
                }
            }
            releaseAnts();
            isActive = false;
        }
    }

    public void purgeDeadEscorts() {
        antsOnTrip.removeIf(ant -> {
            if (ant == null || !ant.isAlive()) {
                if (ant != null) {
                    ant.setOnTrade(false);
                }
                return true;
            }
            return false;
        });
    }

    public boolean hasSufficientLiveEscorts() {
        if (transport.isEmpty()) {
            return true;
        }
        if (!cohortReservedAnts.isEmpty()) {
            Colony originColony = origin != null ? origin.getColony() : null;
            if (originColony == null) {
                return false;
            }
            for (Map.Entry<AntClass, Integer> entry : cohortReservedAnts.entrySet()) {
                if (originColony.getCasteCount(entry.getKey()) < entry.getValue()) {
                    return false;
                }
            }
            return true;
        }
        purgeDeadEscorts();
        Map<AntClass, Integer> liveCounts = new HashMap<>();
        for (Ant ant : antsOnTrip) {
            if (ant != null && ant.isAlive()) {
                liveCounts.merge(ant.getAntClass(), 1, Integer::sum);
            }
        }
        if (antsOnTrip.isEmpty()) {
            Colony originColony = origin.getColony();
            if (originColony == null) {
                return false;
            }
            if (originColony.isPopulationSummarized()) {
                ColonyPopulationSummary summary = originColony.getPopulationSummary();
                for (Map.Entry<AntClass, Integer> entry : transport.entrySet()) {
                    if (summary.getAvailableForTrade(entry.getKey()) < entry.getValue()) {
                        return false;
                    }
                }
                return true;
            }
            for (Map.Entry<AntClass, Integer> entry : transport.entrySet()) {
                int needed = entry.getValue();
                int available = 0;
                for (Ant ant : originColony.getAntsByClass(entry.getKey())) {
                    if (ant != null && ant.isAlive() && !ant.isOnTrade()) {
                        available++;
                        if (available >= needed) {
                            break;
                        }
                    }
                }
                if (available < needed) {
                    return false;
                }
            }
            return true;
        }
        for (Map.Entry<AntClass, Integer> entry : transport.entrySet()) {
            if (liveCounts.getOrDefault(entry.getKey(), 0) < entry.getValue()) {
                return false;
            }
        }
        return true;
    }

    public void cancelDueToEscortLoss() {
        if (!isActive) {
            return;
        }
        Colony originColony = origin.getColony();
        Colony destColony = destination.getColony();
        if (originColony != null) {
            if (!isReturning) {
                for (Map.Entry<ResourceType, Double> entry : load.entrySet()) {
                    originColony.getResourceService().addResource(originColony, entry.getKey(), entry.getValue());
                }
            }
            String destName = destColony != null ? destColony.getName() : "?";
            originColony.logEvent(ColonyLogPrefixes.TRADE + " "
                    + LanguageStrings.format(LanguageStrings.LOG_TRADE_ESCORT_LOSS_FMT, destName));
        }
        releaseAnts();
        isActive = false;
    }

    public void cancelDueToEscortLoss(TradeManager tradeManager) {
        cancelDueToEscortLoss();
        if (tradeManager != null) {
            tradeManager.removeTrade(this);
        }
    }

    public void setPendingUpdate(Map<ResourceType, Double> load, Map<ResourceType, Double> returnLoad, Map<AntClass, Integer> transport, boolean isRecurrent, boolean isBilateral, TradeMethod method) {
        this.pendingLoad = new HashMap<>(load);
        this.pendingReturnLoad = returnLoad != null ? new HashMap<>(returnLoad) : new HashMap<>();
        this.pendingTransport = new HashMap<>(transport);
        this.pendingRecurrent = isRecurrent;
        this.pendingIsBilateral = isBilateral;
        this.pendingMethod = method;
        this.hasPendingUpdate = true;
    }

    private void applyPendingUpdate() {
        this.load.clear();
        this.load.putAll(pendingLoad);
        this.returnLoad.clear();
        this.returnLoad.putAll(pendingReturnLoad);
        this.transport.clear();
        this.transport.putAll(pendingTransport);
        this.isRecurrent = pendingRecurrent;
        this.isBilateral = pendingIsBilateral;
        this.method = pendingMethod;
        this.hasPendingUpdate = false;
        calculateHours();
    }

    public int getRemainingHours() {
        return remainingHours;
    }

    public int getTotalHours() {
        return totalHours;
    }

    public void restoreTripState(int totalHours, int remainingHours, boolean isReturning) {
        this.totalHours = totalHours;
        this.remainingHours = remainingHours;
        this.isReturning = isReturning;
    }

    public boolean isReturning() {
        return isReturning;
    }

    public Hex getOrigin() {
        return origin;
    }

    public Hex getDestination() {
        return destination;
    }

    public Map<ResourceType, Double> getLoad() {
        return load;
    }

    public Map<ResourceType, Double> getReturnLoad() {
        return returnLoad;
    }

    public Map<AntClass, Integer> getTransport() {
        return transport;
    }

    public boolean isRecurrent() {
        return isRecurrent;
    }

    public boolean isBilateral() {
        return isBilateral;
    }

    public TradeMethod getMethod() {
        return method;
    }

    public boolean isActive() {
        return isActive;
    }

    public List<Ant> getAntsOnTrip() {
        return antsOnTrip;
    }

    public boolean containsAnt(Ant ant) {
        return ant != null && antsOnTrip.contains(ant);
    }

    public double getTunnelBearingRadians() {
        return tunnelBearingRadians;
    }

    public void initializeTunnelBearing(boolean returning) {
        this.tunnelBearingRadians = ColonyConvoyTransitService.bearingFromHexes(origin, destination, returning);
    }

    public void setActive(boolean isActive) {
        this.isActive = isActive;
    }

    public boolean hasPendingUpdate() {
        return hasPendingUpdate;
    }

    public Map<ResourceType, Double> getPendingLoad() {
        return pendingLoad;
    }

    public Map<ResourceType, Double> getPendingReturnLoad() {
        return pendingReturnLoad;
    }

    public Map<AntClass, Integer> getPendingTransport() {
        return pendingTransport;
    }

    public boolean isPendingRecurrent() {
        return pendingRecurrent != null ? pendingRecurrent : isRecurrent;
    }

    public boolean isPendingBilateral() {
        return pendingIsBilateral != null ? pendingIsBilateral : isBilateral;
    }

    public TradeMethod getPendingMethod() {
        return pendingMethod != null ? pendingMethod : method;
    }
}
