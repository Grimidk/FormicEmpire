package com.grimidk.formicempire.classes.infrasctructure.managers;

import com.grimidk.formicempire.classes.constants.unlocks.Upgrade;
import com.grimidk.formicempire.classes.constants.unlocks.Synergy;
import com.grimidk.formicempire.classes.constants.dynasty.Rank;
import com.grimidk.formicempire.classes.entities.dynasty.Colony;
import com.grimidk.formicempire.classes.entities.dynasty.Dynasty;
import com.grimidk.formicempire.classes.entities.world.Hex;
import com.grimidk.formicempire.classes.entities.services.colony.AntModService;
import com.grimidk.formicempire.classes.entities.services.shared.TriggerProgressService;
import com.grimidk.formicempire.classes.infrasctructure.Engine;
import com.grimidk.formicempire.classes.infrasctructure.World;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameNumbers;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameUnlocks;
import com.grimidk.formicempire.classes.infrasctructure.i18n.LanguageStrings;

import javax.swing.*;
import java.util.ArrayList;
import java.util.List;

public class TriggerManager {

    private final World world;
    private Colony playerColony;
    private final Engine engine;
    
    private final List<TriggerListener> listeners = new ArrayList<>();
    private boolean colonyDeathFired = false;
    private int listenerGeneration = 0;

    private final Runnable monthlyRunnable = this::checkMonthlyTriggers;
    private final Runnable dailyRunnable = this::checkDailyTriggers;
    private final Runnable hourlyRunnable = this::checkHourlyTriggers;

    public TriggerManager(World world, Colony colony, Engine engine) {
        this.world = world;
        this.playerColony = colony;
        this.engine = engine;
    }

    public void setPlayerColony(Colony colony) {
        if (colony != null && (colony.isPlayer() || colony.belongsToPlayerDynasty())) {
            this.playerColony = colony;
        }
    }

    private Colony resolvePlayerColony() {
        if (playerColony != null) {
            boolean alive = !playerColony.hasUpgrade(GameUnlocks.TYPE_QUEEN)
                    || playerColony.getQueens() == null
                    || !playerColony.getQueens().isEmpty();
            if (alive) {
                return playerColony;
            }
            Dynasty dynasty = playerColony.getDynasty();
            if (dynasty == null && world != null) {
                dynasty = world.findPlayerDynasty();
            }
            if (dynasty != null && dynasty.getColonies() != null) {
                Colony capital = dynasty.getCapital();
                if (capital != null && capital.getQueens() != null && !capital.getQueens().isEmpty()) {
                    playerColony = capital;
                    return playerColony;
                }
                for (Colony candidate : dynasty.getColonies()) {
                    if (candidate != null && candidate.getQueens() != null && !candidate.getQueens().isEmpty()) {
                        playerColony = candidate;
                        return playerColony;
                    }
                }
            }
        }
        return playerColony;
    }

    public void registerListeners() {
        unregisterTickListeners();
        engine.addMonthTickListener(monthlyRunnable);
        engine.addDayTickListener(dailyRunnable);
        engine.addHourTickListener(hourlyRunnable);
    }

    public void unregisterListeners() {
        unregisterTickListeners();
        listeners.clear();
        listenerGeneration++;
    }

    private void unregisterTickListeners() {
        engine.removeMonthTickListener(monthlyRunnable);
        engine.removeDayTickListener(dailyRunnable);
        engine.removeHourTickListener(hourlyRunnable);
    }

    public interface TriggerListener {
        void onUpgradeTriggered(Upgrade unlockedUpgrade, String title, String message);
        default void onUpgradeTriggered(Upgrade unlockedUpgrade, String title, String message, boolean newlyDiscovered) {
            onUpgradeTriggered(unlockedUpgrade, title, message);
        }
        default void onSynergyTriggered(Synergy synergy, String title, String message, boolean newlyDiscovered) {
            onUpgradeTriggered(synergy != null ? synergy.getReward() : null, title, message, newlyDiscovered);
        }
        void onColonyDeath();
    }
    
    public void addListener(TriggerListener listener) {
        listeners.add(listener);
    }
    
    private void fireTrigger(Upgrade upgrade, String title, String message) {
        boolean newlyDiscovered = true;
        GlossaryDiscoveryService glossary = engine != null ? engine.getGlossaryDiscoveryService() : null;
        if (glossary != null && upgrade != null) {
            newlyDiscovered = !glossary.isDiscovered(GlossaryDiscoveryService.Category.UPGRADE, upgrade.getId(), false);
        }

        Colony player = resolvePlayerColony();
        if (player != null) {
            player.unlockUpgrade(upgrade);
        }

        final boolean isNew = newlyDiscovered;
        int generation = listenerGeneration;
        List<TriggerListener> snapshot = new ArrayList<>(listeners);
        for (TriggerListener listener : snapshot) {
            SwingUtilities.invokeLater(() -> {
                if (generation != listenerGeneration) {
                    return;
                }
                listener.onUpgradeTriggered(upgrade, title, message, isNew);
            });
        }
    }

    private void fireLocalizedTrigger(Upgrade upgrade, String titleKey, String messageKey) {
        fireTrigger(upgrade, LanguageStrings.get(titleKey), LanguageStrings.get(messageKey));
    }

    private void fireLocalizedTrigger(Upgrade upgrade, String titleKey, String messageKey,
            Object... messageArgs) {
        fireTrigger(upgrade, LanguageStrings.get(titleKey), LanguageStrings.format(messageKey, messageArgs));
    }

    private void fireInfoPopup(String titleKey, String messageKey) {
        String title = LanguageStrings.get(titleKey);
        String message = LanguageStrings.get(messageKey);
        int generation = listenerGeneration;
        List<TriggerListener> snapshot = new ArrayList<>(listeners);
        for (TriggerListener listener : snapshot) {
            SwingUtilities.invokeLater(() -> {
                if (generation != listenerGeneration) {
                    return;
                }
                listener.onUpgradeTriggered(null, title, message, true);
            });
        }
    }

