package com.grimidk.formicempire.classes.entities.services.dynasty;

import com.grimidk.formicempire.classes.constants.critter.ant.AntSpecies;
import com.grimidk.formicempire.classes.entities.dynasty.Colony;
import com.grimidk.formicempire.classes.entities.dynasty.Dynasty;
import com.grimidk.formicempire.classes.entities.world.Hex;
import com.grimidk.formicempire.classes.entities.world.Bridge;
import com.grimidk.formicempire.classes.entities.world.Tunnel;
import com.grimidk.formicempire.classes.entities.services.colony.ColonyMilitaryService;
import com.grimidk.formicempire.classes.entities.services.colony.ColonyStarterService;
import com.grimidk.formicempire.classes.infrasctructure.World;
import com.grimidk.formicempire.classes.infrasctructure.i18n.ColonyLogPrefixes;
import com.grimidk.formicempire.classes.infrasctructure.i18n.LanguageStrings;
import com.grimidk.formicempire.classes.infrasctructure.managers.TradeManager;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameNumbers;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameUnlocks;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

public final class DynastyIntegrationService {

    private DynastyIntegrationService() {
    }

    public static boolean meetsMilitaryRequirement(Dynasty overlord, Dynasty target) {
        if (overlord == null || target == null || overlord.isDefeated() || target.isDefeated()) {
            return false;
        }
        int targetPower = target.getMilitaryPower();
        if (targetPower <= 0) {
            return false;
        }
        float requiredRatio = GameNumbers.INTEGRATION_MILITARY_RATIO_REQUIRED;
        if (overlord.hasUpgrade(GameUnlocks.ASSIMILATED_SUPERCOLONY)) {
            requiredRatio *= GameNumbers.ASSIMILATED_SUPERCOLONY_INTEGRATION_MILITARY_MULT;
        }
        return overlord.getMilitaryPower() >= targetPower * requiredRatio;
    }

    public static boolean meetsReputationRequirement(Dynasty overlord, Dynasty target, World world) {
        if (overlord == null || target == null || world == null || overlord.getDiplomacyService() == null) {
            return false;
        }
        return overlord.getDiplomacyService().getEffectiveDiplomaticReputation(target, world)
                >= GameConstants.REPUTATION_FRIENDLY.getMinScore();
    }

    public static boolean canStartIntegration(Dynasty overlord, Dynasty target, World world, TradeManager tradeManager) {
        return canStartIntegration(overlord, target, world, tradeManager, false);
    }

    public static boolean canStartIntegration(
            Dynasty overlord,
            Dynasty target,
            World world,
            TradeManager tradeManager,
            boolean sandboxInstant) {
        if (overlord == null || target == null || world == null || overlord == target) {
            return false;
        }
        if (overlord.isDefeated() || target.isDefeated()) {
            return false;
        }
        if (overlord.hasActiveIntegration() || findIntegrationOverlord(world, target.getId()) != null) {
            return false;
        }
        if (target.getColonies().isEmpty()) {
            return false;
        }
        if (sandboxInstant) {
            return true;
        }
        if (!DynastyDiplomacyService.isDiplomaticallyContactable(overlord)
                || !DynastyDiplomacyService.isDiplomaticallyContactable(target)) {
            return false;
        }
        if (!DynastyDiplomacyService.hasDiplomaticDiscovery(overlord, target, world)) {
            return false;
        }
        DynastyDiplomacyService diplo = overlord.getDiplomacyService();
        if (diplo == null || diplo.isAtWarWith(target)) {
            return false;
        }
        if (!diplo.hasNonAggressionPact(target)) {
            return false;
        }
        if (!overlord.hasUpgrade(GameUnlocks.ASSIMILATED_SUPERCOLONY) && !diplo.sharesBorderWith(target, world)) {
            return false;
        }
        if (!meetsMilitaryRequirement(overlord, target)) {
            return false;
        }
        if (!meetsReputationRequirement(overlord, target, world)) {
            return false;
        }
        if (countIntegrationDiplomatCapacity(overlord) < GameNumbers.INTEGRATION_MIN_DIPLOMATS) {
            return false;
        }
        return true;
    }

    public static boolean maintainsIntegration(Dynasty overlord, Dynasty target, World world) {
        if (overlord == null || target == null || world == null || overlord.getDiplomacyService() == null) {
            return false;
        }
        if (overlord.isDefeated() || target.isDefeated()) {
            return false;
        }
        if (overlord.getIntegrationTargetDynastyId() != target.getId()) {
            return false;
        }
        DynastyDiplomacyService diplo = overlord.getDiplomacyService();
        if (diplo.isAtWarWith(target) || !diplo.hasNonAggressionPact(target)) {
            return false;
        }
        if (!overlord.hasUpgrade(GameUnlocks.ASSIMILATED_SUPERCOLONY) && !diplo.sharesBorderWith(target, world)) {
            return false;
        }
        if (!meetsMilitaryRequirement(overlord, target)) {
            return false;
        }
        if (!meetsReputationRequirement(overlord, target, world)) {
            return false;
        }
        if (countIntegrationDiplomats(overlord) < GameNumbers.INTEGRATION_MIN_DIPLOMATS) {
            return false;
        }
        return !target.getColonies().isEmpty();
    }

