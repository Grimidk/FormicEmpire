package com.grimidk.formicempire.classes.interfaces;

import com.grimidk.formicempire.classes.infrasctructure.Engine;
import com.grimidk.formicempire.classes.infrasctructure.i18n.LanguageStrings;
import com.grimidk.formicempire.classes.infrasctructure.managers.GlossaryDiscoveryService.Category;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameUnlocks;
import com.grimidk.formicempire.classes.interfaces.game.dialogs.BuildingTreePanel;
import com.grimidk.formicempire.classes.interfaces.game.dialogs.ResearchTreePanel;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.Scrollable;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HelpPanelGlossaryTest {

    private Engine engine;

    @BeforeEach
    void setUp() {
        engine = new Engine();
        engine.setCheatRevealGlossary(false);
        engine.getGlossaryDiscoveryService().clearAll();
        engine.getGlossaryDiscoveryService().clearDirty();
    }

    @AfterEach
    void tearDown() {
        if (engine != null) {
            engine.setWorld(null);
            engine = null;
        }
    }

    @Test
    void treePanelsRenderFullNodesAndObscureUndiscoveredEntriesInEncyclopediaMode() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ResearchTreePanel researchTree = new ResearchTreePanel(null, engine, null, true);
            researchTree.updateData();
            assertEquals(GameUnlocks.getUpgrades().size(), researchTree.getRenderedNodeCount());
            assertTrue(researchTree.isNodeObscured(GameUnlocks.TYPE_SOLDIER));
            assertFalse(researchTree.isNodeObscured(GameUnlocks.TYPE_WORKER));

            BuildingTreePanel buildingTree = new BuildingTreePanel(null, engine, null, true);
            buildingTree.updateData();
            assertEquals(GameUnlocks.getBuildings().size(), buildingTree.getRenderedNodeCount());
            assertFalse(buildingTree.isNodeObscured(GameUnlocks.ROYAL_CHAMBER_0));
            assertTrue(buildingTree.isNodeObscured(GameUnlocks.ROYAL_CHAMBER_1));

            engine.getGlossaryDiscoveryService().discover(Category.UPGRADE, GameUnlocks.TYPE_SOLDIER.getId());
            engine.getGlossaryDiscoveryService().discover(Category.BUILDING, GameUnlocks.ROYAL_CHAMBER_1.getId());
            assertFalse(researchTree.isNodeObscured(GameUnlocks.TYPE_SOLDIER));
            assertFalse(buildingTree.isNodeObscured(GameUnlocks.ROYAL_CHAMBER_1));

            engine.getGlossaryDiscoveryService().clearAll();
            assertTrue(researchTree.isNodeObscured(GameUnlocks.TYPE_SOLDIER));
            engine.setCheatRevealGlossary(true);
            assertFalse(researchTree.isNodeObscured(GameUnlocks.TYPE_SOLDIER));
            assertFalse(buildingTree.isNodeObscured(GameUnlocks.ROYAL_CHAMBER_1));
        });
    }

    @Test
    void helpPanelObscuresUndiscoveredSpeciesAndSynergiesHidesFromSearchAndRevealsOnDiscoveryOrCheat() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            HelpPanel panel = new HelpPanel(engine);
            panel.ensureTabsContentCurrent();
            JTabbedPane tabs = panel.getMainTabsForTest();
            Component speciesTab = tabs.getComponentAt(1);
            Component synergiesTab = tabs.getComponentAt(8);

            assertTrue(containsUndiscoveredTitle(speciesTab));
            assertFalse(containsText(speciesTab, GameConstants.SPECIES_LEAFCUTTER.getName()));

            JList<?> synergyList = findFirstJList(synergiesTab);
            assertTrue(synergyList != null && synergyList.getModel().getSize() > 0);
            @SuppressWarnings({"unchecked", "rawtypes"})
            JList rawList = synergyList;
            Object firstRendered = rawList.getCellRenderer()
                    .getListCellRendererComponent(rawList, rawList.getModel().getElementAt(0), 0, false, false);
            assertEquals(LanguageStrings.get(LanguageStrings.HELP_UNDISCOVERED_TITLE), extractRenderedText(firstRendered));

            panel.setSearchTextForTest(GameConstants.SPECIES_LEAFCUTTER.getName());
            assertFalse(containsText(tabs.getComponentAt(1), GameConstants.SPECIES_LEAFCUTTER.getName()));

            engine.getGlossaryDiscoveryService().discover(Category.ANT_SPECIES, GameConstants.SPECIES_LEAFCUTTER.getId());
            panel.ensureTabsContentCurrent();
            assertTrue(containsText(tabs.getComponentAt(1), GameConstants.SPECIES_LEAFCUTTER.getName()));

            panel.setSearchTextForTest("");
            engine.getGlossaryDiscoveryService().clearAll();
            panel.ensureTabsContentCurrent();
            assertFalse(containsText(tabs.getComponentAt(1), GameConstants.SPECIES_LEAFCUTTER.getName()));

            engine.setCheatRevealGlossary(true);
            panel.ensureTabsContentCurrent();
            assertTrue(containsText(tabs.getComponentAt(1), GameConstants.SPECIES_LEAFCUTTER.getName()));
            assertTrue(panel.getDiscoveryProgressTextForTest().contains(
                    LanguageStrings.get(LanguageStrings.HELP_DISCOVERY_REVEAL_ALL_BADGE)));

            engine.setCheatRevealGlossary(false);
            panel.ensureTabsContentCurrent();
            assertFalse(containsText(tabs.getComponentAt(1), GameConstants.SPECIES_LEAFCUTTER.getName()));

            engine.getGlossaryDiscoveryService().discoverAll();
            panel.ensureTabsContentCurrent();
            assertTrue(containsText(tabs.getComponentAt(1), GameConstants.SPECIES_LEAFCUTTER.getName()));
            assertFalse(panel.getDiscoveryProgressTextForTest().contains(
                    LanguageStrings.get(LanguageStrings.HELP_DISCOVERY_REVEAL_ALL_BADGE)));

            ResearchTreePanel researchTree = new ResearchTreePanel(null, engine, null, true);
            researchTree.updateData();
            assertFalse(researchTree.isNodeObscured(GameUnlocks.TYPE_SOLDIER));

            BuildingTreePanel buildingTree = new BuildingTreePanel(null, engine, null, true);
            buildingTree.updateData();
            assertFalse(buildingTree.isNodeObscured(GameUnlocks.ROYAL_CHAMBER_1));
        });
    }

    @Test
    void scrollableTabsTrackViewportWidthAlignLeftAndUseUpdatedHintsAndGHotkey() throws Exception {
        String speciesHint = LanguageStrings.get(LanguageStrings.HELP_HINT_SPECIES).toLowerCase();
        assertFalse(speciesHint.contains("play as"));
        assertTrue(speciesHint.contains("encounter"));

        SwingUtilities.invokeAndWait(() -> {
            HelpPanel panel = new HelpPanel(engine);
            panel.ensureTabsContentCurrent();
            panel.setSize(1150, 720);
            panel.doLayout();

            JTabbedPane tabs = panel.getMainTabsForTest();
            assertFalse(containsComponentOfType(tabs.getComponentAt(HelpPanel.TAB_TUTORIALS), JCheckBox.class));
            assertTrue(containsText(tabs.getComponentAt(HelpPanel.TAB_TUTORIALS),
                    LanguageStrings.get(LanguageStrings.HOTKEY_G)));

            int[] verticalTabs = {
                    HelpPanel.TAB_TUTORIALS,
                    HelpPanel.TAB_SPECIES,
                    HelpPanel.TAB_TYPES,
                    HelpPanel.TAB_BUGS,
                    HelpPanel.TAB_ANT_ROLES,
                    HelpPanel.TAB_EMPIRE,
                    HelpPanel.TAB_COMBAT,
                    HelpPanel.TAB_WORLD,
                    HelpPanel.TAB_UI
            };
            for (int tabIndex : verticalTabs) {
                Component tabComp = tabs.getComponentAt(tabIndex);
                List<JScrollPane> scrolls = collectScrollPanes(tabComp);
                assertFalse(scrolls.isEmpty(), "Expected scroll pane in tab " + tabIndex);
                for (JScrollPane scroll : scrolls) {
                    Component view = scroll.getViewport().getView();
                    assertTrue(view instanceof Scrollable, "Expected Scrollable view in tab " + tabIndex);
                    assertTrue(((Scrollable) view).getScrollableTracksViewportWidth());
                }
                List<Container> boxPanels = collectVerticalBoxPanels(tabComp);
                assertFalse(boxPanels.isEmpty(), "Expected BoxLayout Y_AXIS panel in tab " + tabIndex);
                for (Container boxPanel : boxPanels) {
                    Float expectedAlignment = null;
                    for (Component child : boxPanel.getComponents()) {
                        if (child instanceof JComponent jc) {
                            if (expectedAlignment == null) {
                                expectedAlignment = jc.getAlignmentX();
                            }
                            assertEquals(expectedAlignment, jc.getAlignmentX(), 0.001f);
                        }
                    }
                }
            }
        });
    }

    private static boolean containsComponentOfType(Component c, Class<?> type) {
        if (type.isInstance(c)) {
            return true;
        }
        if (c instanceof Container container) {
            for (Component child : container.getComponents()) {
                if (containsComponentOfType(child, type)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static List<JScrollPane> collectScrollPanes(Component c) {
        List<JScrollPane> result = new ArrayList<>();
        if (c instanceof JScrollPane sp) {
            result.add(sp);
            return result;
        }
        if (c instanceof Container container) {
            for (Component child : container.getComponents()) {
                result.addAll(collectScrollPanes(child));
            }
        }
        return result;
    }

    private static List<Container> collectVerticalBoxPanels(Component c) {
        List<Container> result = new ArrayList<>();
        if (c instanceof Container container) {
            if (container.getLayout() instanceof BoxLayout bl && bl.getAxis() == BoxLayout.Y_AXIS) {
                result.add(container);
            }
            for (Component child : container.getComponents()) {
                result.addAll(collectVerticalBoxPanels(child));
            }
        }
        return result;
    }

    private static boolean containsUndiscoveredTitle(Component root) {
        String target = LanguageStrings.get(LanguageStrings.HELP_UNDISCOVERED_TITLE);
        return containsTitledBorderText(root, target);
    }

    private static boolean containsTitledBorderText(Component c, String needle) {
        if (c instanceof javax.swing.JComponent jc && jc.getBorder() instanceof javax.swing.border.TitledBorder tb) {
            String title = tb.getTitle();
            if (title != null && title.contains(needle)) {
                return true;
            }
        }
        if (c instanceof Container container) {
            for (Component child : container.getComponents()) {
                if (containsTitledBorderText(child, needle)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean containsText(Component c, String needle) {
        if (needle == null || needle.isEmpty()) {
            return false;
        }
        if (containsTitledBorderText(c, needle)) {
            return true;
        }
        if (c instanceof JLabel label && label.getText() != null && label.getText().contains(needle)) {
            return true;
        }
        if (c instanceof JTextArea area && area.getText() != null && area.getText().contains(needle)) {
            return true;
        }
        if (c instanceof Container container) {
            for (Component child : container.getComponents()) {
                if (containsText(child, needle)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static JList<?> findFirstJList(Component c) {
        if (c instanceof JList<?> list) {
            return list;
        }
        if (c instanceof Container container) {
            for (Component child : container.getComponents()) {
                JList<?> found = findFirstJList(child);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static String extractRenderedText(Object component) {
        if (component instanceof JLabel label) {
            return label.getText();
        }
        return "";
    }
}