    private void fireSynergyUnlocked(Synergy synergy) {
        if (synergy == null) {
            return;
        }
        boolean newlyDiscovered = true;
        GlossaryDiscoveryService glossary = engine != null ? engine.getGlossaryDiscoveryService() : null;
        if (glossary != null) {
            newlyDiscovered = !glossary.isDiscovered(GlossaryDiscoveryService.Category.SYNERGY, synergy.getId(), false);
            glossary.discover(GlossaryDiscoveryService.Category.SYNERGY, synergy.getId());
        }
        String title = LanguageStrings.get(synergy.getTriggerTitleKey());
        String message = LanguageStrings.format(
                synergy.getTriggerMessageKey(),
                synergy.getName(),
                synergy.formatRequirementFlavorNames());
        final boolean isNew = newlyDiscovered;
        int generation = listenerGeneration;
        List<TriggerListener> snapshot = new ArrayList<>(listeners);
        for (TriggerListener listener : snapshot) {
            SwingUtilities.invokeLater(() -> {
                if (generation != listenerGeneration) {
                    return;
                }
                listener.onSynergyTriggered(synergy, title, message, isNew);
            });
        }
    }
    
    private void fireColonyDeath() {
        int generation = listenerGeneration;
        List<TriggerListener> snapshot = new ArrayList<>(listeners);
        for (TriggerListener listener : snapshot) {
            SwingUtilities.invokeLater(() -> {
                if (generation != listenerGeneration) {
                    return;
                }
                listener.onColonyDeath();
            });
        }
    }

    // --- Schedule Checks ---
    private void checkMonthlyTriggers() {
        checkResearchRoleUnlock();
    }
    
    private void checkDailyTriggers() {
        checkGraveKeeperUnlock();
        checkParasiticMiteOutbreak();
        checkAllNPCTriggers();
        checkMassFlightUnlock();
        checkDynastyRankPopups();
        checkAutoTunnelsUnlock();
        checkAutoDiplomacyUnlock();
        checkAutoLogisticsUnlock();
    }

    private void checkHourlyTriggers() {
        checkColonyDeath();
        checkResearchAbilityUnlock();
        checkBuildAbilityUnlock();
        checkSoldierRoleUnlocks();
        checkBreederAndSpreadUnlock();
        checkBruteRoleUnlock();
        checkCommanderRoleUnlock();
        checkScoutRoleUnlock();
        checkHuntsAbilityUnlock();
        checkMinerRoleUnlock();
        checkExplorerRoleUnlock();
        checkDynastyTriggers();
        checkTunnelRoleUnlock();
        checkAssimilationAbilityUnlock();
        checkOmnivoreUnlock();
        checkSubtypeHatchUnlock();
        checkSynergyUnlocks();
        checkAbilityMenuHint();
    }

    private void checkSynergyUnlocks() {
        Colony player = resolvePlayerColony();
        Dynasty dynasty = player != null ? player.getDynasty() : null;
        if (dynasty == null) {
            return;
        }
        for (Synergy synergy : dynasty.drainPendingSynergyAlerts()) {
            fireSynergyUnlocked(synergy);
        }
    }

    private void checkAllNPCTriggers() {
        if (world == null) return;

        for (Hex hex : world.getColonizedHexes()) {
            Colony npc = hex.getColony();
            if (npc == null || npc.isPlayer()) continue;

            evaluateNpcColonyTriggers(npc);
        }
    }

    public static void evaluateNpcColonyTriggers(Colony npc) {
        if (npc == null || npc.isPlayer()) return;

        checkNPCResearcher(npc);
        checkNPCGraver(npc);
        checkNPCScout(npc);
        checkNPCMiner(npc);
        checkNPCExplorer(npc);
        checkNPCPolice(npc);
        checkNPCAirSupport(npc);
        checkNPCUnitRoles(npc);
        checkNPCAbilities(npc);
        checkNPCCloning(npc);
        checkNPCParasiticMites(npc);
    }
    
    private static void checkNPCCloning(Colony npc) {
        applyCloningUnlockIfEligible(npc);
    }

    private static void checkNPCParasiticMites(Colony npc) {
        if (npc == null || npc.getDynasty() == null) {
            return;
        }
        boolean needsAlert = !npc.hasUpgrade(GameUnlocks.ABILITY_PARASITIC_MITE_ALERT);
        boolean needsSymbioticMiteCatch = !npc.hasUpgrade(GameUnlocks.ABILITY_CATCH_SYMBIOTIC_MITE);
        if (!needsAlert && !needsSymbioticMiteCatch) {
            return;
        }
        if (!dynastyHasAnyParasiticMites(npc.getDynasty())) {
            return;
        }
        if (needsAlert) {
            npc.unlockUpgrade(GameUnlocks.ABILITY_PARASITIC_MITE_ALERT);
        }
        if (needsSymbioticMiteCatch) {
            npc.unlockUpgrade(GameUnlocks.ABILITY_CATCH_SYMBIOTIC_MITE);
        }
        if (npc.hasUpgrade(GameUnlocks.ROLE_HUNTER)
                && !npc.hasUpgrade(GameUnlocks.ROLE_CATCHER)) {
            npc.unlockUpgrade(GameUnlocks.ROLE_CATCHER);
        }
    }

    private static void applyCloningUnlockIfEligible(Colony colony) {
        if (colony.getDynasty() == null || colony.hasUpgrade(GameUnlocks.ABILITY_CLONING)) {
            return;
        }
        Rank required = GameConstants.RANK_EMPIRE;
        if (colony.getDynasty().getRank() != null && colony.getDynasty().getRank().meetsOrExceeds(required)) {
            colony.unlockUpgrade(GameUnlocks.ABILITY_CLONING);
        }
    }

    private void checkDynastyRankPopups() {
        Colony player = resolvePlayerColony();
        Dynasty dynasty = player != null ? player.getDynasty() : null;
        if (dynasty == null || !dynasty.isPlayer() || dynasty.getRank() == null) {
            return;
        }
        Rank current = dynasty.getRank();
        for (Rank rank : GameConstants.getColonyRanks()) {
            if (rank.getId() <= GameConstants.RANK_COLONY.getId()) {
                continue;
            }
            if (rank.getId() > current.getId()) {
                break;
            }

            Upgrade unlock = rank.getUnlockOnAnnounce();
            boolean needsUnlock = unlock != null && !player.hasUpgrade(unlock);
            boolean needsAnnounce = !dynasty.hasAnnouncedRank(rank);
            if (!needsAnnounce && !needsUnlock) {
                continue;
            }
            if (!rank.hasTriggerPopup()) {
                if (needsUnlock) {
                    player.unlockUpgrade(unlock);
                }
                dynasty.markRankAnnounced(rank);
                continue;
            }

            dynasty.markRankAnnounced(rank);
            if (needsUnlock) {
                fireLocalizedTrigger(unlock, rank.getTriggerTitleKey(), rank.getTriggerMessageKey());
            } else {
                fireInfoPopup(rank.getTriggerTitleKey(), rank.getTriggerMessageKey());
            }
        }
    }

