package com.grimidk.formicempire.classes.entities.services.shared;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.grimidk.formicempire.classes.entities.critter.Ant;
import com.grimidk.formicempire.classes.entities.dynasty.Colony;
import com.grimidk.formicempire.classes.entities.dynasty.Dynasty;
import com.grimidk.formicempire.classes.entities.world.Hex;
import com.grimidk.formicempire.classes.entities.world.ResourceSource;
import com.grimidk.formicempire.classes.entities.world.Tunnel;
import com.grimidk.formicempire.classes.entities.services.shared.TriggerProgressService.TriggerProgress;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameNumbers;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameUnlocks;

class TriggerProgressServiceTest {

    private Dynasty dynasty;
    private Colony colony;

    @BeforeEach
    void setUp() {
        dynasty = new Dynasty(1, "Test", true, GameConstants.SPECIES_OMNI);
        colony = new Colony(1, "Prime", true);
        dynasty.addColony(colony);
        colony.setDynasty(dynasty);
    }

    @Test
    void showsPartialColonyProgressAndUnlockedEntries() {
        dynasty.addColony(new Colony(2, "Secundus", false));
        dynasty.addColony(new Colony(3, "Tertius", false));
        colony.unlockUpgrade(GameUnlocks.ABILITY_DYNASTY);
        colony.unlockUpgrade(GameUnlocks.ABILITY_TRADE);

        List<TriggerProgress> visible = TriggerProgressService.getVisible(colony, null);
        TriggerProgress dynastyProgress = find(visible, GameUnlocks.ABILITY_DYNASTY);
        TriggerProgress management = find(visible, GameUnlocks.ABILITY_MANAGEMENT);

        assertTrue(dynastyProgress != null && dynastyProgress.isUnlocked());
        assertTrue(management != null);
        assertFalse(management.isUnlocked());
        assertEquals(3, management.getCurrent());
        assertEquals(GameNumbers.TRIGGER_MANAGEMENT_MIN_COLONIES, management.getRequired());
    }

    @Test
    void hidesCompletedUnlessRequested() {
        colony.unlockUpgrade(GameUnlocks.ABILITY_DYNASTY);
        dynasty.addColony(new Colony(2, "Secundus", false));
        dynasty.addColony(new Colony(3, "Tertius", false));

        List<TriggerProgress> hidden = TriggerProgressService.getVisible(colony, null, false);
        assertTrue(find(hidden, GameUnlocks.ABILITY_DYNASTY) == null);
        assertTrue(find(hidden, GameUnlocks.ABILITY_MANAGEMENT) != null);

        List<TriggerProgress> shown = TriggerProgressService.getVisible(colony, null, true);
        assertTrue(find(shown, GameUnlocks.ABILITY_DYNASTY) != null);
    }

    @Test
    void autoTunnelsHiddenUntilAutomationUnlocked() {
        Tunnel tunnel = new Tunnel(new Hex(), new Hex(), 100);
        tunnel.restoreState(100, true);
        dynasty.addTunnel(tunnel);

        List<TriggerProgress> before = TriggerProgressService.getVisible(colony, null);
        assertTrue(find(before, GameUnlocks.ABILITY_AUTO_TUNNELS) == null);

        colony.unlockUpgrade(GameUnlocks.ABILITY_AUTOMATION);
        List<TriggerProgress> after = TriggerProgressService.getVisible(colony, null);
        TriggerProgress tunnels = find(after, GameUnlocks.ABILITY_AUTO_TUNNELS);
        assertTrue(tunnels != null);
        assertEquals(1, tunnels.getCurrent());
        assertEquals(GameNumbers.AUTO_UPGRADE_MIN_COMPLETE_TUNNELS, tunnels.getRequired());
    }

    @Test
    void parasiticMitesShowsDynastyResourceProgressWithoutBiomeGate() {
        colony.setPlants(2_000);
        Colony satellite = new Colony(2, "Secundus", true);
        dynasty.addColony(satellite);
        satellite.setDynasty(dynasty);
        satellite.setPlants(8_500);

        List<TriggerProgress> visible = TriggerProgressService.getVisible(colony, null);
        TriggerProgress mites = find(visible, GameUnlocks.ABILITY_PARASITIC_MITE_ALERT);
        assertTrue(mites != null);
        assertFalse(mites.isUnlocked());
        assertEquals(8_500, mites.getCurrent());
        assertEquals(GameNumbers.PARASITIC_MITE_RESOURCE_THRESHOLD, mites.getRequired());
    }

    @Test
    void parasiticMitesShowsWhenUnlocked() {
        colony.unlockUpgrade(GameUnlocks.ABILITY_PARASITIC_MITE_ALERT);

        List<TriggerProgress> visible = TriggerProgressService.getVisible(colony, null, true);
        TriggerProgress mites = find(visible, GameUnlocks.ABILITY_PARASITIC_MITE_ALERT);
        assertTrue(mites != null && mites.isUnlocked());
    }