    public static boolean startIntegration(World world, Dynasty overlord, Dynasty target, TradeManager tradeManager) {
        return startIntegration(world, overlord, target, tradeManager, false);
    }

    public static boolean startIntegration(
            World world,
            Dynasty overlord,
            Dynasty target,
            TradeManager tradeManager,
            boolean sandboxInstant) {
        if (!canStartIntegration(overlord, target, world, tradeManager, sandboxInstant)) {
            return false;
        }
        if (sandboxInstant) {
            completeIntegration(world, overlord, target, tradeManager);
            return true;
        }
        overlord.setIntegrationTargetDynastyId(target.getId());
        overlord.setIntegrationProgressDays(0);
        overlord.setIntegrationDiplomatsManual(false);
        assignIntegrationDiplomats(overlord, countMaxAssignableIntegrationDiplomats(overlord, world, tradeManager),
                false, world, tradeManager);
        logDynastyEvent(overlord, LanguageStrings.format(
                LanguageStrings.LOG_INTEGRATION_STARTED_FMT, target.getName()));
        return true;
    }

    public static void cancelIntegration(World world, Dynasty overlord, TradeManager tradeManager, boolean playerInitiated) {
        if (overlord == null || !overlord.hasActiveIntegration()) {
            return;
        }
        int targetId = overlord.getIntegrationTargetDynastyId();
        Dynasty target = world != null ? world.findDynastyById(targetId) : null;
        clearIntegrationDiplomatDeployment(overlord);
        overlord.clearIntegration();
        String targetName = target != null ? target.getName() : LanguageStrings.get(LanguageStrings.STAT_UNKNOWN);
        if (playerInitiated) {
            logDynastyEvent(overlord, LanguageStrings.format(
                    LanguageStrings.LOG_INTEGRATION_CANCELLED_PLAYER_FMT, targetName));
        } else {
            logDynastyEvent(overlord, LanguageStrings.format(
                    LanguageStrings.LOG_INTEGRATION_CANCELLED_FMT, targetName));
        }
    }

    public static void tickIntegrationsDaily(World world, TradeManager tradeManager) {
        if (world == null) {
            return;
        }
        for (Dynasty dynasty : new ArrayList<>(world.getDynastys())) {
            if (!dynasty.hasActiveIntegration()) {
                continue;
            }
            Dynasty target = world.findDynastyById(dynasty.getIntegrationTargetDynastyId());
            reconcileIntegrationDiplomatDeployment(dynasty, world, tradeManager);
            if (target == null || !maintainsIntegration(dynasty, target, world)) {
                cancelIntegration(world, dynasty, tradeManager, false);
                continue;
            }
            dynasty.addIntegrationProgressDays(1);
            if (dynasty.getIntegrationProgressDays() >= computeTotalIntegrationDays(dynasty, target)) {
                completeIntegration(world, dynasty, target, tradeManager);
            }
        }
    }

    public static double computeTotalIntegrationMonths(Dynasty overlord, Dynasty target) {
        if (target == null || target.getColonies().isEmpty()) {
            return 0;
        }
        int colonyCount = target.getColonies().size();
        int diplomats = countIntegrationDiplomats(overlord);
        double diplomatsPerColony = diplomats / (double) colonyCount;
        return colonyCount * GameNumbers.computeIntegrationMonthsPerColony(diplomatsPerColony);
    }

    public static double computeTotalIntegrationDays(Dynasty overlord, Dynasty target) {
        return computeTotalIntegrationMonths(overlord, target) * GameNumbers.DAYS_PER_MONTH;
    }

    public static double getIntegrationProgressPercent(Dynasty overlord, Dynasty target) {
        if (overlord == null || target == null || !overlord.isIntegratingDynasty(target)) {
            return 0;
        }
        double total = computeTotalIntegrationDays(overlord, target);
        if (total <= 0) {
            return 0;
        }
        return Math.min(100.0, (overlord.getIntegrationProgressDays() / total) * 100.0);
    }

    public static int getIntegrationDaysRemaining(Dynasty overlord, Dynasty target) {
        if (overlord == null || target == null || !overlord.isIntegratingDynasty(target)) {
            return 0;
        }
        double total = computeTotalIntegrationDays(overlord, target);
        return (int) Math.ceil(Math.max(0, total - overlord.getIntegrationProgressDays()));
    }