    private static void checkNPCResearcher(Colony npc) {
        if (npc.hasUpgrade(GameUnlocks.ROLE_RESEARCHER)) return;
        if (npc.getAntTotal() > GameNumbers.TRIGGER_NPC_RESEARCHER_MIN_ANTS) {
            npc.unlockUpgrade(GameUnlocks.ROLE_RESEARCHER);
        }
    }

    private static void checkNPCGraver(Colony npc) {
        if (npc.hasUpgrade(GameUnlocks.ROLE_GRAVER)) return;
        if (npc.getDeadAnts().size() >= GameNumbers.TRIGGER_NPC_GRAVER_DEAD_ANTS) {
            npc.unlockUpgrade(GameUnlocks.ROLE_GRAVER);
        }
    }

    private static void checkNPCScout(Colony npc) {
        if (npc.hasUpgrade(GameUnlocks.ROLE_SCOUT)) return;
        boolean lowFood = npc.getPlants() < (npc.getStatsService().getPlantsCapacity(npc) * GameNumbers.TRIGGER_NPC_SCOUT_FOOD_RATIO)
                || (npc.canEatMeat() && npc.getProtein() < (npc.getStatsService().getProteinCapacity(npc) * GameNumbers.TRIGGER_NPC_SCOUT_FOOD_RATIO));
        boolean highPop = npc.getAntTotal() > GameNumbers.TRIGGER_NPC_SCOUT_MIN_ANTS;
        if (lowFood || highPop) {
            npc.unlockUpgrade(GameUnlocks.ROLE_SCOUT);
            npc.unlockUpgrade(GameUnlocks.ABILITY_HUNTS);
        }
    }

    private static void checkNPCMiner(Colony npc) {
        if (npc.hasUpgrade(GameUnlocks.ROLE_MINER)) return;
        if (!npc.hasUpgrade(GameUnlocks.TYPE_SOLDIER)) return;
        Dynasty dynasty = npc.getDynasty();
        if (GameUnlocks.countDynastyBuildingsOfTier(dynasty, GameConstants.TIER_3)
                >= GameNumbers.TRIGGER_MINER_TIER3_BUILDINGS) {
            npc.unlockUpgrade(GameUnlocks.ROLE_MINER);
        }
    }

    private static void checkNPCExplorer(Colony npc) {
        if (npc == null || !npc.hasUpgrade(GameUnlocks.TYPE_PRINCESS) || npc.hasUpgrade(GameUnlocks.ROLE_EXPLORER)) {
            return;
        }
        Dynasty dynasty = npc.getDynasty();
        if (dynasty != null) {
            if (TriggerProgressService.exploredHexProgress(dynasty) >= GameNumbers.TRIGGER_EXPLORER_MIN_HEXES) {
                npc.unlockUpgrade(GameUnlocks.ROLE_EXPLORER);
            }
        }
    }

    private static void checkNPCPolice(Colony npc) {
        if (npc.hasUpgrade(GameUnlocks.ROLE_POLICE)) return;
        if (TriggerProgressService.policeRankId(npc) >= GameConstants.RANK_DUCHY.getId()) {
            npc.unlockUpgrade(GameUnlocks.ROLE_POLICE);
        }
    }

    private static void checkNPCAirSupport(Colony npc) {
        if (npc.hasUpgrade(GameUnlocks.ROLE_AIR_SUPPORT)) {
            return;
        }
        Dynasty dynasty = npc.getDynasty();
        Rank rank = dynasty != null ? dynasty.getRank() : npc.getRank();
        if (rank != null && rank.meetsOrExceeds(GameConstants.RANK_KINGDOM)) {
            npc.unlockUpgrade(GameUnlocks.ROLE_AIR_SUPPORT);
        }
    }

    private static void checkNPCUnitRoles(Colony npc) {
        if (npc.hasUpgrade(GameUnlocks.TYPE_SOLDIER)) {
            if (!npc.hasUpgrade(GameUnlocks.ROLE_HUNTER)) {
                npc.unlockUpgrade(GameUnlocks.ROLE_HUNTER);
            }
            if (!npc.hasUpgrade(GameUnlocks.ROLE_WARRIOR)) {
                npc.unlockUpgrade(GameUnlocks.ROLE_WARRIOR);
            }
            if (!npc.hasUpgrade(GameUnlocks.ROLE_MILITIA)) {
                npc.unlockUpgrade(GameUnlocks.ROLE_MILITIA);
            }
        }
        if (!npc.hasUpgrade(GameUnlocks.ROLE_BREEDER) && npc.hasUpgrade(GameUnlocks.TYPE_PRINCESS)) {
            npc.unlockUpgrade(GameUnlocks.ROLE_BREEDER);
        }
        if (!npc.hasUpgrade(GameUnlocks.ROLE_COMMANDER)
                && npc.getDynasty() != null
                && npc.getDynasty().getOwningWorld() != null
                && npc.getDynasty().getOwningWorld().getWarService() != null
                && TriggerProgressService.commanderGateMet(npc)
                && npc.getDynasty().getOwningWorld().getWarService().countWarsForDynasty(npc.getDynasty().getId()) >= GameNumbers.TRIGGER_COMMANDER_MIN_WARS) {
            npc.unlockUpgrade(GameUnlocks.ROLE_COMMANDER);
        }
        if (npc.hasUpgrade(GameUnlocks.TYPE_MAJOR)) {
            if (!npc.hasUpgrade(GameUnlocks.ROLE_BRUTE)) {
                npc.unlockUpgrade(GameUnlocks.ROLE_BRUTE);
            }
            if (!npc.hasUpgrade(GameUnlocks.ROLE_CRANE)) {
                npc.unlockUpgrade(GameUnlocks.ROLE_CRANE);
            }
            if (!npc.hasUpgrade(GameUnlocks.ROLE_CARRIER)) {
                npc.unlockUpgrade(GameUnlocks.ROLE_CARRIER);
            }
        }
    }

