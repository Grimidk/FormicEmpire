package com.grimidk.formicempire.classes.entities.services.dynasty;

import com.grimidk.formicempire.classes.entities.services.colony.ColonyLabourService;
import com.grimidk.formicempire.classes.entities.services.colony.ColonyMilitaryService;
import com.grimidk.formicempire.classes.entities.services.colony.ColonyStarterService;
import com.grimidk.formicempire.classes.entities.services.colony.ColonyStatsService;
import com.grimidk.formicempire.classes.entities.services.shared.HexWaterCrossing;
import com.grimidk.formicempire.classes.constants.dynasty.AiPersonality;
import com.grimidk.formicempire.classes.constants.misc.ResourceType;
import com.grimidk.formicempire.classes.constants.unlocks.Assimilation;
import com.grimidk.formicempire.classes.entities.dynasty.CrossDynastyTradeProposal;
import com.grimidk.formicempire.classes.entities.dynasty.Colony;
import com.grimidk.formicempire.classes.entities.dynasty.Dynasty;
import com.grimidk.formicempire.classes.entities.world.Bridge;
import com.grimidk.formicempire.classes.entities.world.Hex;
import com.grimidk.formicempire.classes.entities.world.Tunnel;
import com.grimidk.formicempire.classes.infrasctructure.World;
import com.grimidk.formicempire.classes.infrasctructure.managers.TradeManager;
import com.grimidk.formicempire.classes.infrasctructure.i18n.ColonyLogPrefixes;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameNumbers;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameUnlocks;
import com.grimidk.formicempire.classes.infrasctructure.i18n.LanguageStrings;
import com.grimidk.formicempire.classes.infrasctructure.util.GameRandom;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class DynastyAiService {

    private static final int LOYALTY_MISSION_THRESHOLD = GameConstants.REPUTATION_CORDIAL.getMinScore();
    private static final int REPUTATION_MISSION_TARGET = GameConstants.REPUTATION_FRIENDLY.getMinScore();

    public void runDailyAi(Dynasty dynasty, World world, TradeManager tradeManager) {
        if (dynasty == null || dynasty.isPlayer() || dynasty.isDefeated()) {
            return;
        }
        if (world == null) {
            return;
        }

        ensureDiplomatStaff(dynasty);
        ensureSpyStaff(dynasty);
        ensureBreederStaff(dynasty);
        runDiplomaticMissions(dynasty, world, tradeManager);
        runSpyMissions(dynasty, world);
        runWarConsideration(dynasty, world, tradeManager);
        runCrossDynastyTrade(dynasty, world, tradeManager);
        runIntegrationAttempts(dynasty, world, tradeManager);
        runAssimilationSelection(dynasty);
        runInfrastructure(dynasty, world);
        runAbilities(dynasty, world);
    }

    private void ensureDiplomatStaff(Dynasty dynasty) {
        if (!dynasty.hasUpgrade(GameUnlocks.ROLE_DIPLOMAT)) {
            return;
        }
        Colony capital = dynasty.getCapital();
        for (Colony colony : dynasty.getColonies()) {
            if (colony.getAge() < 7 || colony.getPrincesses().isEmpty()) {
                continue;
            }
            int desired = colony == capital ? Math.min(2, colony.getPrincesses().size()) : 1;
            if (colony.getAssignedRoleCount(GameConstants.ROLE_DIPLOMAT) < desired) {
                colony.setAssignedRoleCount(GameConstants.ROLE_DIPLOMAT, desired);
            }
        }
    }

    private void ensureSpyStaff(Dynasty dynasty) {
        if (!dynasty.hasUpgrade(GameUnlocks.ROLE_SPY)) {
            return;
        }
        Colony capital = dynasty.getCapital();
        for (Colony colony : dynasty.getColonies()) {
            if (colony.getAge() < 7 || colony.getPrincesses().isEmpty()) {
                continue;
            }
            int princesses = colony.getPrincesses().size();
            int diplomats = colony.getAssignedRoleCount(GameConstants.ROLE_DIPLOMAT);
            int breeders = colony.getAssignedRoleCount(GameConstants.ROLE_BREEDER);
            int reserved = diplomats + breeders;
            int room = Math.max(0, princesses - reserved);
            if (room <= 0) {
                continue;
            }
            int desired = colony == capital ? Math.min(2, room) : Math.min(1, room);
            if (colony.getAssignedRoleCount(GameConstants.ROLE_SPY) < desired) {
                colony.setAssignedRoleCount(GameConstants.ROLE_SPY, desired);
            }
        }
    }

    private void runSpyMissions(Dynasty dynasty, World world) {
        DynastyIntelligenceService intel = dynasty.getIntelligenceService();
        DynastyDiplomacyService diplo = dynasty.getDiplomacyService();
        if (intel == null || diplo == null || !intel.hasSpyRole()) {
            return;
        }

        int maxAbroad = intel.maxSpiesAbroadWhileKeepingCiParity();
        int deployed = intel.countDeployedSpies();
        if (deployed > maxAbroad) {
            recallExcessSpies(dynasty, intel, diplo, world, deployed - maxAbroad);
            deployed = intel.countDeployedSpies();
        }

        Set<Dynasty> bordering = diplo.computeBorderingDynasties(world);
        List<Dynasty> disliked = new ArrayList<>();
        Map<Dynasty, Integer> repMap = new IdentityHashMap<>();
        for (Dynasty other : world.getDynastys()) {
            if (other == null || other == dynasty || !other.isActiveForDiplomacy()) {
                continue;
            }
            if (!DynastyDiplomacyService.hasDiplomaticDiscovery(dynasty, other, world)) {
                continue;
            }
            int rep = diplo.getEffectiveDiplomaticReputation(other, world, bordering.contains(other));
            if (rep < GameConstants.REPUTATION_NEUTRAL.getMinScore()) {
                disliked.add(other);
                repMap.put(other, rep);
            }
        }
        disliked.sort(Comparator.comparingInt(other -> repMap.getOrDefault(other, 0)));

        for (Dynasty other : disliked) {
            if (deployed >= maxAbroad) {
                break;
            }
            int current = intel.countSpiesToward(other);
            int roomToTarget = Math.max(0, intel.getMaxSpiesPerTarget() - current);
            int roomAbroad = maxAbroad - deployed;
            int available = intel.countDynastyWideAvailableSpies();
            int toAdd = Math.min(roomToTarget, Math.min(roomAbroad, available));
            if (toAdd <= 0) {
                continue;
            }
            int targetTotal = current + toAdd;
            intel.assignSpiesToward(other, targetTotal, world);
            deployed = intel.countDeployedSpies();
            if (toAdd > 0) {
                logDynastyEvent(dynasty, LanguageStrings.format(
                        LanguageStrings.LOG_AI_SPY_DYNASTY_FMT, toAdd, other.getName()));
            }
        }
    }

    private void recallExcessSpies(
            Dynasty dynasty,
            DynastyIntelligenceService intel,
            DynastyDiplomacyService diplo,
            World world,
            int excess) {
        if (excess <= 0 || world == null || dynasty == null) {
            return;
        }
        Set<Dynasty> bordering = diplo.computeBorderingDynasties(world);
        List<Dynasty> targets = new ArrayList<>();
        Map<Dynasty, Integer> repMap = new IdentityHashMap<>();
        for (Dynasty other : world.getDynastys()) {
            if (other == null || other == dynasty) {
                continue;
            }
            if (intel.countSpiesToward(other) > 0) {
                targets.add(other);
                repMap.put(other, diplo.getEffectiveDiplomaticReputation(other, world, bordering.contains(other)));
            }
        }
        targets.sort(Comparator
                .comparingInt((Dynasty other) -> repMap.getOrDefault(other, 0))
                .reversed());
        int remaining = excess;
        for (Dynasty other : targets) {
            if (remaining <= 0) {
                break;
            }
            int current = intel.countSpiesToward(other);
            if (current <= 0) {
                continue;
            }
            int reduce = Math.min(current, remaining);
            intel.assignSpiesToward(other, current - reduce, world);
            remaining -= reduce;
        }
    }

    private void ensureBreederStaff(Dynasty dynasty) {
        if (!dynasty.hasUpgrade(GameUnlocks.ROLE_BREEDER)) {
            return;
        }
        int minBreeders = GameNumbers.AI_MIN_BREEDERS_FOR_FLIGHT;
        for (Colony colony : dynasty.getColonies()) {
            if (colony.getAge() < 7) {
                continue;
            }
            int princesses = colony.getPrincesses().size();
            if (princesses <= 0) {
                continue;
            }
            int breeders = colony.getAssignedRoleCount(GameConstants.ROLE_BREEDER);
            if (breeders >= minBreeders) {
                continue;
            }
            int desired = Math.min(princesses, Math.max(minBreeders, princesses / 2));
            colony.setAssignedRoleCount(GameConstants.ROLE_BREEDER, desired);
        }
    }

    private void runDiplomaticMissions(Dynasty dynasty, World world, TradeManager tradeManager) {
        DynastyDiplomacyService diplo = dynasty.getDiplomacyService();
        if (diplo == null) {
            return;
        }

        for (Colony colony : dynasty.getColonies()) {
            if (colony.getAge() < 7) {
                continue;
            }
            int loyalty = colony.getEffectiveLoyalty(tradeManager, world);
            if (loyalty >= LOYALTY_MISSION_THRESHOLD) {
                continue;
            }
            Colony from = diplo.pickDiplomatSourceColony(colony);
            if (from == null || !diplo.canSendDiplomatsToColony(from, colony, tradeManager, world)) {
                continue;
            }
            int max = Math.min(
                    diplo.countAvailableDiplomats(from),
                    diplo.getMaxDiplomatsForColonyMission());
            int sent = diplo.sendDiplomatsToColony(from, colony, max, tradeManager, world);
            if (sent > 0) {
                int gain = sent * diplo.getDiplomatStabilityGainPerAnt();
                colony.logEvent(ColonyLogPrefixes.DYNASTY + " "
                        + LanguageStrings.format(LanguageStrings.LOG_AI_DIPLOMAT_COLONY_FMT,
                                sent, colony.getName(), gain));
            }
        }

        Set<Dynasty> bordering = diplo.computeBorderingDynasties(world);
        List<Dynasty> others = new ArrayList<>();
        Map<Dynasty, Integer> repMap = new IdentityHashMap<>();
        for (Dynasty other : world.getDynastys()) {
            if (other == null || other == dynasty || !other.isActiveForDiplomacy()) {
                continue;
            }
            if (!DynastyDiplomacyService.hasDiplomaticDiscovery(dynasty, other, world)) {
                continue;
            }
            others.add(other);
            repMap.put(other, diplo.getEffectiveDiplomaticReputation(other, world, bordering.contains(other)));
        }
        others.sort(Comparator
                .comparingInt((Dynasty other) -> bordering.contains(other) ? 0 : 1)
                .thenComparingInt(other -> repMap.getOrDefault(other, 0)));

        for (Dynasty other : others) {
            if (diplo.canRequestNonAggressionPact(other, world)) {
                diplo.requestNonAggressionPact(other, world);
                if (diplo.hasNonAggressionPact(other)) {
                    logDynastyEvent(dynasty, LanguageStrings.format(LanguageStrings.LOG_AI_PACT_FMT, other.getName()));
                }
                continue;
            }
            if (tryAiGeneticExchange(dynasty, diplo, other, world)) {
                continue;
            }
            int effectiveRep = repMap.getOrDefault(other, GameNumbers.DEFAULT_DIPLOMATIC_REPUTATION);
            if (effectiveRep >= REPUTATION_MISSION_TARGET) {
                continue;
            }
            Colony from = diplo.pickDiplomatSourceColony();
            if (from == null || !diplo.canSendDiplomatsToDynasty(from, other, world)) {
                continue;
            }
            int max = Math.min(
                    diplo.countAvailableDiplomats(from),
                    diplo.getMaxDiplomatsForDynastyMission());
            int sent = diplo.sendDiplomatsToDynasty(from, other, max, world);
            if (sent > 0) {
                int gain = sent * diplo.getDiplomatStabilityGainPerAnt();
                logDynastyEvent(dynasty, LanguageStrings.format(LanguageStrings.LOG_AI_DIPLOMAT_DYNASTY_FMT,
                        sent, other.getName(), gain));
            }
        }
    }

    private boolean tryAiGeneticExchange(Dynasty dynasty, DynastyDiplomacyService diplo, Dynasty other, World world) {
        if (!diplo.canOfferGeneticExchange(other, world)) {
            return false;
        }
        if (diplo.offerGeneticExchange(other, world)) {
            logDynastyEvent(dynasty, LanguageStrings.format(LanguageStrings.LOG_AI_GENETIC_EXCHANGE_FMT, other.getName()));
            return true;
        }
        return false;
    }

    private void runWarConsideration(Dynasty dynasty, World world, TradeManager tradeManager) {
        if (dynasty.isAtWar()) {
            return;
        }
        DynastyDiplomacyService diplo = dynasty.getDiplomacyService();
        if (diplo == null) {
            return;
        }
        boolean hasSpace = hasColonizableExpansionSpace(dynasty, world);
        AiPersonality personality = dynasty.getAiPersonality();
        if (hasSpace && personality != AiPersonality.MILITARIST) {
            return;
        }

        Set<Dynasty> bordering = diplo.computeBorderingDynasties(world);
        List<Dynasty> candidates = new ArrayList<>();
        for (Dynasty other : world.getDynastys()) {
            if (other == dynasty || !other.isActiveForDiplomacy()) {
                continue;
            }
            if (!bordering.contains(other)) {
                continue;
            }
            if (!diplo.canDeclareWar(other, world)) {
                continue;
            }
            candidates.add(other);
        }
        if (candidates.isEmpty()) {
            return;
        }

        Dynasty target = null;
        double bestChance = 0;
        for (Dynasty other : candidates) {
            double chance = ColonyMilitaryService.computeAiWarDeclarationChance(
                    dynasty.getMilitaryPower(),
                    other.getMilitaryPower(),
                    diplo.getEffectiveDiplomaticReputation(other, world, true));
            chance *= warChanceMultiplier(personality);
            if (chance > bestChance) {
                bestChance = chance;
                target = other;
            }
        }
        if (target == null || bestChance <= 0 || GameRandom.nextDouble() >= bestChance) {
            return;
        }

        diplo.declareWar(target, world, tradeManager);
        logDynastyEvent(dynasty, LanguageStrings.format(LanguageStrings.LOG_AI_DECLARE_WAR_FMT, target.getName()));
    }

    private static double warChanceMultiplier(AiPersonality personality) {
        if (personality == AiPersonality.MILITARIST) {
            return GameNumbers.AI_MILITARIST_WAR_CHANCE_MULT;
        }
        if (personality == AiPersonality.PACIFIST) {
            return GameNumbers.AI_PACIFIST_WAR_CHANCE_MULT;
        }
        return 1.0;
    }

    private boolean hasColonizableExpansionSpace(Dynasty dynasty, World world) {
        int waterRange = HexWaterCrossing.waterCrossRange(dynasty);
        for (Colony colony : dynasty.getColonies()) {
            Hex hex = world.getHexOfColony(colony);
            if (hex == null) {
                continue;
            }
            for (Hex neighbor : HexWaterCrossing.colonizableLandHexes(hex, waterRange, dynasty)) {
                Colony existing = neighbor.getColony();
                if (existing == null) {
                    return true;
                }
                if (ColonyStarterService.isReclaimableDeadColony(existing)) {
                    return true;
                }
            }
        }
        return false;
    }

    private void runCrossDynastyTrade(Dynasty dynasty, World world, TradeManager tradeManager) {
        if (!dynasty.hasUpgrade(GameUnlocks.ABILITY_TRADE) || !dynasty.hasUpgrade(GameUnlocks.ROLE_COURIER)) {
            return;
        }
        if (world == null || tradeManager == null) {
            return;
        }

        dynasty.bindTradeManager(tradeManager);
        DynastyTradeService tradeService = dynasty.getTradeService();
        DynastyDiplomacyService diplo = dynasty.getDiplomacyService();
        if (tradeService == null || diplo == null) {
            return;
        }

        diplo.processIncomingTradeProposals(world, tradeManager);

        for (Colony localColony : dynasty.getColonies()) {
            if (localColony.getAge() < 7 || !localColony.isAutomationEnabled()) {
                continue;
            }
            Hex localHex = world.getHexOfColony(localColony);
            if (localHex == null) {
                continue;
            }

            for (Colony neighbor : tradeService.getNeighborColonies(world, localColony)) {
                Dynasty otherDynasty = neighbor.getDynasty();
                if (otherDynasty == null || otherDynasty == dynasty || !DynastyDiplomacyService.isDiplomaticallyContactable(otherDynasty)) {
                    continue;
                }
                if (tradeService.findTrade(localColony, neighbor) != null
                        || tradeService.findTrade(neighbor, localColony) != null) {
                    continue;
                }
                if (!diplo.canParticipateInCrossDynastyTrade(otherDynasty, localColony, world)) {
                    continue;
                }

                Map<ResourceType, Double> offerLoad = DynastyTradeAutomation.computeOutboundLoad(localColony, neighbor);
                if (!offerLoad.isEmpty()
                        && diplo.canNpcProposeTradeOffer(otherDynasty, world)
                        && diplo.proposeCrossDynastyTrade(
                                localColony, neighbor, CrossDynastyTradeProposal.Kind.OFFER, world, tradeManager)
                                != DynastyDiplomacyService.TradeProposalResult.FAILED) {
                    return;
                }

                Map<ResourceType, Double> requestLoad = DynastyTradeAutomation.computeOutboundLoad(neighbor, localColony);
                if (!requestLoad.isEmpty()
                        && diplo.canNpcProposeTradeRequest(otherDynasty, world)
                        && diplo.proposeCrossDynastyTrade(
                                localColony, neighbor, CrossDynastyTradeProposal.Kind.REQUEST, world, tradeManager)
                                != DynastyDiplomacyService.TradeProposalResult.FAILED) {
                    return;
                }
            }
        }

        Colony capital = dynasty.getCapital();
        if (capital == null || !diplo.meetsTradeLoyaltyRequirement(capital)) {
            return;
        }
        for (Dynasty otherDynasty : world.getDynastys()) {
            if (otherDynasty == null || otherDynasty == dynasty
                    || !DynastyDiplomacyService.isDiplomaticallyContactable(otherDynasty)) {
                continue;
            }
            if (diplo.proposeNonEssentialCapitalTradeOffer(otherDynasty, world, tradeManager)
                    != DynastyDiplomacyService.TradeProposalResult.FAILED) {
                return;
            }
        }
    }

    private void runInfrastructure(Dynasty dynasty, World world) {
        if (dynasty.getColonies().size() < 2) {
            return;
        }
        boolean autoTunnels = dynasty.hasUpgrade(GameUnlocks.ABILITY_AUTO_TUNNELS);
        if (autoTunnels) {
            for (Colony colony : dynasty.getColonies()) {
                if (colony != null && colony.getAge() >= 7 && !colony.isAutoTunnelsEnabled()) {
                    colony.setAutoTunnelsEnabled(true);
                }
            }
        }

        boolean canDig = dynasty.hasUpgrade(GameUnlocks.ROLE_BORER) || dynasty.hasUpgrade(GameUnlocks.ROLE_ENGINEER);
        if (!canDig) {
            return;
        }

        if (dynasty.hasUpgrade(GameUnlocks.ABILITY_TUNNELS)) {
            boolean anyTunnelActive = false;
            for (Colony colony : dynasty.getColonies()) {
                if (colony != null && colony.getCurrentTunnelProject() != null) {
                    anyTunnelActive = true;
                    break;
                }
            }
            if (!anyTunnelActive) {
                tryStartDynastyTunnel(dynasty, world);
            }
        }

        if (dynasty.hasUpgrade(GameUnlocks.ABILITY_BRIDGES)) {
            boolean anyBridgeActive = false;
            for (Colony colony : dynasty.getColonies()) {
                if (colony != null && colony.getCurrentBridgeProject() != null) {
                    anyBridgeActive = true;
                    break;
                }
            }
            if (!anyBridgeActive) {
                tryStartDynastyBridge(dynasty, world);
            }
        }
    }

    private void tryStartDynastyTunnel(Dynasty dynasty, World world) {
        Colony capital = dynasty.getCapital();
        if (capital != null && tryStartTunnelFromColony(dynasty, world, capital)) {
            return;
        }
        for (Colony colony : dynasty.getColonies()) {
            if (colony != null && colony != capital && tryStartTunnelFromColony(dynasty, world, colony)) {
                return;
            }
        }
    }

    private boolean tryStartTunnelFromColony(Dynasty dynasty, World world, Colony colony) {
        if (colony.getAge() < 7 || colony.getCurrentTunnelProject() != null) {
            return false;
        }
        Hex originHex = world.getHexOfColony(colony);
        if (originHex == null || dynasty.hasIncompleteTunnelAt(originHex)) {
            return false;
        }
        for (Hex neighbor : originHex.getAdjacentNeighbors()) {
            if (neighbor == null || neighbor.getColony() == null || neighbor.getColony().getDynasty() != dynasty) {
                continue;
            }
            if (dynasty.getTunnelBetween(originHex, neighbor) != null || dynasty.hasIncompleteTunnelAt(neighbor)) {
                continue;
            }
            ensureProjectDiggerStaff(colony);
            Tunnel tunnel = new Tunnel(originHex, neighbor, ColonyStatsService.getTunnelWorkRequired(dynasty));
            dynasty.addTunnel(tunnel);
            colony.setCurrentTunnelProject(tunnel);
            return true;
        }
        return false;
    }

    private void tryStartDynastyBridge(Dynasty dynasty, World world) {
        Colony capital = dynasty.getCapital();
        if (capital != null && tryStartBridgeFromColony(dynasty, world, capital)) {
            return;
        }
        for (Colony colony : dynasty.getColonies()) {
            if (colony != null && colony != capital && tryStartBridgeFromColony(dynasty, world, colony)) {
                return;
            }
        }
    }

    private boolean tryStartBridgeFromColony(Dynasty dynasty, World world, Colony colony) {
        if (colony.getAge() < 7 || colony.getCurrentBridgeProject() != null) {
            return false;
        }
        Hex originHex = world.getHexOfColony(colony);
        if (originHex == null || dynasty.hasIncompleteBridgeAt(originHex)) {
            return false;
        }
        for (Hex target : HexWaterCrossing.bridgeableLandHexes(originHex, dynasty)) {
            if (target == null || target.getColony() == null || target.getColony().getDynasty() != dynasty) {
                continue;
            }
            if (dynasty.getBridgeBetween(originHex, target) != null || dynasty.hasIncompleteBridgeAt(target)) {
                continue;
            }
            ensureProjectDiggerStaff(colony);
            int distance = Math.max(2, GameNumbers.axialHexDistance(
                    originHex.getQ(), originHex.getR(), target.getQ(), target.getR()));
            Bridge bridge = new Bridge(originHex, target, ColonyStatsService.getBridgeWorkRequired(dynasty, distance));
            dynasty.addBridge(bridge);
            colony.setCurrentBridgeProject(bridge);
            return true;
        }
        return false;
    }

    private static void ensureProjectDiggerStaff(Colony colony) {
        if (colony.hasUpgrade(GameUnlocks.ROLE_BORER)
                && !colony.getMajors().isEmpty()
                && colony.getAssignedRoleCount(GameConstants.ROLE_BORER) <= 0) {
            colony.setAssignedRoleCount(GameConstants.ROLE_BORER, 1);
        } else if (colony.hasUpgrade(GameUnlocks.ROLE_ENGINEER)
                && !colony.getWorkers().isEmpty()
                && colony.getAssignedRoleCount(GameConstants.ROLE_ENGINEER) <= 0) {
            colony.setAssignedRoleCount(GameConstants.ROLE_ENGINEER, 1);
        }
    }

    private void runAbilities(Dynasty dynasty, World world) {
        int colonyCount = dynasty.getColonies().size();
        boolean expanding = colonyCount < dynasty.getAiExpansionColonyTarget();

        if (dynasty.hasUpgrade(GameUnlocks.ABILITY_MASS_FLIGHT) && expanding) {
            int massCost = dynasty.getMassNuptialFlightCost();
            if (dynasty.getResearchPoints() >= massCost * 2L && colonyCount >= 3) {
                dynasty.runMassNuptialFlight(world);
                return;
            }
        }

        runCreatineDietIfNeeded(dynasty);

        if (dynasty.hasUpgrade(GameUnlocks.ABILITY_PHEROMONE_STORM)) {
            for (Colony colony : dynasty.getColonies()) {
                if (colony == null || colony.getAge() < 7 || colony.isPheromoneStormActive()) {
                    continue;
                }
                if (colony.getEffectiveLoyalty(null, world) < LOYALTY_MISSION_THRESHOLD) {
                    colony.activatePheromoneStorm();
                }
            }
        }

        if (expanding
                && dynasty.hasUpgrade(GameUnlocks.ABILITY_FORCED_FLIGHT)
                && dynasty.getForcedFlightCooldownDays() <= 0) {
            int waterRange = HexWaterCrossing.waterCrossRange(dynasty);
            Colony flightOrigin = pickForcedFlightOrigin(dynasty, world, waterRange);
            if (flightOrigin != null) {
                Hex originHex = world.getHexOfColony(flightOrigin);
                if (originHex != null) {
                    int costBefore = flightOrigin.getResearchPoints();
                    flightOrigin.forceNuptialFlight(world, originHex);
                    if (flightOrigin.getResearchPoints() < costBefore) {
                        dynasty.setForcedFlightCooldownDays(GameNumbers.AI_FORCED_FLIGHT_COOLDOWN_DAYS);
                    }
                }
            }
        }
    }

    private Colony pickForcedFlightOrigin(Dynasty dynasty, World world, int waterRange) {
        Colony capital = dynasty.getCapital();
        if (isForcedFlightCandidate(capital, world, waterRange)) {
            return capital;
        }
        for (Colony colony : dynasty.getColonies()) {
            if (colony != capital && isForcedFlightCandidate(colony, world, waterRange)) {
                return colony;
            }
        }
        return null;
    }

    private static boolean isForcedFlightCandidate(Colony colony, World world, int waterRange) {
        if (colony == null || colony.getAge() < 7 || !colony.hasUpgrade(GameUnlocks.ABILITY_FORCED_FLIGHT)) {
            return false;
        }
        if (colony.getResearchPoints() < colony.getNuptialFlightCost() * 2L) {
            return false;
        }
        if (!ColonyLabourService.meetsNuptialRequirements(colony)) {
            return false;
        }
        Hex hex = world.getHexOfColony(colony);
        if (hex == null) {
            return false;
        }
        for (Hex neighbor : HexWaterCrossing.colonizableLandHexes(hex, waterRange, colony.getDynasty())) {
            Colony existing = neighbor.getColony();
            if (existing == null || ColonyStarterService.isReclaimableDeadColony(existing)) {
                return true;
            }
        }
        return false;
    }

    private void runCreatineDietIfNeeded(Dynasty dynasty) {
        if (!dynasty.hasUpgrade(GameUnlocks.ABILITY_CREATINE_DIET)) {
            return;
        }
        boolean atWar = dynasty.isAtWar();
        int proteinCost = GameNumbers.CREATINE_DIET_PROTEIN_COST;
        for (Colony colony : dynasty.getColonies()) {
            if (colony.getAge() < 7 || colony.isCreatineDietActive()) {
                continue;
            }
            if (colony.getProtein() < proteinCost + 50) {
                continue;
            }
            boolean warBoost = atWar && colony.getProtein() >= proteinCost + 250;
            if (!warBoost && !isUnderFoodStress(colony)) {
                continue;
            }
            if (colony.activateCreatineDiet()) {
                return;
            }
        }
    }

    private boolean isUnderFoodStress(Colony colony) {
        ColonyStatsService stats = colony.getStatsService();
        int waterCap = stats.getWaterCapacity(colony);
        if (waterCap > 0 && colony.getWaterPrecise() / waterCap < 0.2) {
            return true;
        }
        if (!colony.canEatFungi() && colony.canEatMeat()) {
            int proteinCap = stats.getProteinCapacity(colony);
            return proteinCap > 0 && colony.getProteinPrecise() / proteinCap < GameNumbers.AI_CREATINE_FOOD_STRESS_RATIO;
        }
        int mushroomCap = stats.getMushroomsCapacity(colony);
        if (mushroomCap <= 0) {
            return false;
        }
        return colony.getMushroomsPrecise() / mushroomCap < GameNumbers.AI_CREATINE_FOOD_STRESS_RATIO;
    }

    private void runAssimilationSelection(Dynasty dynasty) {
        if (dynasty == null
                || !dynasty.hasUpgrade(GameUnlocks.ABILITY_ASSIMILATION)
                || !dynasty.hasUpgrade(GameUnlocks.ROLE_RESEARCHER)
                || dynasty.getCurrentAssimilation() != null) {
            return;
        }
        Assimilation best = null;
        int bestScore = Integer.MIN_VALUE;
        for (Assimilation assimilation : GameUnlocks.getAssimilations()) {
            if (GameUnlocks.isAssimilationAvailable(dynasty, assimilation)) {
                int score = scoreAssimilation(dynasty, assimilation);
                if (score > bestScore) {
                    bestScore = score;
                    best = assimilation;
                }
            }
        }
        if (best != null) {
            dynasty.setCurrentAssimilation(best);
            dynasty.setAssimilationProgress(0);
        }
    }

    private static int scoreAssimilation(Dynasty dynasty, Assimilation assimilation) {
        if (assimilation == GameUnlocks.ASSIMILATION_OMNI) {
            return 100;
        }
        if (assimilation == GameUnlocks.ASSIMILATION_PHARAOH) {
            return 90;
        }
        if (assimilation == GameUnlocks.ASSIMILATION_LEAFCUTTER) {
            return dynasty.canEatFungi() ? 85 : 55;
        }
        if (assimilation == GameUnlocks.ASSIMILATION_GRANARY) {
            return !dynasty.canEatFungi() ? 82 : 65;
        }
        if (assimilation == GameUnlocks.ASSIMILATION_TRAPJAW
                || assimilation == GameUnlocks.ASSIMILATION_FIREVENOM
                || assimilation == GameUnlocks.ASSIMILATION_DEADLYVENOM
                || assimilation == GameUnlocks.ASSIMILATION_SWARMING) {
            return dynasty.getAiPersonality() == AiPersonality.MILITARIST ? 80 : 70;
        }
        if (assimilation == GameUnlocks.ASSIMILATION_RAFTING) {
            return 68;
        }
        if (assimilation == GameUnlocks.ASSIMILATION_MARAUDER) {
            return !dynasty.hasUpgrade(GameUnlocks.TYPE_MAJOR) ? 88 : 20;
        }
        return 50;
    }

    private void runIntegrationAttempts(Dynasty dynasty, World world, TradeManager tradeManager) {
        if (dynasty == null || dynasty.isPlayer() || dynasty.hasActiveIntegration()) {
            return;
        }
        for (Dynasty other : DynastyIntegrationService.listIntegrationCandidates(dynasty, world)) {
            if (DynastyIntegrationService.canStartIntegration(dynasty, other, world, tradeManager)) {
                DynastyIntegrationService.startIntegration(world, dynasty, other, tradeManager);
                return;
            }
        }
    }

    private static void logDynastyEvent(Dynasty dynasty, String message) {
        Colony logColony = dynasty.getCapital();
        if (logColony == null && !dynasty.getColonies().isEmpty()) {
            logColony = dynasty.getColonies().get(0);
        }
        if (logColony != null) {
            logColony.logEvent(ColonyLogPrefixes.DYNASTY + " " + message);
        }
    }
}