    public static String getIntegrationEstimatedCompletionDate(World world, Dynasty overlord, Dynasty target) {
        if (world == null || overlord == null || target == null || !overlord.isIntegratingDynasty(target)) {
            return "";
        }
        int daysRemaining = getIntegrationDaysRemaining(overlord, target);
        return formatWorldDate(worldDayIndex(world) + daysRemaining);
    }

    public static int worldDayIndex(World world) {
        if (world == null) {
            return 0;
        }
        return (world.getYear() * 12 + (world.getMonth() - 1)) * GameNumbers.DAYS_PER_MONTH + (world.getDay() - 1);
    }

    public static String formatWorldDate(int worldDayIndex) {
        int dayOfMonth = (worldDayIndex % GameNumbers.DAYS_PER_MONTH) + 1;
        int monthIndex = worldDayIndex / GameNumbers.DAYS_PER_MONTH;
        int year = monthIndex / 12;
        int month = (monthIndex % 12) + 1;
        return LanguageStrings.format(
                LanguageStrings.WORLD_DATE_FMT,
                String.format("%02d", dayOfMonth),
                String.format("%02d", month),
                String.format("%04d", year));
    }

    public static Dynasty findIntegrationOverlord(World world, int targetDynastyId) {
        if (world == null || targetDynastyId <= 0) {
            return null;
        }
        for (Dynasty dynasty : world.getDynastys()) {
            if (dynasty.getIntegrationTargetDynastyId() == targetDynastyId) {
                return dynasty;
            }
        }
        return null;
    }

    public static int countTotalAvailableDiplomats(Dynasty dynasty, World world, TradeManager tradeManager) {
        return countIntegrationDiplomatCapacity(dynasty);
    }

    public static int countIntegrationDiplomatCapacity(Dynasty dynasty) {
        if (dynasty == null) {
            return 0;
        }
        int total = 0;
        for (Colony colony : listIntegrationDiplomatColonies(dynasty)) {
            total += integrationDiplomatCapacity(colony);
        }
        return total;
    }

    public static int countIntegrationDiplomats(Dynasty dynasty) {
        if (dynasty == null) {
            return 0;
        }
        int total = 0;
        for (Colony colony : dynasty.getColonies()) {
            total += colony.getIntegrationDiplomatsDeployed();
        }
        return total;
    }

    public static int countMaxAssignableIntegrationDiplomats(Dynasty dynasty, World world, TradeManager tradeManager) {
        return countIntegrationDiplomatCapacity(dynasty);
    }

    public static List<Colony> listIntegrationDiplomatColonies(Dynasty dynasty) {
        List<Colony> colonies = new ArrayList<>();
        if (dynasty == null) {
            return colonies;
        }
        for (Colony colony : dynasty.getColonies()) {
            if (colony.getAge() < 7 || !colony.hasUpgrade(GameUnlocks.ROLE_DIPLOMAT)) {
                continue;
            }
            if (integrationDiplomatCapacity(colony) > 0) {
                colonies.add(colony);
            }
        }
        return colonies;
    }

    public static void assignIntegrationDiplomats(Dynasty overlord, int requestedTotal, boolean manual,
            World world, TradeManager tradeManager) {
        if (overlord == null || world == null || tradeManager == null) {
            return;
        }
        clearIntegrationDiplomatDeployment(overlord);
        int remaining = Math.max(0, Math.min(requestedTotal, countIntegrationDiplomatCapacity(overlord)));
        List<Colony> sources = new ArrayList<>(listIntegrationDiplomatColonies(overlord));
        sources.sort(Comparator.comparingInt(DynastyIntegrationService::integrationDiplomatCapacity).reversed());
        for (Colony colony : sources) {
            if (remaining <= 0) {
                break;
            }
            int capacity = integrationDiplomatCapacity(colony);
            int deploy = Math.min(remaining, capacity);
            colony.setIntegrationDiplomatsDeployed(deploy);
            remaining -= deploy;
        }
        overlord.setIntegrationDiplomatsManual(manual);
    }

    public static void reconcileIntegrationDiplomatDeployment(Dynasty overlord, World world, TradeManager tradeManager) {
        if (overlord == null || !overlord.hasActiveIntegration() || world == null || tradeManager == null) {
            return;
        }
        int current = countIntegrationDiplomats(overlord);
        int max = countMaxAssignableIntegrationDiplomats(overlord, world, tradeManager);
        if (current > max) {
            assignIntegrationDiplomats(overlord, max, overlord.isIntegrationDiplomatsManual(), world, tradeManager);
        } else if (!overlord.isIntegrationDiplomatsManual()) {
            assignIntegrationDiplomats(overlord, max, false, world, tradeManager);
        }
    }