    private static void checkNPCAbilities(Colony npc) {
        if (!npc.hasUpgrade(GameUnlocks.ABILITY_RESEARCH) && npc.getResearchPoints() >= GameNumbers.TRIGGER_RESEARCH_MIN_RP) {
            npc.unlockUpgrade(GameUnlocks.ABILITY_RESEARCH);
        }
        if (!npc.hasUpgrade(GameUnlocks.ABILITY_BUILD) && npc.hasUpgrade(GameUnlocks.ROLE_BUILDER)) {
            npc.unlockUpgrade(GameUnlocks.ABILITY_BUILD);
        }
        if (!npc.hasUpgrade(GameUnlocks.ABILITY_HUNTS) && npc.hasUpgrade(GameUnlocks.ROLE_SCOUT)) {
            npc.unlockUpgrade(GameUnlocks.ABILITY_HUNTS);
        }
        if (!npc.hasUpgrade(GameUnlocks.ABILITY_SPREAD) && npc.hasUpgrade(GameUnlocks.ROLE_BREEDER)) {
            npc.unlockUpgrade(GameUnlocks.ABILITY_SPREAD);
        }
        if (!npc.hasUpgrade(GameUnlocks.ROLE_BORER) && npc.hasUpgrade(GameUnlocks.ABILITY_TUNNELS)) {
            npc.unlockUpgrade(GameUnlocks.ROLE_BORER);
        }
        if (!npc.hasUpgrade(GameUnlocks.ABILITY_SUBTYPE_HATCH) && AntModService.hasModAssimilation(npc)) {
            npc.unlockUpgrade(GameUnlocks.ABILITY_SUBTYPE_HATCH);
        }
        if (npc.getDynasty() != null) {
            Dynasty dynasty = npc.getDynasty();
            int colonies = dynasty.getColonies().size();
            if (!npc.hasUpgrade(GameUnlocks.ABILITY_DYNASTY) && colonies >= GameNumbers.TRIGGER_DYNASTY_MIN_COLONIES) {
                npc.unlockUpgrade(GameUnlocks.ABILITY_DYNASTY);
            }
            if (!npc.hasUpgrade(GameUnlocks.ABILITY_TRADE) && colonies >= GameNumbers.TRIGGER_TRADE_MIN_COLONIES) {
                npc.unlockUpgrade(GameUnlocks.ABILITY_TRADE);
            }
            if (!npc.hasUpgrade(GameUnlocks.ROLE_COURIER) && npc.hasUpgrade(GameUnlocks.ABILITY_TRADE)) {
                npc.unlockUpgrade(GameUnlocks.ROLE_COURIER);
            }
            if (!npc.hasUpgrade(GameUnlocks.ABILITY_MANAGEMENT) && colonies >= GameNumbers.TRIGGER_MANAGEMENT_MIN_COLONIES) {
                npc.unlockUpgrade(GameUnlocks.ABILITY_MANAGEMENT);
            }
            if (!npc.hasUpgrade(GameUnlocks.ABILITY_SPREAD_2) && colonies >= GameNumbers.TRIGGER_SPREAD_2_MIN_COLONIES) {
                npc.unlockUpgrade(GameUnlocks.ABILITY_SPREAD_2);
            }
            if (!npc.hasUpgrade(GameUnlocks.ABILITY_AUTOMATION) && colonies >= GameNumbers.TRIGGER_AUTOMATION_MIN_COLONIES) {
                npc.unlockUpgrade(GameUnlocks.ABILITY_AUTOMATION);
            }
            if (!npc.hasUpgrade(GameUnlocks.ABILITY_MASS_FLIGHT)
                    && dynasty.getTotalNuptialFlights() >= GameNumbers.TRIGGER_MASS_FLIGHT_MIN_NUPTIALS) {
                npc.unlockUpgrade(GameUnlocks.ABILITY_MASS_FLIGHT);
            }
            if (!npc.hasUpgrade(GameUnlocks.ABILITY_BILATERAL_TRADE)
                    && dynasty.getTradeService() != null
                    && dynasty.getTradeService().getDynastyTrades().size() >= GameNumbers.TRIGGER_BILATERAL_MIN_TRADES) {
                npc.unlockUpgrade(GameUnlocks.ABILITY_BILATERAL_TRADE);
            }
            if (npc.hasUpgrade(GameUnlocks.ABILITY_AUTOMATION)) {
                if (!npc.hasUpgrade(GameUnlocks.ABILITY_AUTO_TUNNELS) && dynasty.meetsAutoTunnelsPrerequisites()) {
                    npc.unlockUpgrade(GameUnlocks.ABILITY_AUTO_TUNNELS);
                }
                if (!npc.hasUpgrade(GameUnlocks.ABILITY_AUTO_DIPLOMACY) && dynasty.meetsAutoDiplomacyPrerequisites()) {
                    npc.unlockUpgrade(GameUnlocks.ABILITY_AUTO_DIPLOMACY);
                }
                if (!npc.hasUpgrade(GameUnlocks.ABILITY_AUTO_LOGISTICS) && dynasty.meetsAutoLogisticsPrerequisites()) {
                    npc.unlockUpgrade(GameUnlocks.ABILITY_AUTO_LOGISTICS);
                }
            }
            if (!npc.hasUpgrade(GameUnlocks.ABILITY_ABILITY) && npc.getResearchPoints() >= GameNumbers.TRIGGER_NPC_ABILITY_MENU_MIN_RP) {
                npc.unlockUpgrade(GameUnlocks.ABILITY_ABILITY);
            }
            if (!npc.hasUpgrade(GameUnlocks.ABILITY_ASSIMILATION)
                    && dynasty.getAbsorbedDynastyIds().size() >= GameNumbers.TRIGGER_ASSIMILATION_MIN_ABSORBED) {
                npc.unlockUpgrade(GameUnlocks.ABILITY_ASSIMILATION);
            }
            if (npc.hasUpgrade(GameUnlocks.ABILITY_ASSIMILATION)
                    && !npc.hasUpgrade(GameUnlocks.ABILITY_OMNIVORE)
                    && dynasty.meetsOmnivorePrerequisites()) {
                npc.unlockUpgrade(GameUnlocks.ABILITY_OMNIVORE);
                for (Colony member : dynasty.getColonies()) {
                    if (member != null && !member.hasBuilding(GameUnlocks.MEAT_CHAMBER_0)) {
                        member.unlockBuilding(GameUnlocks.MEAT_CHAMBER_0);
                    }
                }
            }
            if (!npc.hasUpgrade(GameUnlocks.ABILITY_SYNERGY)
                    && GameUnlocks.countDynastyBuildingsOfTier(dynasty, GameConstants.TIER_3) >= GameNumbers.TRIGGER_MINER_TIER3_BUILDINGS) {
                npc.unlockUpgrade(GameUnlocks.ABILITY_SYNERGY);
            }
        }
    }