    @Test
    void minerHiddenUntilSoldierTypeUnlocked() {
        colony.unlockBuilding(GameUnlocks.ROYAL_CHAMBER_3);
        List<TriggerProgress> before = TriggerProgressService.getVisible(colony, null);
        assertTrue(find(before, GameUnlocks.ROLE_MINER) == null);

        colony.unlockUpgrade(GameUnlocks.TYPE_SOLDIER);
        List<TriggerProgress> after = TriggerProgressService.getVisible(colony, null);
        TriggerProgress miner = find(after, GameUnlocks.ROLE_MINER);
        assertTrue(miner != null);
        assertFalse(miner.isUnlocked());
        assertEquals(1, miner.getCurrent());
        assertEquals(GameNumbers.TRIGGER_MINER_TIER3_BUILDINGS, miner.getRequired());
    }

    @Test
    void minerCountsTier3BuildingsAcrossDynasty() {
        colony.unlockUpgrade(GameUnlocks.TYPE_SOLDIER);
        colony.unlockBuilding(GameUnlocks.ROYAL_CHAMBER_3);
        colony.unlockBuilding(GameUnlocks.EGG_CHAMBER_3);
        Colony satellite = new Colony(2, "Secundus", false);
        dynasty.addColony(satellite);
        satellite.setDynasty(dynasty);
        satellite.unlockBuilding(GameUnlocks.EGG_CHAMBER_3);
        satellite.unlockBuilding(GameUnlocks.BUILDING_COMPOSTER);
        satellite.unlockBuilding(GameUnlocks.PLANT_CHAMBER_3);

        List<TriggerProgress> visible = TriggerProgressService.getVisible(colony, null);
        TriggerProgress miner = find(visible, GameUnlocks.ROLE_MINER);
        assertTrue(miner != null);
        assertEquals(5, miner.getCurrent());
    }

    @Test
    void findReturnsProgressEvenWhenNotVisibleYet() {
        TriggerProgress researcher = TriggerProgressService.find(colony, null, GameUnlocks.ROLE_RESEARCHER);
        assertTrue(researcher != null);
        assertFalse(researcher.isUnlocked());
        assertEquals(GameNumbers.TRIGGER_RESEARCHER_MIN_MONTHS, researcher.getRequired());
    }

    @Test
    void indexByUpgradeMatchesFindForEachEntry() {
        var indexed = TriggerProgressService.indexByUpgrade(colony, null);
        assertFalse(indexed.isEmpty());
        for (var entry : indexed.entrySet()) {
            TriggerProgress found = TriggerProgressService.find(colony, null, entry.getKey());
            assertTrue(found != null);
            assertEquals(entry.getValue().getUpgrade(), found.getUpgrade());
            assertEquals(entry.getValue().getCurrent(), found.getCurrent());
            assertEquals(entry.getValue().getRequired(), found.getRequired());
            assertEquals(entry.getValue().isUnlocked(), found.isUnlocked());
            assertEquals(entry.getValue().isGateMet(), found.isGateMet());
        }
    }

    @Test
    void scoutProgressCountsMeatHarvestAsWellAsPlants() {
        ResourceSource meat = new ResourceSource(GameConstants.RESOURCE_MEAT, 600, 1000, 0, 0);
        colony.getLocationService().addSource(colony, meat);

        TriggerProgress scout = TriggerProgressService.find(colony, null, GameUnlocks.ROLE_SCOUT);
        assertTrue(scout != null);
        assertEquals(400, scout.getCurrent());
    }

    @Test
    void commanderGateRequiresMultiQueenColonyInDynasty() {
        TriggerProgress before = TriggerProgressService.find(colony, null, GameUnlocks.ROLE_COMMANDER);
        assertTrue(before != null);
        assertFalse(before.isGateMet());

        colony.getQueens().add(new Ant(colony, GameConstants.CLASS_QUEEN));
        colony.getQueens().add(new Ant(colony, GameConstants.CLASS_QUEEN));

        TriggerProgress after = TriggerProgressService.find(colony, null, GameUnlocks.ROLE_COMMANDER);
        assertTrue(after != null);
        assertTrue(after.isGateMet());
    }

    @Test
    void policeProgressUsesDynastyRankEvenWhenColonyRankIsColony() {
        colony.setRank(GameConstants.RANK_COLONY);
        dynasty.setRank(GameConstants.RANK_DUCHY);

        TriggerProgress police = TriggerProgressService.find(colony, null, GameUnlocks.ROLE_POLICE);
        assertTrue(police != null);
        assertEquals(GameConstants.RANK_DUCHY.getId(), police.getCurrent());
        assertEquals(GameConstants.RANK_DUCHY.getId(), police.getRequired());
    }

    private static TriggerProgress find(List<TriggerProgress> list, Object upgrade) {
        for (TriggerProgress progress : list) {
            if (progress.getUpgrade() == upgrade) {
                return progress;
            }
        }
        return null;
    }
}