    public static void refreshIntegrationDiplomatDeployment(Dynasty overlord, World world, TradeManager tradeManager) {
        reconcileIntegrationDiplomatDeployment(overlord, world, tradeManager);
    }

    private static int integrationDiplomatCapacity(Colony colony) {
        if (colony == null) {
            return 0;
        }
        int assigned = colony.getAssignedRoleCount(GameConstants.ROLE_DIPLOMAT);
        int otherMissions = colony.getOutgoingColonyDiplomatMissions().values().stream()
                .mapToInt(Integer::intValue).sum()
                + colony.getOutgoingDynastyDiplomatMissions().values().stream()
                .mapToInt(Integer::intValue).sum();
        return Math.max(0, assigned - otherMissions);
    }

    private static void clearIntegrationDiplomatDeployment(Dynasty overlord) {
        if (overlord == null) {
            return;
        }
        for (Colony colony : overlord.getColonies()) {
            colony.setIntegrationDiplomatsDeployed(0);
        }
    }

    private static void completeIntegration(World world, Dynasty overlord, Dynasty target, TradeManager tradeManager) {
        List<Colony> colonies = new ArrayList<>(target.getColonies());
        AntSpecies targetSpecies = target.getSpecies();
        clearIntegrationDiplomatDeployment(overlord);
        overlord.clearIntegration();

        int inherited = overlord.inheritAssimilationsFrom(target);

        for (Colony colony : colonies) {
            if (targetSpecies != null) {
                colony.setNativeSpeciesId(targetSpecies.getId());
            }
            target.removeColony(colony);
            colony.setDynasty(overlord);
            colony.setCapital(false);
            ColonyStarterService.shared().inheritIntegratedColonyFromOverlord(overlord, colony);
            colony.setRecentlyIntegratedMonthsRemaining(GameNumbers.RECENTLY_INTEGRATED_LOYALTY_MONTHS);
            ColonyMilitaryService.refreshColonyMilitaryPower(colony);
        }

        transferTunnels(target, overlord);
        transferBridges(target, overlord);
        target.setDefeated(true);
        world.getWarService().endWarsInvolving(target);

        if (inherited > 0 && overlord.getCapital() != null) {
            overlord.getCapital().logEvent(ColonyLogPrefixes.DYNASTY + " "
                    + LanguageStrings.format(LanguageStrings.WAR_INHERITED_ASSIMILATIONS_FMT,
                            target.getName(), String.valueOf(inherited)));
        }
        logDynastyEvent(overlord, LanguageStrings.format(
                LanguageStrings.LOG_INTEGRATION_COMPLETED_FMT, target.getName()));
        if (overlord.isPlayer()) {
            overlord.addPendingIntegrationCompletedAlert(target.getId());
        }
        ColonyMilitaryService.refreshDynastyMilitaryPower(overlord);
        ColonyMilitaryService.refreshDynastyMilitaryPower(target);
        if (overlord.getCapital() == null) {
            overlord.promoteNewCapital();
        }
    }

    private static void transferTunnels(Dynasty from, Dynasty to) {
        if (from == null || to == null) {
            return;
        }
        for (Tunnel tunnel : new ArrayList<>(from.getTunnels())) {
            to.addTunnel(tunnel);
        }
        from.getTunnels().clear();
    }

    private static void transferBridges(Dynasty from, Dynasty to) {
        if (from == null || to == null) {
            return;
        }
        for (Bridge bridge : new ArrayList<>(from.getBridges())) {
            to.addBridge(bridge);
        }
        from.getBridges().clear();
    }

    public static List<Dynasty> listIntegrationCandidates(Dynasty overlord, World world) {
        List<Dynasty> candidates = new ArrayList<>();
        if (overlord == null || world == null) {
            return candidates;
        }
        for (Dynasty other : world.getDynastys()) {
            if (other != overlord && other.isActiveForDiplomacy()) {
                candidates.add(other);
            }
        }
        DynastyDiplomacyService diplo = overlord.getDiplomacyService();
        if (diplo != null) {
            Set<Dynasty> bordering = diplo.computeBorderingDynasties(world);
            candidates.sort(Comparator
                    .comparingInt((Dynasty d) -> bordering.contains(d) ? 0 : 1)
                    .thenComparingInt(Dynasty::getMilitaryPower));
        }
        return candidates;
    }

    private static void logDynastyEvent(Dynasty dynasty, String message) {
        if (dynasty == null || message == null) {
            return;
        }
        Colony capital = dynasty.getCapital();
        if (capital != null) {
            capital.logEvent(ColonyLogPrefixes.DYNASTY + " " + message);
        }
    }
}