    private void checkResearchRoleUnlock() {
        Colony player = resolvePlayerColony();
        if (player == null || player.hasUpgrade(GameUnlocks.ROLE_RESEARCHER)) return;

        boolean timeMet = (world.getYear() * 12 + world.getMonth()) >= GameNumbers.TRIGGER_RESEARCHER_MIN_MONTHS;
        if (timeMet) {
            fireLocalizedTrigger(GameUnlocks.ROLE_RESEARCHER,
                LanguageStrings.TRIGGER_RESEARCHER_ROLE_TITLE,
                LanguageStrings.TRIGGER_RESEARCHER_ROLE_MSG);
        }
    }
    
    private void checkGraveKeeperUnlock() {
        Colony player = resolvePlayerColony();
        if (player == null || player.hasUpgrade(GameUnlocks.ROLE_GRAVER)) return;
        
        if (player.getDeadAnts().size() >= GameNumbers.TRIGGER_GRAVER_DEAD_ANTS) { 
            fireLocalizedTrigger(GameUnlocks.ROLE_GRAVER,
                LanguageStrings.TRIGGER_GRAVER_ROLE_TITLE,
                LanguageStrings.TRIGGER_GRAVER_ROLE_MSG);
        }
    }
    
    private void checkResearchAbilityUnlock() {
        Colony player = resolvePlayerColony();
        if (player == null || player.hasUpgrade(GameUnlocks.ABILITY_RESEARCH)) return;
        
        if (player.getResearchPoints() >= GameNumbers.TRIGGER_RESEARCH_MIN_RP) {
            fireLocalizedTrigger(GameUnlocks.ABILITY_RESEARCH,
                LanguageStrings.TRIGGER_RESEARCH_ABILITY_TITLE,
                LanguageStrings.TRIGGER_RESEARCH_ABILITY_MSG);
        }
    }
    
    private void checkBuildAbilityUnlock() {
        Colony player = resolvePlayerColony();
        if (player == null || player.hasUpgrade(GameUnlocks.ABILITY_BUILD)) return;
        
        if (player.hasUpgrade(GameUnlocks.ROLE_BUILDER)) {
            fireLocalizedTrigger(GameUnlocks.ABILITY_BUILD,
                LanguageStrings.TRIGGER_BUILD_ABILITY_TITLE,
                LanguageStrings.TRIGGER_BUILD_ABILITY_MSG);
        }
    }
    
    private void checkSoldierRoleUnlocks() {
        Colony player = resolvePlayerColony();
        if (player == null || !player.hasUpgrade(GameUnlocks.TYPE_SOLDIER)) {
            return;
        }
        boolean needHunter = !player.hasUpgrade(GameUnlocks.ROLE_HUNTER);
        boolean needWarrior = !player.hasUpgrade(GameUnlocks.ROLE_WARRIOR);
        boolean needMilitia = !player.hasUpgrade(GameUnlocks.ROLE_MILITIA);
        if (!needHunter && !needWarrior && !needMilitia) {
            return;
        }
        if (needWarrior) {
            player.unlockUpgrade(GameUnlocks.ROLE_WARRIOR);
        }
        if (needMilitia) {
            player.unlockUpgrade(GameUnlocks.ROLE_MILITIA);
        }
        if (needHunter) {
            fireLocalizedTrigger(GameUnlocks.ROLE_HUNTER,
                    LanguageStrings.TRIGGER_HUNTER_ROLE_TITLE,
                    LanguageStrings.TRIGGER_HUNTER_ROLE_MSG);
        }
    }
    
    private void checkBreederAndSpreadUnlock() {
        Colony player = resolvePlayerColony();
        if (player == null) {
            return;
        }
        boolean needBreeder = !player.hasUpgrade(GameUnlocks.ROLE_BREEDER)
                && player.hasUpgrade(GameUnlocks.TYPE_PRINCESS);
        boolean needSpread = !player.hasUpgrade(GameUnlocks.ABILITY_SPREAD)
                && (player.hasUpgrade(GameUnlocks.ROLE_BREEDER) || needBreeder);
        if (!needBreeder && !needSpread) {
            return;
        }
        if (needBreeder && needSpread) {
            player.unlockUpgrade(GameUnlocks.ROLE_BREEDER);
            fireLocalizedTrigger(GameUnlocks.ABILITY_SPREAD,
                    LanguageStrings.TRIGGER_BREEDER_ROLE_TITLE,
                    LanguageStrings.TRIGGER_BREEDER_ROLE_MSG);
            return;
        }
        if (needBreeder) {
            fireLocalizedTrigger(GameUnlocks.ROLE_BREEDER,
                    LanguageStrings.TRIGGER_BREEDER_ROLE_TITLE,
                    LanguageStrings.TRIGGER_BREEDER_ROLE_MSG);
            return;
        }
        fireLocalizedTrigger(GameUnlocks.ABILITY_SPREAD,
                LanguageStrings.TRIGGER_SPREAD_ABILITY_TITLE,
                LanguageStrings.TRIGGER_SPREAD_ABILITY_MSG);
    }
    
