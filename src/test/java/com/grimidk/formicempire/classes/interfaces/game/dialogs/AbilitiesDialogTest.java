package com.grimidk.formicempire.classes.interfaces.game.dialogs;

import com.grimidk.formicempire.classes.entities.dynasty.Colony;
import com.grimidk.formicempire.classes.entities.dynasty.Dynasty;
import com.grimidk.formicempire.classes.entities.world.Hex;
import com.grimidk.formicempire.classes.infrasctructure.Engine;
import com.grimidk.formicempire.classes.infrasctructure.World;
import com.grimidk.formicempire.classes.infrasctructure.i18n.ColonyLogPrefixes;
import com.grimidk.formicempire.classes.infrasctructure.i18n.LanguageStrings;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameNumbers;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameUnlocks;
import org.junit.jupiter.api.Test;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AbilitiesDialogTest {

    @Test
    void liveUpdateEnablesResourceAbilitiesAndShowsActiveMonths() throws Exception {
        Engine engine = new Engine();
        engine.setFreeAbilities(false);
        engine.setInfiniteResearch(false);
        World world = new World();
        Dynasty dynasty = new Dynasty(1, "Test", true, GameConstants.SPECIES_OMNI);
        Colony colony = new Colony(1, "Prime", true);
        dynasty.addColony(colony);
        colony.setDynasty(dynasty);
        dynasty.setOwningWorld(world);
        engine.setWorld(world);
        colony.unlockUpgrade(GameUnlocks.ABILITY_ABILITY);
        colony.unlockUpgrade(GameUnlocks.ABILITY_PHEROMONE_STORM);
        colony.unlockUpgrade(GameUnlocks.ABILITY_CREATINE_DIET);

        SwingUtilities.invokeAndWait(() -> {
            AbilitiesDialog dialog = new AbilitiesDialog(null, colony);
            dialog.refreshDialog();

            List<JButton> buttons = dialog.getTriggerButtons();
            assertEquals(2, buttons.size());
            assertFalse(buttons.get(0).isEnabled());
            assertFalse(buttons.get(1).isEnabled());

            colony.setSyrups(GameNumbers.PHEROMONE_STORM_SYRUP_COST);
            colony.setProtein(GameNumbers.CREATINE_DIET_PROTEIN_COST);
            dialog.syncLiveState();

            assertTrue(buttons.get(0).isEnabled());
            assertTrue(buttons.get(1).isEnabled());

            assertTrue(colony.activatePheromoneStorm());
            assertTrue(colony.activateCreatineDiet());
            dialog.syncLiveState();

            assertFalse(buttons.get(0).isEnabled());
            assertFalse(buttons.get(1).isEnabled());
            List<JLabel> statuses = dialog.getStatusLabels();
            assertTrue(statuses.get(0).getText().contains(String.valueOf(GameNumbers.PHEROMONE_STORM_DURATION_MONTHS)));
            assertTrue(statuses.get(1).getText().contains(String.valueOf(GameNumbers.CREATINE_DIET_DURATION_MONTHS)));
            dialog.dispose();
        });
    }

    @Test
    void massNuptialFlightDoesNotSpendRpWhenNoEligibleColonies() throws Exception {
        Engine engine = new Engine();
        engine.setFreeAbilities(false);
        engine.setInfiniteResearch(false);
        World world = new World();
        Dynasty dynasty = new Dynasty(1, "Test", true, GameConstants.SPECIES_OMNI);
        Colony colony = new Colony(1, "Prime", true);
        Hex hex = new Hex();
        hex.setColony(colony);
        world.getHexes().add(hex);
        dynasty.addColony(colony);
        colony.setDynasty(dynasty);
        dynasty.setOwningWorld(world);
        engine.setWorld(world);
        colony.unlockUpgrade(GameUnlocks.ABILITY_ABILITY);
        colony.unlockUpgrade(GameUnlocks.ABILITY_MASS_FLIGHT);
        colony.unlockUpgrade(GameUnlocks.TYPE_PRINCESS);
        dynasty.setResearchPoints(10_000);

        assertEquals(0, dynasty.countNuptialEligibleColonies(world));
        dynasty.runMassNuptialFlight(world);
        assertEquals(10_000, dynasty.getResearchPoints());

        SwingUtilities.invokeAndWait(() -> {
            AbilitiesDialog dialog = new AbilitiesDialog(null, colony);
            dialog.refreshDialog();
            List<JButton> buttons = dialog.getTriggerButtons();
            assertEquals(1, buttons.size());
            assertFalse(buttons.get(0).isEnabled());
            assertEquals(
                    LanguageStrings.get(LanguageStrings.ABILITY_ERROR_NO_ELIGIBLE_COLONIES),
                    buttons.get(0).getToolTipText());
            dialog.dispose();
        });
    }

    @Test
    void statsDialogColonyLogTabPopulatesEvents() throws Exception {
        Engine engine = new Engine();
        World world = new World();
        Dynasty dynasty = new Dynasty(1, "Test", true, GameConstants.SPECIES_OMNI);
        Colony colony = new Colony(1, "Prime", true);
        dynasty.addColony(colony);
        colony.setDynasty(dynasty);
        dynasty.setOwningWorld(world);
        engine.setWorld(world);

        colony.logEvent(ColonyLogPrefixes.SUCCESS + " Royal L1");
        colony.logHistoryOnly(ColonyLogPrefixes.TRADE + " Routine convoy");

        SwingUtilities.invokeAndWait(() -> {
            StatsDialog dialog = new StatsDialog(null, colony, engine);
            dialog.selectTab(StatsDialog.TAB_COLONY_LOG);
            assertEquals(StatsDialog.TAB_GLOBAL + 1, dialog.getTabCountForTest());
            assertEquals(StatsDialog.TAB_COLONY_LOG, dialog.getSelectedTabIndexForTest());
            assertEquals(2, dialog.getColonyLogRowCountForTest());
            assertEquals("Routine convoy", dialog.getColonyLogCellForTest(0, 3));
            assertEquals("Royal L1", dialog.getColonyLogCellForTest(1, 3));
            dialog.dispose();
        });
    }
}
