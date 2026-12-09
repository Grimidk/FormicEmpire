package com.grimidk.formicempire.classes.infrasctructure.managers;

import com.grimidk.formicempire.classes.constants.unlocks.Upgrade;
import com.grimidk.formicempire.classes.entities.critter.Ant;
import com.grimidk.formicempire.classes.entities.dynasty.Colony;
import com.grimidk.formicempire.classes.entities.dynasty.Dynasty;
import com.grimidk.formicempire.classes.infrasctructure.Engine;
import com.grimidk.formicempire.classes.infrasctructure.World;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameNumbers;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameUnlocks;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.SwingUtilities;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TriggerManagerTest {

    @Test
    void registerListenersDoesNotClearListeners() throws Exception {
        Engine engine = new Engine();
        World world = new World();
        Colony colony = new Colony(1, "Test Prime", true);
        TriggerManager manager = new TriggerManager(world, colony, engine);
        manager.addListener(new TriggerManager.TriggerListener() {
            @Override
            public void onUpgradeTriggered(
                    Upgrade unlockedUpgrade,
                    String title,
                    String message) {
            }

            @Override
            public void onColonyDeath() {
            }
        });

        manager.registerListeners();

        Field listenersField = TriggerManager.class.getDeclaredField("listeners");
        listenersField.setAccessible(true);
        @SuppressWarnings("unchecked")
        List<TriggerManager.TriggerListener> listeners =
                (List<TriggerManager.TriggerListener>) listenersField.get(manager);
        assertEquals(1, listeners.size());
    }

    @Test
    void parasiticMiteOutbreakUnlocksFromSisterColonyWithoutBiomeGate() throws Exception {
        Engine engine = new Engine();
        World world = new World();
        Dynasty dynasty = new Dynasty(1, "Test", true, GameConstants.SPECIES_OMNI);

        Colony watched = new Colony(1, "Capital", true);
        Colony satellite = new Colony(2, "Outpost", true);
        dynasty.addColony(watched);
        dynasty.addColony(satellite);
        watched.setDynasty(dynasty);
        satellite.setDynasty(dynasty);
        satellite.setParasiticMites(2_500);

        TriggerManager manager = new TriggerManager(world, watched, engine);
        AtomicReference<Upgrade> unlocked = new AtomicReference<>();
        manager.addListener(new TriggerManager.TriggerListener() {
            @Override
            public void onUpgradeTriggered(Upgrade upgrade, String title, String message) {
                unlocked.set(upgrade);
            }

            @Override
            public void onColonyDeath() {
            }
        });

        Method check = TriggerManager.class.getDeclaredMethod("checkParasiticMiteOutbreak");
        check.setAccessible(true);
        check.invoke(manager);
        SwingUtilities.invokeAndWait(() -> { });

        assertTrue(watched.hasUpgrade(GameUnlocks.ABILITY_PARASITIC_MITE_ALERT));
        assertTrue(watched.hasUpgrade(GameUnlocks.ABILITY_CATCH_SYMBIOTIC_MITE));
        assertEquals(GameUnlocks.ABILITY_PARASITIC_MITE_ALERT, unlocked.get());
    }

    @Test
    void parasiticMiteOutbreakUnlocksNpcSilentlyAndGrantsCatcher() throws Exception {
        Engine engine = new Engine();
        World world = new World();
        Dynasty dynasty = new Dynasty(2, "NPC", false, GameConstants.SPECIES_OMNI);

        Colony npc = new Colony(3, "NPC Nest", false);
        dynasty.addColony(npc);
        npc.setDynasty(dynasty);
        npc.unlockUpgrade(GameUnlocks.ROLE_HUNTER);
        npc.setParasiticMites(1_000);

        TriggerManager manager = new TriggerManager(world, new Colony(1, "Player", true), engine);
        AtomicReference<Upgrade> unlocked = new AtomicReference<>();
        manager.addListener(new TriggerManager.TriggerListener() {
            @Override
            public void onUpgradeTriggered(Upgrade upgrade, String title, String message) {
                unlocked.set(upgrade);
            }

            @Override
            public void onColonyDeath() {
            }
        });

        Method check = TriggerManager.class.getDeclaredMethod("applyParasiticMiteUnlockIfEligible",
                Colony.class, boolean.class);
        check.setAccessible(true);
        check.invoke(manager, npc, false);
        SwingUtilities.invokeAndWait(() -> { });

        assertTrue(npc.hasUpgrade(GameUnlocks.ABILITY_PARASITIC_MITE_ALERT));
        assertTrue(npc.hasUpgrade(GameUnlocks.ABILITY_CATCH_SYMBIOTIC_MITE));
        assertTrue(npc.hasUpgrade(GameUnlocks.ROLE_CATCHER));
        assertEquals(null, unlocked.get());
    }

    @Test
    void soldierUnlockGrantsHunterWarriorMilitiaInOnePopup() throws Exception {
        Engine engine = new Engine();
        World world = new World();
        Dynasty dynasty = new Dynasty(1, "Test", true, GameConstants.SPECIES_OMNI);
        Colony colony = new Colony(1, "Capital", true);
        dynasty.addColony(colony);
        colony.setDynasty(dynasty);
        colony.unlockUpgrade(GameUnlocks.TYPE_SOLDIER);

        TriggerManager manager = new TriggerManager(world, colony, engine);
        AtomicReference<Upgrade> unlocked = new AtomicReference<>();
        AtomicInteger popups = new AtomicInteger();
        manager.addListener(new TriggerManager.TriggerListener() {
            @Override
            public void onUpgradeTriggered(Upgrade upgrade, String title, String message) {
                unlocked.set(upgrade);
                popups.incrementAndGet();
            }

            @Override
            public void onColonyDeath() {
            }
        });

        Method check = TriggerManager.class.getDeclaredMethod("checkSoldierRoleUnlocks");
        check.setAccessible(true);
        check.invoke(manager);
        SwingUtilities.invokeAndWait(() -> { });

        assertEquals(1, popups.get());
        assertEquals(GameUnlocks.ROLE_HUNTER, unlocked.get());
        assertTrue(colony.hasUpgrade(GameUnlocks.ROLE_HUNTER));
        assertTrue(colony.hasUpgrade(GameUnlocks.ROLE_WARRIOR));
        assertTrue(colony.hasUpgrade(GameUnlocks.ROLE_MILITIA));
    }

    @Test
    void breederAndSpreadUnlockInOnePopup() throws Exception {
        Engine engine = new Engine();
        World world = new World();
        Dynasty dynasty = new Dynasty(1, "Test", true, GameConstants.SPECIES_OMNI);
        Colony colony = new Colony(1, "Capital", true);
        dynasty.addColony(colony);
        colony.setDynasty(dynasty);
        colony.unlockUpgrade(GameUnlocks.TYPE_PRINCESS);

        TriggerManager manager = new TriggerManager(world, colony, engine);
        AtomicInteger popups = new AtomicInteger();
        AtomicReference<Upgrade> unlocked = new AtomicReference<>();
        manager.addListener(new TriggerManager.TriggerListener() {
            @Override
            public void onUpgradeTriggered(Upgrade upgrade, String title, String message) {
                unlocked.set(upgrade);
                popups.incrementAndGet();
            }

            @Override
            public void onColonyDeath() {
            }
        });

        Method check = TriggerManager.class.getDeclaredMethod("checkBreederAndSpreadUnlock");
        check.setAccessible(true);
        check.invoke(manager);
        SwingUtilities.invokeAndWait(() -> { });

        assertEquals(1, popups.get());
        assertEquals(GameUnlocks.ABILITY_SPREAD, unlocked.get());
        assertTrue(colony.hasUpgrade(GameUnlocks.ROLE_BREEDER));
        assertTrue(colony.hasUpgrade(GameUnlocks.ABILITY_SPREAD));
    }

    @Test
    void tradeAndCourierUnlockInOnePopup() throws Exception {
        Engine engine = new Engine();
        World world = new World();
        Dynasty dynasty = new Dynasty(1, "Test", true, GameConstants.SPECIES_OMNI);
        Colony capital = new Colony(1, "Capital", true);
        Colony a = new Colony(2, "A", true);
        Colony b = new Colony(3, "B", true);
        dynasty.addColony(capital);
        dynasty.addColony(a);
        dynasty.addColony(b);
        capital.setDynasty(dynasty);
        a.setDynasty(dynasty);
        b.setDynasty(dynasty);
        capital.unlockUpgrade(GameUnlocks.ABILITY_DYNASTY);

        TriggerManager manager = new TriggerManager(world, capital, engine);
        AtomicInteger popups = new AtomicInteger();
        AtomicReference<Upgrade> unlocked = new AtomicReference<>();
        manager.addListener(new TriggerManager.TriggerListener() {
            @Override
            public void onUpgradeTriggered(Upgrade upgrade, String title, String message) {
                unlocked.set(upgrade);
                popups.incrementAndGet();
            }

            @Override
            public void onColonyDeath() {
            }
        });

        Method check = TriggerManager.class.getDeclaredMethod("checkDynastyTriggers");
        check.setAccessible(true);
        check.invoke(manager);
        SwingUtilities.invokeAndWait(() -> { });

        assertEquals(1, popups.get());
        assertEquals(GameUnlocks.ABILITY_TRADE, unlocked.get());
        assertTrue(capital.hasUpgrade(GameUnlocks.ABILITY_TRADE));
        assertTrue(capital.hasUpgrade(GameUnlocks.ROLE_COURIER));
    }

    @Test
    void existingScoutUnlockGrantsHuntsAbilityWithPopup() throws Exception {
        Engine engine = new Engine();
        World world = new World();
        Dynasty dynasty = new Dynasty(1, "Test", true, GameConstants.SPECIES_OMNI);
        Colony colony = new Colony(1, "Capital", true);
        dynasty.addColony(colony);
        colony.setDynasty(dynasty);
        colony.unlockUpgrade(GameUnlocks.ROLE_SCOUT);

        TriggerManager manager = new TriggerManager(world, colony, engine);
        AtomicReference<Upgrade> unlocked = new AtomicReference<>();
        manager.addListener(new TriggerManager.TriggerListener() {
            @Override
            public void onUpgradeTriggered(Upgrade upgrade, String title, String message) {
                unlocked.set(upgrade);
            }

            @Override
            public void onColonyDeath() {
            }
        });

        Method check = TriggerManager.class.getDeclaredMethod("checkHuntsAbilityUnlock");
        check.setAccessible(true);
        check.invoke(manager);
        SwingUtilities.invokeAndWait(() -> { });

        assertTrue(colony.hasUpgrade(GameUnlocks.ABILITY_HUNTS));
        assertEquals(GameUnlocks.ABILITY_HUNTS, unlocked.get());
    }

    @Test
    void abilityMenuUnlocksViaResearchPointsThresholdNotAtZero() throws Exception {
        Engine engine = new Engine();
        World world = new World();
        Dynasty dynasty = new Dynasty(1, "Test", true, GameConstants.SPECIES_OMNI);
        Colony colony = new Colony(1, "Capital", true);
        dynasty.addColony(colony);
        colony.setDynasty(dynasty);
        colony.unlockUpgrade(GameUnlocks.ABILITY_RESEARCH);

        TriggerManager manager = new TriggerManager(world, colony, engine);
        Method check = TriggerManager.class.getDeclaredMethod("checkAbilityMenuHint");
        check.setAccessible(true);

        check.invoke(manager);
        SwingUtilities.invokeAndWait(() -> { });
        assertFalse(colony.hasUpgrade(GameUnlocks.ABILITY_ABILITY));

        dynasty.setResearchPoints(GameNumbers.TRIGGER_NPC_ABILITY_MENU_MIN_RP);
        check.invoke(manager);
        SwingUtilities.invokeAndWait(() -> { });
        assertTrue(colony.hasUpgrade(GameUnlocks.ABILITY_ABILITY));
    }

    @Test
    void colonyDeathFallsBackToSurvivingDynastyColonyUntilAllQueensGone() throws Exception {
        Engine engine = new Engine();
        World world = new World();
        Dynasty dynasty = new Dynasty(1, "Test", true, GameConstants.SPECIES_OMNI);
        Colony capital = new Colony(1, "Capital", true);
        Colony survivor = new Colony(2, "Survivor", true);
        dynasty.addColony(capital);
        dynasty.addColony(survivor);
        capital.setDynasty(dynasty);
        survivor.setDynasty(dynasty);
        capital.unlockUpgrade(GameUnlocks.TYPE_QUEEN);
        survivor.getQueens().add(new Ant(survivor, GameConstants.CLASS_QUEEN));

        TriggerManager manager = new TriggerManager(world, capital, engine);
        AtomicBoolean died = new AtomicBoolean(false);
        manager.addListener(new TriggerManager.TriggerListener() {
            @Override
            public void onUpgradeTriggered(Upgrade upgrade, String title, String message) {
            }

            @Override
            public void onColonyDeath() {
                died.set(true);
            }
        });

        Method checkDeath = TriggerManager.class.getDeclaredMethod("checkColonyDeath");
        checkDeath.setAccessible(true);
        checkDeath.invoke(manager);
        SwingUtilities.invokeAndWait(() -> { });
        assertFalse(died.get());

        survivor.getQueens().clear();
        checkDeath.invoke(manager);
        SwingUtilities.invokeAndWait(() -> { });
        assertTrue(died.get());
    }

    @Test
    void triggerReportsNewlyDiscoveredFlagFromDeviceGlossary() throws Exception {
        Engine engine = new Engine();
        engine.getGlossaryDiscoveryService().clearAll();
        World world = new World();
        Dynasty dynasty1 = new Dynasty(1, "Test Dynasty", true, GameConstants.SPECIES_OMNI);
        Colony colony = new Colony(1, "Test Prime", true);
        dynasty1.addColony(colony);
        colony.setDynasty(dynasty1);
        colony.unlockUpgrade(GameUnlocks.ROLE_BUILDER);

        TriggerManager manager = new TriggerManager(world, colony, engine);
        AtomicBoolean sawNewFlag = new AtomicBoolean(false);
        manager.addListener(new TriggerManager.TriggerListener() {
            @Override
            public void onUpgradeTriggered(Upgrade unlockedUpgrade, String title, String message) {
            }

            @Override
            public void onUpgradeTriggered(Upgrade unlockedUpgrade, String title, String message, boolean newlyDiscovered) {
                sawNewFlag.set(newlyDiscovered);
            }

            @Override
            public void onColonyDeath() {
            }
        });

        Method checkBuild = TriggerManager.class.getDeclaredMethod("checkBuildAbilityUnlock");
        checkBuild.setAccessible(true);

        checkBuild.invoke(manager);
        SwingUtilities.invokeAndWait(() -> { });
        assertTrue(sawNewFlag.get());

        Dynasty dynasty2 = new Dynasty(2, "Second Dynasty", true, GameConstants.SPECIES_OMNI);
        Colony colony2 = new Colony(2, "Second Colony", true);
        dynasty2.addColony(colony2);
        colony2.setDynasty(dynasty2);
        colony2.unlockUpgrade(GameUnlocks.ROLE_BUILDER);
        engine.getGlossaryDiscoveryService().discover(
                GlossaryDiscoveryService.Category.UPGRADE, GameUnlocks.ABILITY_BUILD.getId());
        TriggerManager manager2 = new TriggerManager(world, colony2, engine);
        AtomicBoolean sawRepeatFlag = new AtomicBoolean(true);
        manager2.addListener(new TriggerManager.TriggerListener() {
            @Override
            public void onUpgradeTriggered(Upgrade unlockedUpgrade, String title, String message) {
            }

            @Override
            public void onUpgradeTriggered(Upgrade unlockedUpgrade, String title, String message, boolean newlyDiscovered) {
                sawRepeatFlag.set(newlyDiscovered);
            }

            @Override
            public void onColonyDeath() {
            }
        });

        checkBuild.invoke(manager2);
        SwingUtilities.invokeAndWait(() -> { });
        assertFalse(sawRepeatFlag.get());
    }
}