    private void checkBruteRoleUnlock() {
        Colony player = resolvePlayerColony();
        if (player == null || !player.hasUpgrade(GameUnlocks.TYPE_MAJOR)) {
            return;
        }
        boolean needBrute = !player.hasUpgrade(GameUnlocks.ROLE_BRUTE);
        boolean needCrane = !player.hasUpgrade(GameUnlocks.ROLE_CRANE);
        boolean needCarrier = !player.hasUpgrade(GameUnlocks.ROLE_CARRIER);
        if (!needBrute && !needCrane && !needCarrier) {
            return;
        }
        if (needCrane) {
            player.unlockUpgrade(GameUnlocks.ROLE_CRANE);
        }
        if (needCarrier) {
            player.unlockUpgrade(GameUnlocks.ROLE_CARRIER);
        }
        if (needBrute) {
            fireLocalizedTrigger(GameUnlocks.ROLE_BRUTE,
                    LanguageStrings.TRIGGER_BRUTE_ROLE_TITLE,
                    LanguageStrings.TRIGGER_BRUTE_ROLE_MSG);
        }
    }

    private void checkCommanderRoleUnlock() {
        Colony player = resolvePlayerColony();
        if (player == null || player.hasUpgrade(GameUnlocks.ROLE_COMMANDER)) {
            return;
        }
        Dynasty dynasty = player.getDynasty();
        if (dynasty == null || world == null || world.getWarService() == null) {
            return;
        }
        if (!TriggerProgressService.commanderGateMet(player)) {
            return;
        }
        int wars = world.getWarService().countWarsForDynasty(dynasty.getId());
        if (wars >= GameNumbers.TRIGGER_COMMANDER_MIN_WARS) {
            fireLocalizedTrigger(GameUnlocks.ROLE_COMMANDER,
                    LanguageStrings.TRIGGER_COMMANDER_ROLE_TITLE,
                    LanguageStrings.TRIGGER_COMMANDER_ROLE_MSG);
        }
    }
    
    private void checkScoutRoleUnlock() {
        Colony player = resolvePlayerColony();
        if (player == null || player.hasUpgrade(GameUnlocks.ROLE_SCOUT)) return;
        
        if (TriggerProgressService.plantHarvestProgress(player) >= GameNumbers.TRIGGER_SCOUT_PLANT_COLLECTED) {
            player.unlockUpgrade(GameUnlocks.ABILITY_HUNTS);
            fireLocalizedTrigger(GameUnlocks.ROLE_SCOUT,
                LanguageStrings.TRIGGER_SCOUT_ROLE_TITLE,
                LanguageStrings.TRIGGER_SCOUT_ROLE_MSG);
        }
    }

    private void checkHuntsAbilityUnlock() {
        Colony player = resolvePlayerColony();
        if (player == null || !player.hasUpgrade(GameUnlocks.ROLE_SCOUT)) {
            return;
        }
        if (player.hasUpgrade(GameUnlocks.ABILITY_HUNTS)) {
            return;
        }
        player.unlockUpgrade(GameUnlocks.ABILITY_HUNTS);
        fireLocalizedTrigger(GameUnlocks.ABILITY_HUNTS,
                LanguageStrings.TRIGGER_HUNTS_ABILITY_TITLE,
                LanguageStrings.TRIGGER_HUNTS_ABILITY_MSG);
    }

    private void checkMinerRoleUnlock() {
        Colony player = resolvePlayerColony();
        if (player == null || player.hasUpgrade(GameUnlocks.ROLE_MINER)) return;
        if (!player.hasUpgrade(GameUnlocks.TYPE_SOLDIER)) return;

        Dynasty dynasty = player.getDynasty();
        if (GameUnlocks.countDynastyBuildingsOfTier(dynasty, GameConstants.TIER_3)
                >= GameNumbers.TRIGGER_MINER_TIER3_BUILDINGS) {
            fireLocalizedTrigger(GameUnlocks.ROLE_MINER,
                LanguageStrings.TRIGGER_MINER_ROLE_TITLE,
                LanguageStrings.TRIGGER_MINER_ROLE_MSG);
        }
    }

    private void checkExplorerRoleUnlock() {
        Colony player = resolvePlayerColony();
        if (player == null || !player.hasUpgrade(GameUnlocks.TYPE_PRINCESS)) {
            return;
        }
        if (player.hasUpgrade(GameUnlocks.ROLE_EXPLORER)) {
            return;
        }
        Dynasty dynasty = player.getDynasty();
        if (dynasty == null) {
            return;
        }
        if (TriggerProgressService.exploredHexProgress(dynasty) >= GameNumbers.TRIGGER_EXPLORER_MIN_HEXES) {
            fireLocalizedTrigger(GameUnlocks.ROLE_EXPLORER,
                LanguageStrings.TRIGGER_EXPLORER_ROLE_TITLE,
                LanguageStrings.TRIGGER_EXPLORER_ROLE_MSG);
        }
    }

    private void checkParasiticMiteOutbreak() {
        applyParasiticMiteUnlockIfEligible(resolvePlayerColony(), true);
    }

    private void applyParasiticMiteUnlockIfEligible(Colony colony, boolean notifyPlayer) {
        if (colony == null || colony.getDynasty() == null) {
            return;
        }
        boolean needsAlert = !colony.hasUpgrade(GameUnlocks.ABILITY_PARASITIC_MITE_ALERT);
        boolean needsSymbioticMiteCatch = !colony.hasUpgrade(GameUnlocks.ABILITY_CATCH_SYMBIOTIC_MITE);
        if (!needsAlert && !needsSymbioticMiteCatch) {
            return;
        }
        if (!dynastyHasAnyParasiticMites(colony.getDynasty())) {
            return;
        }

        if (notifyPlayer && needsAlert) {
            colony.unlockUpgrade(GameUnlocks.ABILITY_PARASITIC_MITE_ALERT);
            if (needsSymbioticMiteCatch) {
                colony.unlockUpgrade(GameUnlocks.ABILITY_CATCH_SYMBIOTIC_MITE);
            }
            fireLocalizedTrigger(GameUnlocks.ABILITY_PARASITIC_MITE_ALERT,
                    LanguageStrings.TRIGGER_PARASITIC_MITE_TITLE,
                    LanguageStrings.TRIGGER_PARASITIC_MITE_MSG);
            return;
        }

        if (needsAlert) {
            colony.unlockUpgrade(GameUnlocks.ABILITY_PARASITIC_MITE_ALERT);
        }
        if (needsSymbioticMiteCatch) {
            colony.unlockUpgrade(GameUnlocks.ABILITY_CATCH_SYMBIOTIC_MITE);
        }
        if (!notifyPlayer
                && colony.hasUpgrade(GameUnlocks.ROLE_HUNTER)
                && !colony.hasUpgrade(GameUnlocks.ROLE_CATCHER)) {
            colony.unlockUpgrade(GameUnlocks.ROLE_CATCHER);
        }
    }

    private static boolean dynastyHasAnyParasiticMites(Dynasty dynasty) {
        if (dynasty == null || dynasty.getColonies() == null) {
            return false;
        }
        for (Colony member : dynasty.getColonies()) {
            if (member != null && member.getParasiticMites() > 0) {
                return true;
            }
        }
        return false;
    }

    private void checkMassFlightUnlock() {
        Colony player = resolvePlayerColony();
        if (player == null || player.getDynasty() == null) return;
        if (player.hasUpgrade(GameUnlocks.ABILITY_MASS_FLIGHT)) return;

        if (player.getDynasty().getTotalNuptialFlights() >= GameNumbers.TRIGGER_MASS_FLIGHT_MIN_NUPTIALS) {
            fireLocalizedTrigger(GameUnlocks.ABILITY_MASS_FLIGHT,
                LanguageStrings.TRIGGER_MASS_FLIGHT_TITLE,
                LanguageStrings.TRIGGER_MASS_FLIGHT_MSG);
        }
    }

    private void checkAutoTunnelsUnlock() {
        Colony player = resolvePlayerColony();
        if (player == null || player.getDynasty() == null) return;
        if (!player.hasUpgrade(GameUnlocks.ABILITY_AUTOMATION)) return;
        if (player.hasUpgrade(GameUnlocks.ABILITY_AUTO_TUNNELS)) return;

        Dynasty dynasty = player.getDynasty();
        if (!dynasty.meetsAutoTunnelsPrerequisites()) return;

        fireLocalizedTrigger(GameUnlocks.ABILITY_AUTO_TUNNELS,
                LanguageStrings.TRIGGER_AUTO_TUNNELS_TITLE,
                LanguageStrings.TRIGGER_AUTO_TUNNELS_MSG,
                GameNumbers.AUTO_UPGRADE_MIN_COMPLETE_TUNNELS);
    }

    private void checkAutoDiplomacyUnlock() {
        Colony player = resolvePlayerColony();
        if (player == null || player.getDynasty() == null) return;
        if (!player.hasUpgrade(GameUnlocks.ABILITY_AUTOMATION)) return;
        if (player.hasUpgrade(GameUnlocks.ABILITY_AUTO_DIPLOMACY)) return;

        Dynasty dynasty = player.getDynasty();
        if (!dynasty.meetsAutoDiplomacyPrerequisites()) return;

        fireLocalizedTrigger(GameUnlocks.ABILITY_AUTO_DIPLOMACY,
                LanguageStrings.TRIGGER_AUTO_DIPLOMACY_TITLE,
                LanguageStrings.TRIGGER_AUTO_DIPLOMACY_MSG,
                GameNumbers.AUTO_UPGRADE_MIN_DIPLOMATS_SENT);
    }

    private void checkAutoLogisticsUnlock() {
        Colony player = resolvePlayerColony();
        if (player == null || player.getDynasty() == null) return;
        if (!player.hasUpgrade(GameUnlocks.ABILITY_AUTOMATION)) return;
        if (player.hasUpgrade(GameUnlocks.ABILITY_AUTO_LOGISTICS)) return;

        Dynasty dynasty = player.getDynasty();
        dynasty.bindTradeManager(engine.getTradeManager());
        if (!dynasty.meetsAutoLogisticsPrerequisites()) return;

        fireLocalizedTrigger(GameUnlocks.ABILITY_AUTO_LOGISTICS,
                LanguageStrings.TRIGGER_AUTO_LOGISTICS_TITLE,
                LanguageStrings.TRIGGER_AUTO_LOGISTICS_MSG,
                GameNumbers.AUTO_UPGRADE_MIN_RECURRENT_ROUTES);
    }
    
    private void checkDynastyTriggers() {
        Colony player = resolvePlayerColony();
        if (player == null || player.getDynasty() == null) return;
        
        int colonyCount = player.getDynasty().getColonies().size();

        if (colonyCount >= GameNumbers.TRIGGER_DYNASTY_MIN_COLONIES && !player.hasUpgrade(GameUnlocks.ABILITY_DYNASTY)) {
            fireLocalizedTrigger(GameUnlocks.ABILITY_DYNASTY,
                LanguageStrings.TRIGGER_DYNASTY_ABILITY_TITLE,
                LanguageStrings.TRIGGER_DYNASTY_ABILITY_MSG);
        }
        
        if (colonyCount >= GameNumbers.TRIGGER_TRADE_MIN_COLONIES) {
            boolean needTrade = !player.hasUpgrade(GameUnlocks.ABILITY_TRADE);
            boolean needCourier = !player.hasUpgrade(GameUnlocks.ROLE_COURIER);
            if (needTrade && needCourier) {
                player.unlockUpgrade(GameUnlocks.ROLE_COURIER);
                fireLocalizedTrigger(GameUnlocks.ABILITY_TRADE,
                        LanguageStrings.TRIGGER_TRADE_ABILITY_TITLE,
                        LanguageStrings.TRIGGER_TRADE_ABILITY_MSG);
            } else if (needTrade) {
                fireLocalizedTrigger(GameUnlocks.ABILITY_TRADE,
                        LanguageStrings.TRIGGER_TRADE_ABILITY_TITLE,
                        LanguageStrings.TRIGGER_TRADE_ABILITY_MSG);
            } else if (needCourier) {
                fireLocalizedTrigger(GameUnlocks.ROLE_COURIER,
                        LanguageStrings.TRIGGER_COURIER_ROLE_TITLE,
                        LanguageStrings.TRIGGER_COURIER_ROLE_MSG);
            }
        }

        if (colonyCount >= GameNumbers.TRIGGER_MANAGEMENT_MIN_COLONIES && !player.hasUpgrade(GameUnlocks.ABILITY_MANAGEMENT)) {
            fireLocalizedTrigger(GameUnlocks.ABILITY_MANAGEMENT,
                LanguageStrings.TRIGGER_MANAGEMENT_ABILITY_TITLE,
                LanguageStrings.TRIGGER_MANAGEMENT_ABILITY_MSG);
        }

        if (colonyCount >= GameNumbers.TRIGGER_SPREAD_2_MIN_COLONIES && !player.hasUpgrade(GameUnlocks.ABILITY_SPREAD_2)) {
            fireLocalizedTrigger(GameUnlocks.ABILITY_SPREAD_2,
                LanguageStrings.TRIGGER_SPREAD_2_ABILITY_TITLE,
                LanguageStrings.TRIGGER_SPREAD_2_ABILITY_MSG);
        }
        
        if (colonyCount >= GameNumbers.TRIGGER_AUTOMATION_MIN_COLONIES && !player.hasUpgrade(GameUnlocks.ABILITY_AUTOMATION)) {
            fireLocalizedTrigger(GameUnlocks.ABILITY_AUTOMATION,
                LanguageStrings.TRIGGER_AUTOMATION_ABILITY_TITLE,
                LanguageStrings.TRIGGER_AUTOMATION_ABILITY_MSG);
        }

        if (engine.getTradeManager() != null
                && engine.getTradeManager().getActiveTrades().size() >= GameNumbers.TRIGGER_BILATERAL_MIN_TRADES) {
            if (!player.hasUpgrade(GameUnlocks.ABILITY_BILATERAL_TRADE)) {
                fireLocalizedTrigger(GameUnlocks.ABILITY_BILATERAL_TRADE,
                    LanguageStrings.TRIGGER_BILATERAL_TRADE_TITLE,
                    LanguageStrings.TRIGGER_BILATERAL_TRADE_MSG);
            }
        }
    }

    private void checkTunnelRoleUnlock() {
        Colony player = resolvePlayerColony();
        if (player == null || !player.hasUpgrade(GameUnlocks.ABILITY_TUNNELS)) return;

        if (!player.hasUpgrade(GameUnlocks.ROLE_BORER)) {
            fireLocalizedTrigger(GameUnlocks.ROLE_BORER,
                LanguageStrings.TRIGGER_BORER_ROLE_TITLE,
                LanguageStrings.TRIGGER_BORER_ROLE_MSG);
        }
    }

    private void checkAssimilationAbilityUnlock() {
        Colony player = resolvePlayerColony();
        if (player == null || player.getDynasty() == null) return;
        if (player.hasUpgrade(GameUnlocks.ABILITY_ASSIMILATION)) return;

        if (player.getDynasty().getAbsorbedDynastyIds().size() >= GameNumbers.TRIGGER_ASSIMILATION_MIN_ABSORBED) {
            fireLocalizedTrigger(GameUnlocks.ABILITY_ASSIMILATION,
                LanguageStrings.TRIGGER_ASSIMILATION_ABILITY_TITLE,
                LanguageStrings.TRIGGER_ASSIMILATION_ABILITY_MSG);
        }
    }

    private void checkOmnivoreUnlock() {
        Colony player = resolvePlayerColony();
        Dynasty dynasty = player != null ? player.getDynasty() : null;
        if (dynasty == null) return;
        if (!player.hasUpgrade(GameUnlocks.ABILITY_ASSIMILATION)) return;
        if (player.hasUpgrade(GameUnlocks.ABILITY_OMNIVORE)) return;
        if (!dynasty.meetsOmnivorePrerequisites()) return;

        for (Colony member : dynasty.getColonies()) {
            if (member != null && !member.hasBuilding(GameUnlocks.MEAT_CHAMBER_0)) {
                member.unlockBuilding(GameUnlocks.MEAT_CHAMBER_0);
            }
        }
        fireLocalizedTrigger(GameUnlocks.ABILITY_OMNIVORE,
                LanguageStrings.TRIGGER_OMNIVORE_TITLE,
                LanguageStrings.TRIGGER_OMNIVORE_MSG,
                GameNumbers.TRIGGER_OMNIVORE_MIN_OPPOSITE_ASSIMILATIONS);
    }

    private void checkSubtypeHatchUnlock() {
        Colony player = resolvePlayerColony();
        if (player == null || player.hasUpgrade(GameUnlocks.ABILITY_SUBTYPE_HATCH)) {
            return;
        }
        if (!AntModService.hasModAssimilation(player)) {
            return;
        }
        fireLocalizedTrigger(GameUnlocks.ABILITY_SUBTYPE_HATCH,
                LanguageStrings.TRIGGER_SUBTYPE_HATCH_TITLE,
                LanguageStrings.TRIGGER_SUBTYPE_HATCH_MSG);
    }

    private void checkAbilityMenuHint() {
        Colony player = resolvePlayerColony();
        if (player == null || player.hasUpgrade(GameUnlocks.ABILITY_ABILITY)) return;

        boolean hasActionAbilities = player.hasUpgrade(GameUnlocks.ABILITY_FORCED_FLIGHT)
                || player.hasUpgrade(GameUnlocks.ABILITY_MASS_FLIGHT)
                || player.hasUpgrade(GameUnlocks.ABILITY_PHEROMONE_STORM)
                || player.hasUpgrade(GameUnlocks.ABILITY_CREATINE_DIET);
        boolean researchReady = player.hasUpgrade(GameUnlocks.ABILITY_RESEARCH)
                && player.getResearchPoints() >= GameNumbers.TRIGGER_NPC_ABILITY_MENU_MIN_RP;

        if (hasActionAbilities || researchReady) {
            fireLocalizedTrigger(GameUnlocks.ABILITY_ABILITY,
                LanguageStrings.TRIGGER_OPERATIONS_ABILITY_TITLE,
                LanguageStrings.TRIGGER_OPERATIONS_ABILITY_MSG);
        }
    }
    
    private void checkColonyDeath() {
        Colony player = resolvePlayerColony();
        if (colonyDeathFired || player == null || !player.hasUpgrade(GameUnlocks.TYPE_QUEEN)) {
            return;
        }

        Dynasty dynasty = player.getDynasty();
        if (dynasty != null && dynasty.getColonies() != null && !dynasty.getColonies().isEmpty()) {
            for (Colony member : dynasty.getColonies()) {
                if (member != null && member.getQueens() != null && !member.getQueens().isEmpty()) {
                    return;
                }
            }
            colonyDeathFired = true;
            fireColonyDeath();
            return;
        }

        if (player.getQueens() != null && player.getQueens().size() <= 0) {
            colonyDeathFired = true;
            fireColonyDeath();
        }
    }
}