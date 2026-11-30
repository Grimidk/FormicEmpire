package com.grimidk.formicempire.classes.interfaces;

import com.grimidk.formicempire.classes.constants.critter.Skill;
import com.grimidk.formicempire.classes.constants.critter.Species;
import com.grimidk.formicempire.classes.constants.critter.ant.AntRole;
import com.grimidk.formicempire.classes.constants.critter.ant.AntSpecies;
import com.grimidk.formicempire.classes.constants.critter.ant.SpeciesDiet;
import com.grimidk.formicempire.classes.constants.critter.ant.AntClass;
import com.grimidk.formicempire.classes.constants.critter.ant.AntMod;
import com.grimidk.formicempire.classes.constants.critter.ant.AntModProfile;
import com.grimidk.formicempire.classes.constants.critter.ant.AntModSlot;
import com.grimidk.formicempire.classes.constants.dynasty.BattleLine;
import com.grimidk.formicempire.classes.constants.dynasty.WarStagePhase;
import com.grimidk.formicempire.classes.constants.dynasty.WarStanding;
import com.grimidk.formicempire.classes.constants.dynasty.colony.ColonyLoyalty;
import com.grimidk.formicempire.classes.constants.dynasty.colony.ColonyLoyaltyModifier;
import com.grimidk.formicempire.classes.constants.dynasty.DiplomaticReputation;
import com.grimidk.formicempire.classes.constants.dynasty.Rank;
import com.grimidk.formicempire.classes.constants.dynasty.TradeMethod;
import com.grimidk.formicempire.classes.constants.misc.GameSpeed;
import com.grimidk.formicempire.classes.constants.misc.ResourceType;
import com.grimidk.formicempire.classes.constants.misc.Tier;
import com.grimidk.formicempire.classes.constants.unlocks.Assimilation;
import com.grimidk.formicempire.classes.constants.unlocks.Building;
import com.grimidk.formicempire.classes.constants.unlocks.Synergy;
import com.grimidk.formicempire.classes.constants.unlocks.Upgrade;
import com.grimidk.formicempire.classes.constants.world.Biome;
import com.grimidk.formicempire.classes.constants.world.DisasterType;
import com.grimidk.formicempire.classes.constants.world.Humidity;
import com.grimidk.formicempire.classes.constants.world.MoonPhase;
import com.grimidk.formicempire.classes.constants.world.Season;
import com.grimidk.formicempire.classes.constants.world.Temperature;
import com.grimidk.formicempire.classes.constants.world.TimeOfDay;
import com.grimidk.formicempire.classes.constants.world.Weather;
import com.grimidk.formicempire.classes.entities.dynasty.Colony;
import com.grimidk.formicempire.classes.infrasctructure.Engine;
import com.grimidk.formicempire.classes.interfaces.game.TutorialSpotlightOverlay;
import com.grimidk.formicempire.classes.interfaces.game.dialogs.BuildingTreePanel;
import com.grimidk.formicempire.classes.interfaces.game.dialogs.ResearchTreePanel;
import com.grimidk.formicempire.classes.interfaces.game.dialogs.ZeroDialog;
import com.grimidk.formicempire.classes.interfaces.ui.AssetStyles;
import com.grimidk.formicempire.classes.interfaces.ui.util.HelpAnimatedSpriteLabel;
import com.grimidk.formicempire.classes.interfaces.ui.util.UiDialogUtils;
import com.grimidk.formicempire.classes.infrasctructure.assets.ClasspathTextFiles;
import com.grimidk.formicempire.classes.infrasctructure.managers.GlossaryDiscoveryService;
import com.grimidk.formicempire.classes.infrasctructure.managers.GlossaryDiscoveryService.Category;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameUnlocks;
import com.grimidk.formicempire.classes.infrasctructure.i18n.LanguageStrings;
import com.grimidk.formicempire.classes.constants.Constant;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.AncestorEvent;
import javax.swing.event.AncestorListener;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import javax.swing.text.html.HTMLEditorKit;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

public class HelpPanel extends JPanel {
    public static final int TAB_TUTORIALS = 0;
    public static final int TAB_SPECIES = 1;
    public static final int TAB_TYPES = 2;
    public static final int TAB_BUGS = 3;
    public static final int TAB_ANT_ROLES = 4;
    public static final int TAB_EMPIRE = 5;
    public static final int TAB_UPGRADES = 6;
    public static final int TAB_BUILDINGS = 7;
    public static final int TAB_SYNERGIES = 8;
    public static final int TAB_COMBAT = 9;
    public static final int TAB_WORLD = 10;
    public static final int TAB_UI = 11;

    private final MainFrame frame;
    private final Engine directEngine;
    private final boolean inDialog;
    private final JTabbedPane mainTabs;
    private final JButton backButton;
    private final JLabel discoveryProgressLabel;
    private final JLabel searchLabel;
    private final JTextField searchField;
    private final JComboBox<String> filterCombo;
    private boolean tabsContentDirty;
    private long lastGlossaryVersion = -1L;
    private boolean lastCheatReveal;
    private int filterMode;
    private String searchQuery = "";
    private boolean updatingToolbar;

    public HelpPanel(MainFrame frame) {
        this(frame, null, false);
    }

    public HelpPanel(MainFrame frame, boolean isInDialog) {
        this(frame, null, isInDialog);
    }

    HelpPanel(Engine directEngine) {
        this(null, directEngine, true);
    }

    private HelpPanel(MainFrame frame, Engine directEngine, boolean isInDialog) {
        this.frame = frame;
        this.directEngine = directEngine;
        this.inDialog = isInDialog;
        setLayout(new BorderLayout());
        setBackground(AssetStyles.BACKGROUND_COLOR);

        JPanel toolbar = new JPanel(new BorderLayout(12, 0));
        toolbar.setBackground(AssetStyles.BACKGROUND_SECONDARY);
        toolbar.setBorder(new EmptyBorder(6, 10, 6, 10));

        discoveryProgressLabel = new JLabel();
        discoveryProgressLabel.setFont(AssetStyles.FONT_BOLD);
        discoveryProgressLabel.setForeground(AssetStyles.FONT_COLOR_HEADER);
        toolbar.add(discoveryProgressLabel, BorderLayout.WEST);

        JPanel filterPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        filterPanel.setOpaque(false);

        searchLabel = new JLabel(LanguageStrings.get(LanguageStrings.HELP_SEARCH_LABEL));
        searchLabel.setFont(AssetStyles.FONT_NORMAL);
        searchLabel.setForeground(AssetStyles.FONT_COLOR);
        filterPanel.add(searchLabel);

        searchField = new JTextField(16);
        AssetStyles.styleTextField(searchField);
        searchField.setPreferredSize(new Dimension(180, Math.max(AssetStyles.MIN_CONTROL_HIT_SIZE, searchField.getPreferredSize().height)));
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                onSearchChanged();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                onSearchChanged();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                onSearchChanged();
            }
        });
        filterPanel.add(searchField);

        filterCombo = new JComboBox<>();
        AssetStyles.styleComboBox(filterCombo);
        rebuildFilterComboItems();
        filterCombo.addActionListener(e -> onFilterChanged());
        filterPanel.add(filterCombo);

        toolbar.add(filterPanel, BorderLayout.EAST);
        add(toolbar, BorderLayout.NORTH);

        mainTabs = new JTabbedPane();
        AssetStyles.styleTabbedPane(mainTabs);

        backButton = new JButton();
        
        initTabs();
        
        setupTabPaneNavigation(mainTabs);
        add(mainTabs, BorderLayout.CENTER);

        JPanel southPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        southPanel.setBackground(AssetStyles.BACKGROUND_COLOR);

        AssetStyles.styleButton(backButton);
        backButton.addActionListener(e -> {
            if (inDialog) {
                Window window = SwingUtilities.getWindowAncestor(this);
                if (window instanceof JDialog) {
                    window.dispose();
                }
            } else {
                this.frame.showCard(MainFrame.CARD_INIT);
            }
        });
        
        setupButtonNavigation(backButton);
        
        southPanel.add(backButton);
        add(southPanel, BorderLayout.SOUTH);
        
        backButton.setText(LanguageStrings.get(LanguageStrings.UI_BACK));

        addAncestorListener(new AncestorListener() {
            @Override
            public void ancestorAdded(AncestorEvent event) {
                ensureTabsContentCurrent();
                backButton.requestFocusInWindow();
            }

            @Override
            public void ancestorRemoved(AncestorEvent event) {}

            @Override
            public void ancestorMoved(AncestorEvent event) {}
        });
    }

    private void onSearchChanged() {
        if (updatingToolbar) {
            return;
        }
        String next = searchField.getText();
        searchQuery = next != null ? next.trim().toLowerCase(Locale.ROOT) : "";
        tabsContentDirty = true;
        ensureTabsContentCurrent();
    }

    private void onFilterChanged() {
        if (updatingToolbar) {
            return;
        }
        int idx = filterCombo.getSelectedIndex();
        filterMode = idx >= 0 && idx <= 2 ? idx : 0;
        tabsContentDirty = true;
        ensureTabsContentCurrent();
    }

    private void rebuildFilterComboItems() {
        updatingToolbar = true;
        try {
            DefaultComboBoxModel<String> model = new DefaultComboBoxModel<>();
            model.addElement(LanguageStrings.get(LanguageStrings.HELP_FILTER_ALL));
            model.addElement(LanguageStrings.get(LanguageStrings.HELP_FILTER_DISCOVERED));
            model.addElement(LanguageStrings.get(LanguageStrings.HELP_FILTER_UNDISCOVERED));
            filterCombo.setModel(model);
            filterCombo.setSelectedIndex(filterMode >= 0 && filterMode <= 2 ? filterMode : 0);
        } finally {
            updatingToolbar = false;
        }
    }

    public void markDirty() {
        tabsContentDirty = true;
    }

    private Engine resolveEngine() {
        return directEngine != null ? directEngine : (frame != null ? frame.getEngine() : null);
    }

    private GlossaryDiscoveryService resolveDiscoveryService() {
        Engine engine = resolveEngine();
        if (engine == null) {
            return null;
        }
        return engine.getGlossaryDiscoveryService();
    }

    private boolean isRevealAllGlossary() {
        Engine engine = resolveEngine();
        return engine != null && engine.isCheatRevealGlossary();
    }

    private boolean isDiscovered(Category category, int id) {
        GlossaryDiscoveryService service = resolveDiscoveryService();
        boolean revealAll = isRevealAllGlossary();
        if (service == null) {
            return revealAll || GlossaryDiscoveryService.isStarter(category, id);
        }
        return service.isDiscovered(category, id, revealAll);
    }

    private boolean passesFilter(boolean discovered, String searchableText) {
        if (filterMode == 1 && !discovered) {
            return false;
        }
        if (filterMode == 2 && discovered) {
            return false;
        }
        if (searchQuery != null && !searchQuery.isEmpty()) {
            if (!discovered) {
                return false;
            }
            String hay = searchableText != null ? searchableText.toLowerCase(Locale.ROOT) : "";
            return hay.contains(searchQuery);
        }
        return true;
    }

    private void updateDiscoveryProgressLabel() {
        GlossaryDiscoveryService service = resolveDiscoveryService();
        boolean revealAll = isRevealAllGlossary();
        int total = service != null ? service.countDiscoverableTotal() : 0;
        int discoveredCount = service != null ? service.countDiscoveredTotal(revealAll) : 0;
        int pct = total > 0 ? (int) Math.round((discoveredCount * 100.0) / total) : 0;
        String text = LanguageStrings.format(
                LanguageStrings.HELP_DISCOVERY_PROGRESS_FMT,
                AssetStyles.formatNumber(discoveredCount),
                AssetStyles.formatNumber(total),
                pct);
        if (revealAll) {
            text = text + " " + LanguageStrings.get(LanguageStrings.HELP_DISCOVERY_REVEAL_ALL_BADGE);
        }
        discoveryProgressLabel.setText(text);
    }

    private static final class VerticalScrollPanel extends JPanel implements Scrollable {
        private VerticalScrollPanel() {
            this(10);
        }

        private VerticalScrollPanel(int padding) {
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setBackground(AssetStyles.BACKGROUND_COLOR);
            setBorder(padding > 0 ? new EmptyBorder(padding, padding, padding, padding) : null);
        }

        @Override
        protected void addImpl(Component comp, Object constraints, int index) {
            if (comp instanceof JComponent jc) {
                jc.setAlignmentX(Component.LEFT_ALIGNMENT);
            }
            super.addImpl(comp, constraints, index);
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return Math.max(visibleRect.height - 16, 16);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    private static final class ScrollableTopHost extends JPanel implements Scrollable {
        private ScrollableTopHost(JComponent content) {
            super(new BorderLayout());
            setBackground(AssetStyles.BACKGROUND_COLOR);
            add(content, BorderLayout.NORTH);
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return Math.max(visibleRect.height - 16, 16);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    private static JScrollPane createVerticalScrollPane(JPanel content) {
        JScrollPane scrollPane = new JScrollPane(new ScrollableTopHost(content));
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        scrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.setBorder(null);
        return scrollPane;
    }

    private JPanel buildObscuredEntryCard(JPanel parent, String hintKey) {
        JPanel entry = new JPanel(new BorderLayout(10, 0));
        entry.setBackground(AssetStyles.BACKGROUND_COLOR);
        entry.setBorder(BorderFactory.createTitledBorder(
                AssetStyles.PANEL_BORDER,
                LanguageStrings.get(LanguageStrings.HELP_UNDISCOVERED_TITLE),
                javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION,
                javax.swing.border.TitledBorder.DEFAULT_POSITION,
                AssetStyles.FONT_BOLD,
                AssetStyles.FONT_COLOR_HEADER));
        entry.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel iconLabel = new JLabel(GameConstants.ICON_UNKNOWN);
        iconLabel.setBorder(new EmptyBorder(5, 5, 5, 5));
        entry.add(iconLabel, BorderLayout.WEST);

        JLabel hintLabel = new JLabel(helpHtml("width:300px;font-size:11pt;", LanguageStrings.get(hintKey)));
        hintLabel.setFont(AssetStyles.FONT_NORMAL);
        hintLabel.setForeground(AssetStyles.FONT_COLOR);
        hintLabel.setBorder(new EmptyBorder(5, 5, 5, 5));
        entry.add(hintLabel, BorderLayout.CENTER);
        return entry;
    }
    
    private void initTabs() {
        mainTabs.removeAll();

        // Add tabs
        mainTabs.addTab(LanguageStrings.get(LanguageStrings.HELP_TAB_TUTORIALS), createTutorialsPanel());
        mainTabs.addTab(LanguageStrings.get(LanguageStrings.HELP_TAB_SPECIES), createSpeciesPanel());
        mainTabs.addTab(LanguageStrings.get(LanguageStrings.HELP_TAB_TYPES), createAntTypesPanel());
        mainTabs.addTab(LanguageStrings.get(LanguageStrings.HELP_TAB_BUGS), createBugsPanel());
        mainTabs.addTab(LanguageStrings.get(LanguageStrings.HELP_TAB_ANT_ROLES), createAntRolesPanel());
        mainTabs.addTab(LanguageStrings.get(LanguageStrings.HELP_TAB_EMPIRE), createEmpirePanel());
        mainTabs.addTab(LanguageStrings.get(LanguageStrings.HELP_TAB_UPGRADES),
                createResearchTreeHelpPanel());
        mainTabs.addTab(LanguageStrings.get(LanguageStrings.HELP_TAB_BUILDINGS),
                createBuildingTreeHelpPanel());
        mainTabs.addTab(LanguageStrings.get(LanguageStrings.HELP_TAB_SYNERGIES),
                createDictionaryPanel(new ArrayList<>(GameUnlocks.getSynergies())));
        mainTabs.addTab(LanguageStrings.get(LanguageStrings.HELP_TAB_COMBAT), createCombatPanel());
        mainTabs.addTab(LanguageStrings.get(LanguageStrings.HELP_TAB_WORLD), createWorldPanel());
        mainTabs.addTab(LanguageStrings.get(LanguageStrings.HELP_TAB_UI), createUiControlsPanel());
        updateDiscoveryProgressLabel();
        GlossaryDiscoveryService service = resolveDiscoveryService();
        lastGlossaryVersion = service != null ? service.getVersion() : -1L;
        lastCheatReveal = isRevealAllGlossary();
    }
    
    public void refreshTranslations() {
        backButton.setText(LanguageStrings.get(LanguageStrings.UI_BACK));
        searchLabel.setText(LanguageStrings.get(LanguageStrings.HELP_SEARCH_LABEL));
        rebuildFilterComboItems();
        updateDiscoveryProgressLabel();
        tabsContentDirty = true;
        if (isShowing()) {
            ensureTabsContentCurrent();
        } else {
            String[] titles = {
                LanguageStrings.get(LanguageStrings.HELP_TAB_TUTORIALS),
                LanguageStrings.get(LanguageStrings.HELP_TAB_SPECIES),
                LanguageStrings.get(LanguageStrings.HELP_TAB_TYPES),
                LanguageStrings.get(LanguageStrings.HELP_TAB_BUGS),
                LanguageStrings.get(LanguageStrings.HELP_TAB_ANT_ROLES),
                LanguageStrings.get(LanguageStrings.HELP_TAB_EMPIRE),
                LanguageStrings.get(LanguageStrings.HELP_TAB_UPGRADES),
                LanguageStrings.get(LanguageStrings.HELP_TAB_BUILDINGS),
                LanguageStrings.get(LanguageStrings.HELP_TAB_SYNERGIES),
                LanguageStrings.get(LanguageStrings.HELP_TAB_COMBAT),
                LanguageStrings.get(LanguageStrings.HELP_TAB_WORLD),
                LanguageStrings.get(LanguageStrings.HELP_TAB_UI)
            };
            for (int i = 0; i < titles.length && i < mainTabs.getTabCount(); i++) {
                mainTabs.setTitleAt(i, titles[i]);
            }
        }
    }

    public void ensureTabsContentCurrent() {
        Engine engine = resolveEngine();
        GlossaryDiscoveryService service = resolveDiscoveryService();
        if (engine != null && engine.getWorld() != null && service != null) {
            service.syncFromWorld(engine.getWorld());
            engine.flushGlossaryDiscoveries();
        }
        long currentVersion = service != null ? service.getVersion() : -1L;
        boolean currentReveal = isRevealAllGlossary();
        if (!tabsContentDirty && currentVersion == lastGlossaryVersion && currentReveal == lastCheatReveal) {
            return;
        }
        tabsContentDirty = false;
        int selected = mainTabs.getSelectedIndex();
        initTabs();
        if (selected >= 0 && selected < mainTabs.getTabCount()) {
            mainTabs.setSelectedIndex(selected);
        }
    }

    public void refreshTheme() {
        setBackground(AssetStyles.BACKGROUND_COLOR);
        AssetStyles.styleTabbedPane(mainTabs);
        AssetStyles.styleButton(backButton);
        AssetStyles.styleTextField(searchField);
        AssetStyles.styleComboBox(filterCombo);
        tabsContentDirty = false;
        int selected = mainTabs.getSelectedIndex();
        initTabs();
        if (selected >= 0 && selected < mainTabs.getTabCount()) {
            mainTabs.setSelectedIndex(selected);
        }
        AssetStyles.applyThemeToContainer(this);
    }
    
    private void setupButtonNavigation(JButton button) {
        button.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke("ENTER"), "pressed");
        button.getActionMap().put("pressed", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                button.doClick();
            }
        });

        Set<AWTKeyStroke> forwardKeys = new HashSet<>(button.getFocusTraversalKeys(KeyboardFocusManager.FORWARD_TRAVERSAL_KEYS));
        forwardKeys.add(KeyStroke.getKeyStroke("DOWN"));
        forwardKeys.add(KeyStroke.getKeyStroke("RIGHT"));
        button.setFocusTraversalKeys(KeyboardFocusManager.FORWARD_TRAVERSAL_KEYS, forwardKeys);

        Set<AWTKeyStroke> backwardKeys = new HashSet<>(button.getFocusTraversalKeys(KeyboardFocusManager.BACKWARD_TRAVERSAL_KEYS));
        backwardKeys.add(KeyStroke.getKeyStroke("UP"));
        backwardKeys.add(KeyStroke.getKeyStroke("LEFT"));
        button.setFocusTraversalKeys(KeyboardFocusManager.BACKWARD_TRAVERSAL_KEYS, backwardKeys);
    }

    private void setupTabPaneNavigation(JTabbedPane tabs) {
        Set<AWTKeyStroke> forwardKeys = new HashSet<>(tabs.getFocusTraversalKeys(KeyboardFocusManager.FORWARD_TRAVERSAL_KEYS));
        forwardKeys.add(KeyStroke.getKeyStroke("DOWN"));
        tabs.setFocusTraversalKeys(KeyboardFocusManager.FORWARD_TRAVERSAL_KEYS, forwardKeys);

        Set<AWTKeyStroke> backwardKeys = new HashSet<>(tabs.getFocusTraversalKeys(KeyboardFocusManager.BACKWARD_TRAVERSAL_KEYS));
        backwardKeys.add(KeyStroke.getKeyStroke("UP"));
        tabs.setFocusTraversalKeys(KeyboardFocusManager.BACKWARD_TRAVERSAL_KEYS, backwardKeys);
    }

    private JComponent createTutorialsPanel() {
        JPanel panel = new VerticalScrollPanel();

        JPanel replayBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        replayBar.setBackground(AssetStyles.BACKGROUND_COLOR);
        JButton replayBtn = new JButton(LanguageStrings.get(LanguageStrings.HELP_REPLAY_TUTORIAL));
        AssetStyles.styleButton(replayBtn);
        replayBtn.addActionListener(e -> {
            if (inDialog && frame != null && frame.getGamePanel() != null && frame.getGamePanel().isEngineStarted()) {
                Window w = SwingUtilities.getWindowAncestor(this);
                if (w != null) {
                    w.dispose();
                }
                frame.getGamePanel().startTutorialSpotlightTour();
            } else {
                showTutorialDialog(this, resolveEngine());
            }
        });
        replayBar.add(replayBtn);
        panel.add(replayBar);
        panel.add(Box.createRigidArea(new Dimension(0, 10)));

        panel.add(wrapTutorialSection(LanguageStrings.HELP_TAB_WELCOME, createWelcomePanel()));
        panel.add(Box.createRigidArea(new Dimension(0, 12)));
        panel.add(wrapTutorialSection(LanguageStrings.HELP_TAB_STARTED, createGettingStartedPanel()));
        panel.add(Box.createRigidArea(new Dimension(0, 12)));
        panel.add(wrapTutorialSection(LanguageStrings.HELP_TAB_DYNASTY, createEmpireManagementPanel()));
        panel.add(Box.createRigidArea(new Dimension(0, 12)));
        panel.add(wrapTutorialSection(LanguageStrings.HELP_TAB_HOTKEYS, buildHotkeysGrid()));

        return createVerticalScrollPane(panel);
    }

    private JPanel wrapTutorialSection(String titleKey, JComponent content) {
        JPanel section = new JPanel(new BorderLayout());
        section.setBackground(AssetStyles.BACKGROUND_COLOR);
        section.setAlignmentX(Component.LEFT_ALIGNMENT);
        section.setBorder(BorderFactory.createTitledBorder(
                AssetStyles.PANEL_BORDER,
                LanguageStrings.get(titleKey),
                javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION,
                javax.swing.border.TitledBorder.DEFAULT_POSITION,
                AssetStyles.FONT_BOLD,
                AssetStyles.FONT_COLOR_HEADER));
        section.add(content, BorderLayout.CENTER);
        return section;
    }

    private String tutorialHtml(String body) {
        return helpHtml("width:540px;font-size:12pt;", body);
    }

    private static String helpHtml(String extraStyle, String body) {
        return "<html><div style='" + extraStyle + "font-family:" + AssetStyles.themeFontFamilyCss()
                + ";color:" + AssetStyles.themeTextColorHtml() + ";'>" + body + "</div></html>";
    }

    private void styleTutorialLabel(JLabel label) {
        label.setFont(AssetStyles.FONT_NORMAL);
        label.setForeground(AssetStyles.FONT_COLOR);
    }

    private JComponent createWelcomePanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(AssetStyles.BACKGROUND_COLOR);
        panel.setBorder(new EmptyBorder(12, 16, 12, 16));

        JLabel label = new JLabel(tutorialHtml(LanguageStrings.get("HELP_WELCOME_STORY")));
        styleTutorialLabel(label);
        panel.add(label, BorderLayout.CENTER);
        return panel;
    }

    private JComponent createGettingStartedPanel() {
        String body = LanguageStrings.get("HELP_START_INFO")
                + "<br><br>"
                + LanguageStrings.get("HELP_OVERWORLD_GATHERING");

        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(AssetStyles.BACKGROUND_COLOR);
        panel.setBorder(new EmptyBorder(12, 16, 12, 16));

        JLabel label = new JLabel(tutorialHtml(body));
        styleTutorialLabel(label);
        panel.add(label, BorderLayout.CENTER);
        return panel;
    }

    private JComponent createEmpireManagementPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(AssetStyles.BACKGROUND_COLOR);
        panel.setBorder(new EmptyBorder(12, 16, 12, 16));

        JLabel label = new JLabel(tutorialHtml(LanguageStrings.get("HELP_DYNASTY_INFO")));
        styleTutorialLabel(label);
        panel.add(label, BorderLayout.CENTER);
        return panel;
    }

    private JComponent createSpeciesPanel() {
        JPanel panel = new VerticalScrollPanel();

        for (AntSpecies s : GameConstants.getSpecies()) {
            boolean discovered = isDiscovered(Category.ANT_SPECIES, s.getId());
            Assimilation assimilation = s.getAssimilation();
            boolean assimilationDiscovered = assimilation != null
                    && isDiscovered(Category.ASSIMILATION, assimilation.getId());
            String searchHay = s.getName() + " " + s.getScientific()
                    + (assimilationDiscovered ? " " + assimilation.getName() + " " + assimilation.getDescription() : "");
            if (!passesFilter(discovered, searchHay)) {
                continue;
            }
            if (!discovered) {
                panel.add(buildObscuredEntryCard(panel, LanguageStrings.HELP_HINT_SPECIES));
                panel.add(Box.createRigidArea(new Dimension(0, 5)));
                continue;
            }
            JPanel entry = new JPanel(new BorderLayout(10, 0));
            entry.setBackground(AssetStyles.BACKGROUND_COLOR);
            entry.setBorder(BorderFactory.createTitledBorder(AssetStyles.PANEL_BORDER, s.getName(),
                javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION,
                javax.swing.border.TitledBorder.DEFAULT_POSITION,
                AssetStyles.FONT_BOLD, AssetStyles.FONT_COLOR_HEADER));
            entry.setAlignmentX(Component.LEFT_ALIGNMENT);

            entry.add(HelpAnimatedSpriteLabel.forRepresentativeAnt(s), BorderLayout.WEST);

            JPanel info = new VerticalScrollPanel(5);

            JLabel scientificLabel = new JLabel(helpHtml("width:350px;font-size:11pt;",
                    "<b>" + LanguageStrings.get(LanguageStrings.HELP_SPECIES_SCIENTIFIC) + "</b> <i>"
                            + s.getScientific() + "</i>"));
            scientificLabel.setFont(AssetStyles.FONT_NORMAL);
            scientificLabel.setForeground(AssetStyles.FONT_COLOR);
            scientificLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
            info.add(scientificLabel);

            SpeciesDiet diet = (s == GameConstants.SPECIES_OMNI) ? GameConstants.DIET_OMNIVOROUS : s.getDiet();
            if (diet != null) {
                JLabel dietLabel = new JLabel(helpHtml("width:350px;font-size:11pt;",
                        "<b>" + LanguageStrings.get(LanguageStrings.HELP_SPECIES_DIET) + "</b> "
                                + diet.getName()), diet.getIcon(), SwingConstants.LEFT);
                dietLabel.setIconTextGap(6);
                dietLabel.setToolTipText(diet.getName());
                dietLabel.setFont(AssetStyles.FONT_NORMAL);
                dietLabel.setForeground(AssetStyles.FONT_COLOR);
                dietLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
                info.add(dietLabel);
            }

            if (s.getPreferredBiome() != null) {
                Biome pb = s.getPreferredBiome();
                JLabel biomeLabel = new JLabel(helpHtml("width:350px;font-size:11pt;",
                        "<b>" + LanguageStrings.get(LanguageStrings.WORLD_BIOME_PREFIX).trim() + "</b> "
                                + pb.getName()), pb.getIcon(), SwingConstants.LEFT);
                biomeLabel.setIconTextGap(6);
                biomeLabel.setToolTipText(pb.getName());
                biomeLabel.setFont(AssetStyles.FONT_NORMAL);
                biomeLabel.setForeground(AssetStyles.FONT_COLOR);
                biomeLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
                info.add(biomeLabel);
            }

            if (assimilation != null) {
                info.add(Box.createRigidArea(new Dimension(0, 6)));
                info.add(buildSpeciesAssimilationBlock(info, assimilation, s, assimilationDiscovered));
            }

            entry.add(info, BorderLayout.CENTER);
            panel.add(entry);
            panel.add(Box.createRigidArea(new Dimension(0, 5)));
        }

        return createVerticalScrollPane(panel);
    }

    private JPanel buildSpeciesAssimilationBlock(JPanel parent, Assimilation assimilation, AntSpecies species,
            boolean discovered) {
        JPanel block = new JPanel(new BorderLayout(8, 0));
        block.setBackground(AssetStyles.BACKGROUND_COLOR);
        block.setAlignmentX(Component.LEFT_ALIGNMENT);

        if (!discovered) {
            JLabel iconLabel = new JLabel(GameConstants.ICON_UNKNOWN);
            iconLabel.setVerticalAlignment(SwingConstants.TOP);
            block.add(iconLabel, BorderLayout.WEST);

            JPanel text = new JPanel(new BorderLayout(0, 2));
            text.setBackground(AssetStyles.BACKGROUND_COLOR);
            JLabel title = new JLabel(LanguageStrings.format(
                    LanguageStrings.HELP_SPECIES_ASSIMILATION_FMT,
                    LanguageStrings.get(LanguageStrings.HELP_UNDISCOVERED_TITLE)));
            title.setFont(AssetStyles.FONT_BOLD);
            title.setForeground(AssetStyles.FONT_COLOR_HEADER);
            text.add(title, BorderLayout.NORTH);

            JTextArea hintArea = new JTextArea(LanguageStrings.get(LanguageStrings.HELP_HINT_ASSIMILATION));
            hintArea.setFont(AssetStyles.FONT_NORMAL);
            hintArea.setForeground(AssetStyles.FONT_COLOR);
            hintArea.setWrapStyleWord(true);
            hintArea.setLineWrap(true);
            hintArea.setEditable(false);
            hintArea.setFocusable(false);
            hintArea.setOpaque(false);
            hintArea.setBackground(parent.getBackground());
            hintArea.setBorder(new EmptyBorder(2, 0, 0, 0));
            text.add(hintArea, BorderLayout.CENTER);
            block.add(text, BorderLayout.CENTER);
            return block;
        }

        ImageIcon assimilationIcon = assimilation.getIcon() != null ? assimilation.getIcon() : species.getIcon();
        if (assimilationIcon != null) {
            JLabel iconLabel = new JLabel(assimilationIcon);
            iconLabel.setVerticalAlignment(SwingConstants.TOP);
            block.add(iconLabel, BorderLayout.WEST);
        }

        JPanel text = new JPanel(new BorderLayout(0, 2));
        text.setBackground(AssetStyles.BACKGROUND_COLOR);

        JLabel title = new JLabel(LanguageStrings.format(LanguageStrings.HELP_SPECIES_ASSIMILATION_FMT,
                assimilation.getName()));
        title.setFont(AssetStyles.FONT_BOLD);
        title.setForeground(AssetStyles.FONT_COLOR_HEADER);
        text.add(title, BorderLayout.NORTH);

        JTextArea descArea = new JTextArea(assimilation.getDescription());
        descArea.setFont(AssetStyles.FONT_NORMAL);
        descArea.setForeground(AssetStyles.FONT_COLOR);
        descArea.setWrapStyleWord(true);
        descArea.setLineWrap(true);
        descArea.setEditable(false);
        descArea.setFocusable(false);
        descArea.setOpaque(false);
        descArea.setBackground(parent.getBackground());
        descArea.setBorder(new EmptyBorder(2, 0, 0, 0));
        text.add(descArea, BorderLayout.CENTER);

        block.add(text, BorderLayout.CENTER);
        return block;
    }

    private JPanel buildHotkeysGrid() {
        return buildHotkeysGridContent();
    }

    private static JPanel buildHotkeysGridContent() {
        JPanel hotkeyPanel = new JPanel(new GridBagLayout());
        hotkeyPanel.setBackground(AssetStyles.BACKGROUND_COLOR);
        hotkeyPanel.setBorder(new EmptyBorder(10, 10, 10, 10));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 10, 5, 10);
        c.anchor = GridBagConstraints.WEST;

        class HotkeyRow {
            private int gridY = 0;
            void add(String key, String desc) {
                add(key, desc, null);
            }
            void add(String key, String desc, ImageIcon icon) {
                c.gridx = 0;
                c.gridy = gridY;
                JLabel keyLabel = new JLabel(key);
                keyLabel.setFont(AssetStyles.FONT_BOLD);
                keyLabel.setForeground(AssetStyles.FONT_COLOR_HEADER);
                hotkeyPanel.add(keyLabel, c);

                c.gridx = 1;
                JLabel descLabel = new JLabel(desc, icon, SwingConstants.LEFT);
                descLabel.setFont(AssetStyles.FONT_NORMAL);
                descLabel.setForeground(AssetStyles.FONT_COLOR);
                if (icon != null) {
                    descLabel.setIconTextGap(8);
                }
                hotkeyPanel.add(descLabel, c);
                gridY++;
            }
            void addSeparator() {
                c.gridx = 0;
                c.gridy = gridY;
                c.gridwidth = 2;
                c.fill = GridBagConstraints.HORIZONTAL;
                JSeparator sep = AssetStyles.createInternalSeparator();
                hotkeyPanel.add(sep, c);
                c.gridwidth = 1;
                c.fill = GridBagConstraints.NONE;
                gridY++;
            }
        }
        
        HotkeyRow row = new HotkeyRow();
        row.add("Spacebar", LanguageStrings.get("HOTKEY_PAUSE"));
        row.add("+ / = / -", LanguageStrings.get("HOTKEY_SPEED"));
        row.add("Z", LanguageStrings.get("HOTKEY_VIEW"));
        row.add("ESC", LanguageStrings.get("HOTKEY_ESC"));
        row.addSeparator();
        row.add("Q / W / E / R / T", LanguageStrings.get("HOTKEY_ROLES"));
        row.addSeparator();
        row.add("P", LanguageStrings.get("HOTKEY_P"));
        row.add("Y / U / I / O", LanguageStrings.get("HOTKEY_UPGRADES"), GameUnlocks.ABILITY_RESEARCH.getIcon());
        row.add("C", LanguageStrings.get("HOTKEY_ABILITIES"), GameUnlocks.ABILITY_ABILITY.getIcon());
        row.add("H", LanguageStrings.get(LanguageStrings.HOTKEY_H), GameConstants.ROLE_SCOUT.getIcon());
        row.add("A / S / D / F", LanguageStrings.get("HOTKEY_DYNASTY"), GameUnlocks.ABILITY_DYNASTY.getIcon());
        row.add("M", LanguageStrings.get("HOTKEY_M"));
        row.add("X", LanguageStrings.get("HOTKEY_X"));
        row.add("G", LanguageStrings.get(LanguageStrings.HOTKEY_G));

        return hotkeyPanel;
    }

    private JComponent createAntTypesPanel() {
        JPanel split = new JPanel(new GridLayout(1, 2, 8, 0));
        split.setBackground(AssetStyles.BACKGROUND_COLOR);
        split.setBorder(new EmptyBorder(10, 10, 10, 10));
        split.add(wrapTutorialSection(LanguageStrings.HELP_TAB_TYPES, createAntTypesListPanel()));
        split.add(wrapTutorialSection(LanguageStrings.HELP_TAB_SUBTYPES, createAntSubtypesListPanel()));
        return split;
    }

    private JComponent createAntTypesListPanel() {
        JPanel panel = new VerticalScrollPanel();

        JPanel agingEntry = new JPanel(new BorderLayout(10, 0));
        agingEntry.setBackground(AssetStyles.BACKGROUND_COLOR);
        agingEntry.setBorder(BorderFactory.createTitledBorder(AssetStyles.PANEL_BORDER,
                LanguageStrings.get(LanguageStrings.HELP_ANT_AGING_TITLE),
                javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION,
                javax.swing.border.TitledBorder.DEFAULT_POSITION,
                AssetStyles.FONT_BOLD, AssetStyles.FONT_COLOR_HEADER));
        JTextArea agingArea = new JTextArea(LanguageStrings.get(LanguageStrings.HELP_ANT_AGING_DESC));
        agingArea.setFont(AssetStyles.FONT_NORMAL);
        agingArea.setForeground(AssetStyles.FONT_COLOR);
        agingArea.setWrapStyleWord(true);
        agingArea.setLineWrap(true);
        agingArea.setEditable(false);
        agingArea.setFocusable(false);
        agingArea.setBackground(panel.getBackground());
        agingArea.setBorder(new EmptyBorder(5, 5, 5, 5));
        agingEntry.add(agingArea, BorderLayout.CENTER);
        panel.add(agingEntry);
        panel.add(Box.createRigidArea(new Dimension(0, 5)));

        for (AntClass type : GameConstants.getAntClasses()) {
            if (type == GameConstants.CLASS_DEAD || type == GameConstants.CLASS_ZOMBIE) continue;

            boolean discovered = isDiscovered(Category.ANT_CLASS, type.getId());
            String desc = "";
            if (type == GameConstants.CLASS_EGG) desc = LanguageStrings.get("HELP_TYPE_EGG_DESC");
            else if (type == GameConstants.CLASS_LARVA) desc = LanguageStrings.get("HELP_TYPE_LARVA_DESC");
            else if (type == GameConstants.CLASS_PUPA) desc = LanguageStrings.get("HELP_TYPE_PUPA_DESC");
            else if (type == GameConstants.CLASS_WORKER) desc = LanguageStrings.get("HELP_TYPE_WORKER_DESC");
            else if (type == GameConstants.CLASS_SOLDIER) desc = LanguageStrings.get("HELP_TYPE_SOLDIER_DESC");
            else if (type == GameConstants.CLASS_MAJOR) desc = LanguageStrings.get("HELP_TYPE_MAJOR_DESC");
            else if (type == GameConstants.CLASS_PRINCESS) desc = LanguageStrings.get("HELP_TYPE_PRINCESS_DESC");
            else if (type == GameConstants.CLASS_DRONE) desc = LanguageStrings.get("HELP_TYPE_DRONE_DESC");
            else if (type == GameConstants.CLASS_QUEEN) desc = LanguageStrings.get("HELP_TYPE_QUEEN_DESC");

            if (!passesFilter(discovered, type.getName() + " " + desc)) {
                continue;
            }
            if (!discovered) {
                panel.add(buildObscuredEntryCard(panel, LanguageStrings.HELP_HINT_ANT_CLASS));
                panel.add(Box.createRigidArea(new Dimension(0, 5)));
                continue;
            }

            JPanel entry = new JPanel(new BorderLayout(10, 0));
            entry.setBackground(AssetStyles.BACKGROUND_COLOR);
            entry.setBorder(BorderFactory.createTitledBorder(AssetStyles.PANEL_BORDER, type.getName(), 
                javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION, 
                javax.swing.border.TitledBorder.DEFAULT_POSITION, 
                AssetStyles.FONT_BOLD, AssetStyles.FONT_COLOR_HEADER));
            entry.setAlignmentX(Component.LEFT_ALIGNMENT);

            entry.add(HelpAnimatedSpriteLabel.forAnt(type, GameConstants.SPECIES_OMNI, AntModProfile.standard()),
                    BorderLayout.WEST);
            
            JTextArea descArea = new JTextArea(desc);
            descArea.setFont(AssetStyles.FONT_NORMAL);
            descArea.setForeground(AssetStyles.FONT_COLOR);
            descArea.setWrapStyleWord(true);
            descArea.setLineWrap(true);
            descArea.setEditable(false);
            descArea.setFocusable(false);
            descArea.setBackground(panel.getBackground());
            descArea.setBorder(new EmptyBorder(5, 5, 5, 5));
            
            entry.add(descArea, BorderLayout.CENTER);
            panel.add(entry);
            panel.add(Box.createRigidArea(new Dimension(0, 5)));
        }

        return createVerticalScrollPane(panel);
    }

    private JComponent createAntSubtypesListPanel() {
        JPanel panel = new VerticalScrollPanel();

        JLabel intro = new JLabel(helpHtml("width:320px;font-size:11pt;", LanguageStrings.get(LanguageStrings.HELP_SUBTYPES_INTRO)));
        styleTutorialLabel(intro);
        intro.setBorder(new EmptyBorder(0, 0, 10, 0));
        panel.add(intro);

        for (AntModSlot slot : GameConstants.getConfigurableModSlots()) {
            String sectionKey = switch (slot) {
                case HEAD -> LanguageStrings.HATCH_SUBTYPE_HEAD_SECTION;
                case TORSO -> LanguageStrings.HATCH_SUBTYPE_TORSO_SECTION;
                case ABDOMEN -> LanguageStrings.HATCH_SUBTYPE_ABDOMEN_SECTION;
                default -> LanguageStrings.HATCH_DESC;
            };
            JLabel sectionLabel = new JLabel(LanguageStrings.get(sectionKey));
            sectionLabel.setFont(AssetStyles.FONT_BOLD);
            sectionLabel.setForeground(AssetStyles.FONT_COLOR_HEADER);
            sectionLabel.setBorder(new EmptyBorder(8, 0, 4, 0));
            sectionLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
            panel.add(sectionLabel);

            for (AntMod subtype : GameConstants.getModsForSlot(slot)) {
                if (subtype.isNone()) {
                    continue;
                }
                boolean discovered = isDiscovered(Category.ANT_MOD, subtype.getId());
                if (!passesFilter(discovered, subtype.getName() + " " + subtype.getDesc())) {
                    continue;
                }
                panel.add(buildAntSubtypeEntry(panel, subtype, discovered));
                panel.add(Box.createRigidArea(new Dimension(0, 5)));
            }
        }

        return createVerticalScrollPane(panel);
    }

    private JPanel buildAntSubtypeEntry(JPanel panel, AntMod subtype, boolean discovered) {
        if (!discovered) {
            return buildObscuredEntryCard(panel, LanguageStrings.HELP_HINT_ANT_MOD);
        }
        JPanel entry = new JPanel(new BorderLayout(10, 0));
        entry.setBackground(AssetStyles.BACKGROUND_COLOR);
        entry.setBorder(BorderFactory.createTitledBorder(AssetStyles.PANEL_BORDER, subtype.getName(),
                javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION,
                javax.swing.border.TitledBorder.DEFAULT_POSITION,
                AssetStyles.FONT_BOLD, AssetStyles.FONT_COLOR_HEADER));
        entry.setAlignmentX(Component.LEFT_ALIGNMENT);

        ImageIcon icon = subtype.getIcon();
        if (icon != null) {
            JLabel iconLabel = new JLabel(icon);
            iconLabel.setBorder(new EmptyBorder(5, 5, 5, 5));
            entry.add(iconLabel, BorderLayout.WEST);
        }

        JTextArea descArea = new JTextArea(subtype.getDesc());
        descArea.setFont(AssetStyles.FONT_NORMAL);
        descArea.setForeground(AssetStyles.FONT_COLOR);
        descArea.setWrapStyleWord(true);
        descArea.setLineWrap(true);
        descArea.setEditable(false);
        descArea.setFocusable(false);
        descArea.setBackground(panel.getBackground());
        descArea.setBorder(new EmptyBorder(5, 5, 5, 5));
        entry.add(descArea, BorderLayout.CENTER);
        return entry;
    }

    private JComponent createCombatPanel() {
        JPanel panel = new VerticalScrollPanel();

        JLabel intro = new JLabel(tutorialHtml(LanguageStrings.get(LanguageStrings.HELP_COMBAT_INTRO)));
        styleTutorialLabel(intro);
        intro.setBorder(new EmptyBorder(0, 0, 10, 0));
        panel.add(intro);

        panel.add(buildCombatSection(LanguageStrings.HELP_COMBAT_SKILLS, buildCombatSkillsSection()));
        panel.add(Box.createRigidArea(new Dimension(0, 12)));
        panel.add(buildCombatSection(LanguageStrings.HELP_COMBAT_BATTLE_LINES, buildCombatBattleLinesSection()));
        panel.add(Box.createRigidArea(new Dimension(0, 12)));
        panel.add(buildCombatSection(LanguageStrings.HELP_COMBAT_HEX_DEFENSE, buildCombatHexDefenseSection()));
        panel.add(Box.createRigidArea(new Dimension(0, 12)));
        panel.add(buildCombatSection(LanguageStrings.HELP_COMBAT_REINFORCEMENT, buildCombatReinforcementSection()));
        panel.add(Box.createRigidArea(new Dimension(0, 12)));
        panel.add(buildCombatSection(LanguageStrings.HELP_COMBAT_WATER_CROSSING, buildCombatWaterCrossingSection()));
        panel.add(Box.createRigidArea(new Dimension(0, 12)));
        panel.add(buildCombatSection(LanguageStrings.HELP_COMBAT_WAR_PHASES, buildCombatWarPhasesSection()));
        panel.add(Box.createRigidArea(new Dimension(0, 12)));
        panel.add(buildCombatSection(LanguageStrings.HELP_COMBAT_WAR_STANDING, buildCombatWarStandingSection()));
        panel.add(Box.createRigidArea(new Dimension(0, 12)));
        panel.add(buildCombatUnitStatsSection());

        return createVerticalScrollPane(panel);
    }

    private JPanel buildCombatSection(String titleKey, JPanel content) {
        JPanel section = new JPanel(new BorderLayout());
        section.setBackground(AssetStyles.BACKGROUND_COLOR);
        section.setBorder(BorderFactory.createTitledBorder(AssetStyles.PANEL_BORDER,
                LanguageStrings.get(titleKey),
                javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION,
                javax.swing.border.TitledBorder.DEFAULT_POSITION,
                AssetStyles.FONT_BOLD, AssetStyles.FONT_COLOR_HEADER));
        section.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.setOpaque(false);
        section.add(content, BorderLayout.CENTER);
        return section;
    }

    private JPanel buildCombatSkillsSection() {
        JPanel panel = new VerticalScrollPanel(0);
        for (Skill skill : GameConstants.getSkills()) {
            boolean discovered = isDiscovered(Category.SKILL, skill.getId());
            String body = formatSkillHelpBody(skill);
            if (!passesFilter(discovered, skill.getName() + " " + body)) {
                continue;
            }
            if (!discovered) {
                panel.add(buildCombatConstantEntry(
                        panel,
                        LanguageStrings.get(LanguageStrings.HELP_UNDISCOVERED_TITLE),
                        GameConstants.ICON_UNKNOWN,
                        LanguageStrings.get(LanguageStrings.HELP_HINT_SKILL)));
            } else {
                panel.add(buildCombatConstantEntry(panel, skill.getName(), skill.getIcon(), body));
            }
            panel.add(Box.createRigidArea(new Dimension(0, 5)));
        }
        return panel;
    }

    private JPanel buildCombatBattleLinesSection() {
        JPanel panel = new VerticalScrollPanel(0);
        for (BattleLine line : GameConstants.getBattleLines()) {
            panel.add(buildCombatConstantEntry(panel, line.getName(), line.getIcon(), formatBattleLineHelpBody(line)));
            panel.add(Box.createRigidArea(new Dimension(0, 5)));
        }
        return panel;
    }

    private JPanel buildCombatWarPhasesSection() {
        JPanel panel = new VerticalScrollPanel(0);
        for (WarStagePhase phase : GameConstants.getWarStagePhases()) {
            panel.add(buildCombatConstantEntry(panel, phase.getName(), phase.getIcon(),
                    formatWarPhaseHelpBody(phase)));
            panel.add(Box.createRigidArea(new Dimension(0, 5)));
        }
        return panel;
    }

    private JPanel buildCombatHexDefenseSection() {
        JPanel panel = new VerticalScrollPanel(0);
        JLabel intro = new JLabel(tutorialHtml(LanguageStrings.get(LanguageStrings.HELP_COMBAT_HEX_DEFENSE_INTRO)));
        styleTutorialLabel(intro);
        intro.setBorder(new EmptyBorder(0, 0, 8, 0));
        panel.add(intro);
        for (AntRole role : GameConstants.getHexDefenseOnlyRoles()) {
            panel.add(buildCombatConstantEntry(panel, role.getName(), role.getIcon(),
                    LanguageStrings.get(roleDescriptionKey(role))));
            panel.add(Box.createRigidArea(new Dimension(0, 5)));
        }
        return panel;
    }

    private JPanel buildCombatReinforcementSection() {
        JPanel panel = new VerticalScrollPanel(0);
        JLabel body = new JLabel(tutorialHtml(LanguageStrings.get(LanguageStrings.HELP_COMBAT_REINFORCEMENT_BODY)));
        styleTutorialLabel(body);
        body.setBorder(new EmptyBorder(0, 0, 8, 0));
        panel.add(body);
        panel.add(buildCombatConstantEntry(panel, GameConstants.ROLE_CARRIER.getName(), GameConstants.ROLE_CARRIER.getIcon(),
                LanguageStrings.get(LanguageStrings.HELP_COMBAT_CARRIER_DESC)));
        return panel;
    }

    private JPanel buildCombatWaterCrossingSection() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(AssetStyles.BACKGROUND_COLOR);
        JLabel body = new JLabel(tutorialHtml(LanguageStrings.get(LanguageStrings.HELP_COMBAT_WATER_CROSSING_BODY)));
        styleTutorialLabel(body);
        panel.add(body, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildCombatWarStandingSection() {
        JPanel panel = new VerticalScrollPanel(0);
        for (WarStanding standing : GameConstants.getWarStandings()) {
            panel.add(buildCombatConstantEntry(panel, standing.getName(), standing.getIcon(),
                    formatWarStandingHelpBody(standing)));
            panel.add(Box.createRigidArea(new Dimension(0, 5)));
        }
        return panel;
    }

    private JPanel buildCombatUnitStatsSection() {
        JPanel content = new VerticalScrollPanel(0);
        content.add(buildCombatConstantEntry(content,
                LanguageStrings.get(LanguageStrings.UNIT_STAT_ATTACK),
                GameConstants.ICON_ATTACK,
                LanguageStrings.get(LanguageStrings.UNIT_STAT_ATTACK_DESC)));
        content.add(Box.createRigidArea(new Dimension(0, 5)));
        content.add(buildCombatConstantEntry(content,
                LanguageStrings.get(LanguageStrings.UNIT_STAT_DEFENSE),
                GameConstants.ICON_DEFENSE,
                LanguageStrings.get(LanguageStrings.UNIT_STAT_DEFENSE_DESC)));
        content.add(Box.createRigidArea(new Dimension(0, 5)));
        content.add(buildCombatConstantEntry(content,
                LanguageStrings.get(LanguageStrings.UNIT_STAT_EVASION),
                null,
                LanguageStrings.get(LanguageStrings.UNIT_STAT_EVASION_DESC)));
        return buildCombatSection(LanguageStrings.HELP_COMBAT_UNIT_STATS, content);
    }

    private String formatWarPhaseHelpBody(WarStagePhase phase) {
        if (phase == GameConstants.WAR_STAGE_ACTIVE_CLASH) {
            return LanguageStrings.get(LanguageStrings.HELP_WAR_PHASE_CLASH_DESC);
        }
        if (phase == GameConstants.WAR_STAGE_RESERVE_ASSAULT) {
            return LanguageStrings.get(LanguageStrings.HELP_WAR_PHASE_RESERVE_DESC);
        }
        if (phase == GameConstants.WAR_STAGE_REDEPLOYING) {
            return LanguageStrings.get(LanguageStrings.HELP_WAR_PHASE_REDEPLOY_DESC);
        }
        return "";
    }

    private String formatWarStandingHelpBody(WarStanding standing) {
        if (standing == GameConstants.WAR_STANDING_WINNING) {
            return LanguageStrings.get(LanguageStrings.HELP_WAR_STANDING_WINNING_DESC);
        }
        if (standing == GameConstants.WAR_STANDING_LOSING) {
            return LanguageStrings.get(LanguageStrings.HELP_WAR_STANDING_LOSING_DESC);
        }
        if (standing == GameConstants.WAR_STANDING_EVEN) {
            return LanguageStrings.get(LanguageStrings.HELP_WAR_STANDING_EVEN_DESC);
        }
        return "";
    }

    private JPanel buildCombatConstantEntry(JPanel parent, String title, ImageIcon icon, String bodyText) {
        JPanel entry = new JPanel(new BorderLayout(10, 0));
        entry.setBackground(AssetStyles.BACKGROUND_COLOR);
        entry.setBorder(BorderFactory.createTitledBorder(AssetStyles.PANEL_BORDER, title,
                javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION,
                javax.swing.border.TitledBorder.DEFAULT_POSITION,
                AssetStyles.FONT_BOLD, AssetStyles.FONT_COLOR_HEADER));
        entry.setAlignmentX(Component.LEFT_ALIGNMENT);

        if (icon != null) {
            JLabel iconLabel = new JLabel(icon);
            iconLabel.setBorder(new EmptyBorder(5, 5, 5, 5));
            entry.add(iconLabel, BorderLayout.WEST);
        }

        JTextArea descArea = new JTextArea(bodyText);
        descArea.setFont(AssetStyles.FONT_NORMAL);
        descArea.setForeground(AssetStyles.FONT_COLOR);
        descArea.setWrapStyleWord(true);
        descArea.setLineWrap(true);
        descArea.setEditable(false);
        descArea.setFocusable(false);
        descArea.setBackground(parent.getBackground());
        descArea.setBorder(new EmptyBorder(5, 5, 5, 5));
        entry.add(descArea, BorderLayout.CENTER);
        return entry;
    }

    private static String formatPercentMult(float mult) {
        return String.format("%.0f%%", mult * 100f);
    }

    private String formatSkillHelpBody(Skill skill) {
        StringBuilder body = new StringBuilder();
        if (!skill.isAttack() || skill.isPassive()) {
            if (skill.isPassive() && skill.getLaneDamageBonus() > 0f && skill.getBattleLine() != null) {
                body.append(LanguageStrings.format(LanguageStrings.HELP_SKILL_PASSIVE_LANE_DAMAGE_FMT,
                        formatPercentMult(skill.getLaneDamageBonus()), skill.getBattleLine().getName()));
            } else if (skill == GameConstants.SKILL_BOOST_REGEN) {
                body.append(LanguageStrings.get(LanguageStrings.HELP_SKILL_BOOST_REGEN_EFFECT));
            } else if (skill == GameConstants.SKILL_SHIELDING) {
                body.append(LanguageStrings.get(LanguageStrings.HELP_SKILL_SHIELDING_EFFECT));
            }
            if (skill.getBattleLine() != null && !(skill.isPassive() && skill.getLaneDamageBonus() > 0f)) {
                if (body.length() > 0) {
                    body.append('\n');
                }
                body.append(LanguageStrings.format(LanguageStrings.HELP_SKILL_BATTLE_LINE_FMT, skill.getBattleLine().getName()));
            }
            return body.toString();
        }
        body.append(LanguageStrings.format(LanguageStrings.HELP_SKILL_ACCURACY_FMT, formatPercentMult(skill.getAccuracyMult())));
        body.append('\n');
        body.append(LanguageStrings.format(LanguageStrings.HELP_SKILL_DAMAGE_FMT, formatPercentMult(skill.getDamageMult())));
        if (skill.getTargetCount() > 0) {
            body.append('\n');
            body.append(LanguageStrings.format(LanguageStrings.HELP_SKILL_TARGETS_FMT, skill.getTargetCount()));
        }
        if (skill.sacrificesSelf()) {
            body.append('\n');
            body.append(LanguageStrings.get(LanguageStrings.HELP_SKILL_SACRIFICES_SELF));
        }
        if (skill.getBattleLine() != null) {
            body.append('\n');
            body.append(LanguageStrings.format(LanguageStrings.HELP_SKILL_BATTLE_LINE_FMT, skill.getBattleLine().getName()));
        }
        return body.toString();
    }

    private String formatBattleLineHelpBody(BattleLine line) {
        StringBuilder body = new StringBuilder();
        body.append(LanguageStrings.format(LanguageStrings.HELP_BATTLE_LINE_ACCURACY_FMT,
                String.format("%.0f%%", line.getBaseAccuracyPercent())));
        body.append('\n');
        if (line.getAllowedRoles().isEmpty()) {
            body.append(LanguageStrings.get(LanguageStrings.HELP_BATTLE_LINE_ROLES_NONE));
        } else {
            String roles = line.getAllowedRoles().stream()
                    .map(AntRole::getName)
                    .collect(Collectors.joining(", "));
            body.append(LanguageStrings.format(LanguageStrings.HELP_BATTLE_LINE_ROLES_FMT, roles));
        }
        return body.toString();
    }

    private JComponent createBugsPanel() {
        JPanel panel = new VerticalScrollPanel();

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(AssetStyles.BACKGROUND_COLOR);
        header.setBorder(BorderFactory.createTitledBorder(AssetStyles.PANEL_BORDER,
                LanguageStrings.get(LanguageStrings.CRITTER_TAB_HUNTS) + " & " + LanguageStrings.get(LanguageStrings.CRITTER_TAB_INVASIONS),
                javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION,
                javax.swing.border.TitledBorder.DEFAULT_POSITION,
                AssetStyles.FONT_BOLD, AssetStyles.FONT_COLOR_HEADER));
        JLabel headerLabel = new JLabel(helpHtml("width:500px;font-size:11pt;",
                LanguageStrings.get(LanguageStrings.HELP_HUNTS_INVASIONS_INTRO)));
        headerLabel.setFont(AssetStyles.FONT_NORMAL);
        headerLabel.setForeground(AssetStyles.FONT_COLOR);
        header.add(headerLabel, BorderLayout.CENTER);
        panel.add(header);
        panel.add(Box.createRigidArea(new Dimension(0, 10)));

        for (Species type : GameConstants.getCritterSpecies()) {
            boolean discovered = isDiscovered(Category.CRITTER_SPECIES, type.getId());
            String desc = bugDescription(type);
            if (!passesFilter(discovered, type.getName() + " " + type.getScientificName() + " " + desc)) {
                continue;
            }
            if (!discovered) {
                panel.add(buildObscuredEntryCard(panel, LanguageStrings.HELP_HINT_CRITTER));
                panel.add(Box.createRigidArea(new Dimension(0, 5)));
                continue;
            }

            JPanel entry = new JPanel(new BorderLayout(10, 0));
            entry.setBackground(AssetStyles.BACKGROUND_COLOR);
            entry.setBorder(BorderFactory.createTitledBorder(AssetStyles.PANEL_BORDER, type.getName(),
                javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION,
                javax.swing.border.TitledBorder.DEFAULT_POSITION,
                AssetStyles.FONT_BOLD, AssetStyles.FONT_COLOR_HEADER));
            entry.setAlignmentX(Component.LEFT_ALIGNMENT);

            entry.add(HelpAnimatedSpriteLabel.forCritter(type), BorderLayout.WEST);

            String info = helpHtml("width:350px;font-size:11pt;",
                    "<b>" + LanguageStrings.get(LanguageStrings.HELP_SPECIES_SCIENTIFIC) + "</b> <i>" + type.getScientificName()
                            + "</i><br><br>" + desc);

            JLabel infoLabel = new JLabel(info);
            infoLabel.setFont(AssetStyles.FONT_NORMAL);
            infoLabel.setForeground(AssetStyles.FONT_COLOR);
            entry.add(infoLabel, BorderLayout.CENTER);

            panel.add(entry);
            panel.add(Box.createRigidArea(new Dimension(0, 5)));
        }

        return createVerticalScrollPane(panel);
    }

    private static String bugDescription(Species type) {
        if (type == GameConstants.TYPE_ANT) {
            return LanguageStrings.get(LanguageStrings.HELP_BUG_ANT_DESC);
        }
        if (type == GameConstants.TYPE_APHID) {
            return LanguageStrings.get(LanguageStrings.HELP_BUG_APHID_DESC);
        }
        if (type == GameConstants.TYPE_SYMBIOTIC_MITE) {
            return LanguageStrings.get(LanguageStrings.HELP_BUG_SYMBIOTIC_MITE_DESC);
        }
        if (type == GameConstants.TYPE_DERMESTID) {
            return LanguageStrings.get(LanguageStrings.HELP_BUG_DERMESTID_DESC);
        }
        if (type == GameConstants.TYPE_PARASITE_ANT) {
            return LanguageStrings.get(LanguageStrings.HELP_BUG_PARASITE_ANT_DESC);
        }
        if (type == GameConstants.TYPE_PARASITIC_MITE) {
            return LanguageStrings.get(LanguageStrings.HELP_BUG_PARASITIC_MITE_DESC);
        }
        if (type == GameConstants.TYPE_COCKROACH) {
            return LanguageStrings.get(LanguageStrings.HELP_BUG_COCKROACH_DESC);
        }
        if (type == GameConstants.TYPE_BOMBARDIER) {
            return LanguageStrings.get(LanguageStrings.HELP_BUG_BOMBARDIER_DESC);
        }
        if (type == GameConstants.TYPE_ANT_LION) {
            return LanguageStrings.get(LanguageStrings.HELP_BUG_ANT_LION_DESC);
        }
        if (type == GameConstants.TYPE_SPIDER) {
            return LanguageStrings.get(LanguageStrings.HELP_BUG_SPIDER_DESC);
        }
        if (type == GameConstants.TYPE_TARANTULA) {
            return LanguageStrings.get(LanguageStrings.HELP_BUG_TARANTULA_DESC);
        }
        return "";
    }

    private static String roleDescriptionKey(AntRole role) {
        return role.getNameKey() + "_DESC";
    }

    private JComponent createAntRolesPanel() {
        JPanel panel = new VerticalScrollPanel();

        List<AntRole> roles = new ArrayList<>(GameConstants.getAntRoles());
        roles.sort((a, b) -> {
            boolean da = isDiscovered(Category.ANT_ROLE, a.getId());
            boolean db = isDiscovered(Category.ANT_ROLE, b.getId());
            if (da != db) {
                return da ? -1 : 1;
            }
            if (da) {
                return a.getName().compareToIgnoreCase(b.getName());
            }
            return Integer.compare(a.getId(), b.getId());
        });

        for (AntRole role : roles) {
            boolean discovered = isDiscovered(Category.ANT_ROLE, role.getId());
            AntClass antType = role.getAntClass();
            String desc = LanguageStrings.get(roleDescriptionKey(role));
            String typeLine = antType != null
                    ? LanguageStrings.format(LanguageStrings.HELP_ROLE_ANT_TYPE, antType.getName())
                    : "";
            if (!passesFilter(discovered, role.getName() + " " + typeLine + " " + desc)) {
                continue;
            }
            if (!discovered) {
                panel.add(buildObscuredEntryCard(panel, LanguageStrings.HELP_HINT_ANT_ROLE));
                panel.add(Box.createRigidArea(new Dimension(0, 5)));
                continue;
            }

            JPanel entry = new JPanel(new BorderLayout(10, 0));
            entry.setBackground(AssetStyles.BACKGROUND_COLOR);
            entry.setBorder(BorderFactory.createTitledBorder(AssetStyles.PANEL_BORDER, role.getName(),
                javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION,
                javax.swing.border.TitledBorder.DEFAULT_POSITION,
                AssetStyles.FONT_BOLD, AssetStyles.FONT_COLOR_HEADER));
            entry.setAlignmentX(Component.LEFT_ALIGNMENT);

            JLabel icon = new JLabel(role.getIcon());
            icon.setBorder(new EmptyBorder(5, 5, 5, 5));
            entry.add(icon, BorderLayout.WEST);

            String body = helpHtml("width:350px;font-size:11pt;",
                    (typeLine.isEmpty() ? "" : "<b>" + typeLine + "</b><br><br>") + desc);

            JLabel infoLabel = new JLabel(body);
            infoLabel.setFont(AssetStyles.FONT_NORMAL);
            infoLabel.setForeground(AssetStyles.FONT_COLOR);
            infoLabel.setBorder(new EmptyBorder(5, 5, 5, 5));
            entry.add(infoLabel, BorderLayout.CENTER);

            panel.add(entry);
            panel.add(Box.createRigidArea(new Dimension(0, 5)));
        }

        return createVerticalScrollPane(panel);
    }

    private JComponent createEmpirePanel() {
        JPanel panel = new VerticalScrollPanel();

        panel.add(wrapEmpireSection(LanguageStrings.HELP_EMPIRE_TRADE, createTradeMethodSection()));
        panel.add(Box.createRigidArea(new Dimension(0, 10)));
        panel.add(wrapEmpireSection(LanguageStrings.HELP_SPECIES_DIET, createDietsSection()));
        panel.add(Box.createRigidArea(new Dimension(0, 10)));
        panel.add(wrapEmpireSection(LanguageStrings.HELP_EMPIRE_LOYALTY, createLoyaltySection()));
        panel.add(Box.createRigidArea(new Dimension(0, 10)));
        panel.add(wrapEmpireSection(LanguageStrings.HELP_EMPIRE_MILITARY_POWER, createMilitaryPowerSection()));
        panel.add(Box.createRigidArea(new Dimension(0, 10)));
        panel.add(wrapEmpireSection(LanguageStrings.HELP_EMPIRE_REPUTATION, createReputationSection()));
        panel.add(Box.createRigidArea(new Dimension(0, 10)));
        panel.add(wrapEmpireSection(LanguageStrings.HELP_EMPIRE_INTELLIGENCE, createIntelligenceSection()));
        panel.add(Box.createRigidArea(new Dimension(0, 10)));
        panel.add(wrapEmpireSection(LanguageStrings.HELP_EMPIRE_RANKS, createRanksSection()));

        return createVerticalScrollPane(panel);
    }

    private JPanel createRanksSection() {
        JPanel list = new VerticalScrollPanel(8);

        for (Rank rank : GameConstants.getColonyRanks()) {
            boolean discovered = isDiscovered(Category.RANK, rank.getId());
            if (!passesFilter(discovered, rank.getName())) {
                continue;
            }
            if (!discovered) {
                JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
                row.setOpaque(false);
                row.setAlignmentX(Component.LEFT_ALIGNMENT);
                JLabel rankLabel = new JLabel(
                        LanguageStrings.get(LanguageStrings.HELP_UNDISCOVERED_TITLE),
                        GameConstants.ICON_UNKNOWN,
                        SwingConstants.LEFT);
                rankLabel.setFont(AssetStyles.FONT_NORMAL);
                rankLabel.setForeground(AssetStyles.FONT_COLOR);
                rankLabel.setIconTextGap(8);
                rankLabel.setToolTipText(LanguageStrings.get(LanguageStrings.HELP_HINT_RANK));
                row.add(rankLabel);
                list.add(row);
                continue;
            }
            Tier unlockedTier = GameConstants.getTierForRank(rank);

            JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
            row.setOpaque(false);
            row.setAlignmentX(Component.LEFT_ALIGNMENT);

            String label = rank.getName() + LanguageStrings.format(
                    LanguageStrings.HELP_RANK_MIN_POPULATION, AssetStyles.formatNumber(rank.getPopulation()));
            JLabel rankLabel = new JLabel(label, rank.getIcon(), SwingConstants.LEFT);
            rankLabel.setFont(AssetStyles.FONT_NORMAL);
            rankLabel.setForeground(AssetStyles.FONT_COLOR);
            rankLabel.setIconTextGap(8);
            row.add(rankLabel);

            if (unlockedTier != null) {
                JLabel unlocksLabel = new JLabel(LanguageStrings.get(LanguageStrings.HELP_RANK_UNLOCKS_TIER));
                unlocksLabel.setFont(AssetStyles.FONT_NORMAL);
                unlocksLabel.setForeground(AssetStyles.FONT_COLOR);
                row.add(unlocksLabel);

                JLabel tierIcon = new JLabel(unlockedTier.getIcon());
                tierIcon.setToolTipText(unlockedTier.getName());
                row.add(tierIcon);
            }

            if (rank.getUnlockOnAnnounce() != null) {
                JLabel unlocksUpgradeLabel = new JLabel(LanguageStrings.get(LanguageStrings.HELP_RANK_UNLOCKS_UPGRADE));
                unlocksUpgradeLabel.setFont(AssetStyles.FONT_NORMAL);
                unlocksUpgradeLabel.setForeground(AssetStyles.FONT_COLOR);
                row.add(unlocksUpgradeLabel);

                Upgrade unlock = rank.getUnlockOnAnnounce();
                JLabel upgradeIcon = new JLabel(unlock.getIcon());
                upgradeIcon.setToolTipText(unlock.getDisplayName());
                row.add(upgradeIcon);
            }

            list.add(row);
        }
        return list;
    }

    private JPanel wrapEmpireSection(String titleKey, JComponent content) {
        JPanel section = new JPanel(new BorderLayout());
        section.setBackground(AssetStyles.BACKGROUND_COLOR);
        section.setBorder(BorderFactory.createTitledBorder(
                AssetStyles.PANEL_BORDER,
                LanguageStrings.get(titleKey),
                javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION,
                javax.swing.border.TitledBorder.DEFAULT_POSITION,
                AssetStyles.FONT_BOLD,
                AssetStyles.FONT_COLOR_HEADER));
        section.add(content, BorderLayout.CENTER);
        return section;
    }

    private JPanel createDietsSection() {
        JPanel grid = new JPanel(new GridLayout(0, 1, 0, 8));
        grid.setBackground(AssetStyles.BACKGROUND_COLOR);
        grid.setBorder(new EmptyBorder(8, 8, 8, 8));

        for (SpeciesDiet diet : GameConstants.getSpeciesDiets()) {
            String desc;
            if (diet == GameConstants.DIET_FUNGIVOROUS) {
                desc = LanguageStrings.get(LanguageStrings.RESOURCE_FUNGI) + " & " + LanguageStrings.get(LanguageStrings.RESOURCE_SYRUP);
            } else if (diet == GameConstants.DIET_CARNIVOROUS) {
                desc = LanguageStrings.get(LanguageStrings.RESOURCE_MEAT) + " & " + LanguageStrings.get(LanguageStrings.RESOURCE_SYRUP);
            } else {
                desc = LanguageStrings.get(LanguageStrings.RESOURCE_FUNGI) + ", " + LanguageStrings.get(LanguageStrings.RESOURCE_MEAT) + " & " + LanguageStrings.get(LanguageStrings.RESOURCE_SYRUP);
            }
            String info = helpHtml("width:420px;font-size:11pt;",
                    "<b>" + diet.getName() + "</b> — " + desc);
            JLabel row = new JLabel(info, diet.getIcon(), SwingConstants.LEFT);
            row.setFont(AssetStyles.FONT_NORMAL);
            row.setForeground(AssetStyles.FONT_COLOR);
            row.setIconTextGap(10);
            row.setToolTipText(diet.getName() + ": " + desc);
            grid.add(row);
        }
        return grid;
    }

    private JPanel createTradeMethodSection() {
        JPanel grid = new JPanel(new GridLayout(0, 1, 0, 8));
        grid.setBackground(AssetStyles.BACKGROUND_COLOR);
        grid.setBorder(new EmptyBorder(8, 8, 8, 8));

        for (TradeMethod method : GameConstants.getTradeMethods()) {
            boolean discovered = isDiscovered(Category.TRADE_METHOD, method.getId());
            String descKey = method.getNameKey() + "_DESC";
            String rawDesc = LanguageStrings.get(descKey);
            if (!passesFilter(discovered, method.getName() + " " + rawDesc)) {
                continue;
            }
            if (!discovered) {
                String info = helpHtml("width:420px;font-size:11pt;",
                        "<b>" + LanguageStrings.get(LanguageStrings.HELP_UNDISCOVERED_TITLE) + "</b><br>"
                                + LanguageStrings.get(LanguageStrings.HELP_HINT_TRADE_METHOD));
                JLabel row = new JLabel(info, GameConstants.ICON_UNKNOWN, SwingConstants.LEFT);
                row.setFont(AssetStyles.FONT_NORMAL);
                row.setForeground(AssetStyles.FONT_COLOR);
                row.setIconTextGap(10);
                grid.add(row);
                continue;
            }
            String info = helpHtml("width:420px;font-size:11pt;",
                    "<b>" + method.getName() + "</b><br>" + rawDesc);
            JLabel row = new JLabel(info, method.getIcon(), SwingConstants.LEFT);
            row.setFont(AssetStyles.FONT_NORMAL);
            row.setForeground(AssetStyles.FONT_COLOR);
            row.setIconTextGap(10);
            grid.add(row);
        }
        return grid;
    }

    private JPanel createLoyaltySection() {
        JPanel list = new VerticalScrollPanel(8);

        for (ColonyLoyalty loyalty : GameConstants.getColonyLoyalties()) {
            String label = loyalty.getName() + String.format(
                    LanguageStrings.get(LanguageStrings.HELP_TIER_MIN_SCORE), loyalty.getMinScore());
            JLabel item = new JLabel(label, loyalty.getIcon(), SwingConstants.LEFT);
            item.setFont(AssetStyles.FONT_NORMAL);
            item.setForeground(AssetStyles.FONT_COLOR);
            item.setIconTextGap(8);
            list.add(item);
        }

        list.add(Box.createRigidArea(new Dimension(0, 8)));
        JLabel modifiersTitle = new JLabel(LanguageStrings.get(LanguageStrings.HELP_LOYALTY_MODIFIERS_TITLE));
        modifiersTitle.setFont(AssetStyles.FONT_BOLD);
        modifiersTitle.setForeground(AssetStyles.FONT_COLOR_HEADER);
        modifiersTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        list.add(modifiersTitle);
        list.add(Box.createRigidArea(new Dimension(0, 4)));

        for (ColonyLoyaltyModifier modifier : GameConstants.getColonyLoyaltyModifiers()) {
            boolean discovered = isDiscovered(Category.LOYALTY_MODIFIER, modifier.getId());
            String line = String.format(
                    LanguageStrings.get(LanguageStrings.LOYALTY_MODIFIER_LINE),
                    modifier.getName(),
                    modifier.getLoyaltyDelta());
            if (!passesFilter(discovered, line)) {
                continue;
            }
            if (!discovered) {
                JLabel item = new JLabel(
                        LanguageStrings.get(LanguageStrings.HELP_UNDISCOVERED_TITLE),
                        GameConstants.ICON_UNKNOWN,
                        SwingConstants.LEFT);
                item.setFont(AssetStyles.FONT_NORMAL);
                item.setForeground(AssetStyles.FONT_COLOR);
                item.setIconTextGap(8);
                item.setToolTipText(LanguageStrings.get(LanguageStrings.HELP_HINT_LOYALTY_MODIFIER));
                item.setAlignmentX(Component.LEFT_ALIGNMENT);
                list.add(item);
                continue;
            }
            JLabel item = new JLabel(line, GameConstants.ICON_STAT_LOYALTY, SwingConstants.LEFT);
            item.setFont(AssetStyles.FONT_NORMAL);
            item.setForeground(AssetStyles.FONT_COLOR);
            item.setIconTextGap(8);
            item.setAlignmentX(Component.LEFT_ALIGNMENT);
            list.add(item);
        }
        JLabel militaryLine = new JLabel(
                LanguageStrings.get(LanguageStrings.HELP_LOYALTY_MODIFIER_MILITARY),
                GameConstants.ICON_STAT_MILITARY_POWER,
                SwingConstants.LEFT);
        militaryLine.setFont(AssetStyles.FONT_NORMAL);
        militaryLine.setForeground(AssetStyles.FONT_COLOR);
        militaryLine.setIconTextGap(8);
        militaryLine.setAlignmentX(Component.LEFT_ALIGNMENT);
        list.add(militaryLine);
        JLabel distanceLine = new JLabel(
                LanguageStrings.get(LanguageStrings.HELP_LOYALTY_MODIFIER_DISTANCE),
                GameConstants.ICON_STAT_LOYALTY,
                SwingConstants.LEFT);
        distanceLine.setFont(AssetStyles.FONT_NORMAL);
        distanceLine.setForeground(AssetStyles.FONT_COLOR);
        distanceLine.setIconTextGap(8);
        distanceLine.setAlignmentX(Component.LEFT_ALIGNMENT);
        list.add(distanceLine);
        return list;
    }

    private JPanel createMilitaryPowerSection() {
        JPanel panel = new JPanel(new BorderLayout(8, 0));
        panel.setBackground(AssetStyles.BACKGROUND_COLOR);
        panel.setBorder(new EmptyBorder(8, 8, 8, 8));
        JLabel iconLabel = new JLabel(GameConstants.ICON_STAT_MILITARY_POWER);
        iconLabel.setVerticalAlignment(SwingConstants.TOP);
        panel.add(iconLabel, BorderLayout.WEST);
        JLabel body = new JLabel("<html><body style='width:280px'>"
                + LanguageStrings.get(LanguageStrings.HELP_MILITARY_POWER_BODY) + "</body></html>");
        body.setFont(AssetStyles.FONT_NORMAL);
        body.setForeground(AssetStyles.FONT_COLOR);
        panel.add(body, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createReputationSection() {
        JPanel list = new VerticalScrollPanel(8);

        for (DiplomaticReputation reputation : GameConstants.getDiplomaticReputations()) {
            String label = reputation.getName() + String.format(
                    LanguageStrings.get(LanguageStrings.HELP_TIER_MIN_SCORE), reputation.getMinScore());
            JLabel item = new JLabel(label, reputation.getIcon(), SwingConstants.LEFT);
            item.setFont(AssetStyles.FONT_NORMAL);
            item.setForeground(AssetStyles.FONT_COLOR);
            item.setIconTextGap(8);
            list.add(item);
        }
        return list;
    }

    private JPanel createIntelligenceSection() {
        JPanel panel = new JPanel(new BorderLayout(8, 0));
        panel.setBackground(AssetStyles.BACKGROUND_COLOR);
        panel.setBorder(new EmptyBorder(8, 8, 8, 8));
        JLabel iconLabel = new JLabel(GameConstants.ICON_STAT_INTELLIGENCE);
        iconLabel.setVerticalAlignment(SwingConstants.TOP);
        panel.add(iconLabel, BorderLayout.WEST);
        JLabel body = new JLabel("<html><body style='width:280px'>"
                + LanguageStrings.get(LanguageStrings.HELP_INTELLIGENCE_BODY) + "</body></html>");
        body.setFont(AssetStyles.FONT_NORMAL);
        body.setForeground(AssetStyles.FONT_COLOR);
        panel.add(body, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createSeasonListPanel(String title, List<Season> constants) {
        JPanel panel = new VerticalScrollPanel(0);
        
        JLabel titleLabel = new JLabel("<html><b>" + title + "</b></html>");
        titleLabel.setFont(AssetStyles.FONT_BOLD);
        titleLabel.setForeground(AssetStyles.FONT_COLOR_HEADER);
        panel.add(titleLabel);
        
        for (Season constant : constants) {
            JLabel item = new JLabel(constant.getName(), constant.getIcon(), SwingConstants.LEFT);
            item.setFont(AssetStyles.FONT_NORMAL);
            item.setForeground(AssetStyles.FONT_COLOR);
            panel.add(item);
        }
        return panel;
    }

    private JPanel createWeatherListPanel(String title, List<Weather> constants) {
        JPanel panel = new VerticalScrollPanel(0);
        
        JLabel titleLabel = new JLabel("<html><b>" + title + "</b></html>");
        titleLabel.setFont(AssetStyles.FONT_BOLD);
        titleLabel.setForeground(AssetStyles.FONT_COLOR_HEADER);
        panel.add(titleLabel);
        
        for (Weather constant : constants) {
            boolean discovered = isDiscovered(Category.WEATHER, constant.getId());
            if (!passesFilter(discovered, constant.getName())) {
                continue;
            }
            String text = discovered ? constant.getName() : LanguageStrings.get(LanguageStrings.HELP_UNDISCOVERED_TITLE);
            ImageIcon icon = discovered ? constant.getIcon() : GameConstants.ICON_UNKNOWN;
            JLabel item = new JLabel(text, icon, SwingConstants.LEFT);
            item.setFont(AssetStyles.FONT_NORMAL);
            item.setForeground(AssetStyles.FONT_COLOR);
            if (!discovered) {
                item.setToolTipText(LanguageStrings.get(LanguageStrings.HELP_HINT_WEATHER));
            }
            panel.add(item);
        }
        return panel;
    }

    private JPanel createTimeOfDayListPanel(String title, List<TimeOfDay> constants) {
        JPanel panel = new VerticalScrollPanel(0);
        
        JLabel titleLabel = new JLabel("<html><b>" + title + "</b></html>");
        titleLabel.setFont(AssetStyles.FONT_BOLD);
        titleLabel.setForeground(AssetStyles.FONT_COLOR_HEADER);
        panel.add(titleLabel);
        
        for (TimeOfDay constant : constants) {
            JLabel item = new JLabel(constant.getName(), constant.getIcon(), SwingConstants.LEFT);
            item.setFont(AssetStyles.FONT_NORMAL);
            item.setForeground(AssetStyles.FONT_COLOR);
            panel.add(item);
        }
        return panel;
    }

    private JPanel createMoonPhaseListPanel(String title, List<MoonPhase> constants) {
        JPanel panel = new VerticalScrollPanel(0);
        
        JLabel titleLabel = new JLabel("<html><b>" + title + "</b></html>");
        titleLabel.setFont(AssetStyles.FONT_BOLD);
        titleLabel.setForeground(AssetStyles.FONT_COLOR_HEADER);
        panel.add(titleLabel);
        
        for (MoonPhase constant : constants) {
            JLabel item = new JLabel(constant.getName(), constant.getIcon(), SwingConstants.LEFT);
            item.setFont(AssetStyles.FONT_NORMAL);
            item.setForeground(AssetStyles.FONT_COLOR);
            panel.add(item);
        }
        return panel;
    }

    private JPanel createTemperatureListPanel(String title, List<Temperature> constants) {
        JPanel panel = new VerticalScrollPanel(0);
        
        JLabel titleLabel = new JLabel("<html><b>" + title + "</b></html>");
        titleLabel.setFont(AssetStyles.FONT_BOLD);
        titleLabel.setForeground(AssetStyles.FONT_COLOR_HEADER);
        panel.add(titleLabel);
        
        for (Temperature constant : constants) {
            JLabel item = new JLabel(LanguageStrings.format(LanguageStrings.HELP_TEMP_MAX_FMT, constant.getName(), constant.getMaxTemp()), constant.getIcon(), SwingConstants.LEFT);
            item.setFont(AssetStyles.FONT_NORMAL);
            item.setForeground(AssetStyles.FONT_COLOR);
            panel.add(item);
        }
        return panel;
    }

    private JPanel createHumidityListPanel(String title, List<Humidity> constants) {
        JPanel panel = new VerticalScrollPanel(0);
        
        JLabel titleLabel = new JLabel("<html><b>" + title + "</b></html>");
        titleLabel.setFont(AssetStyles.FONT_BOLD);
        titleLabel.setForeground(AssetStyles.FONT_COLOR_HEADER);
        panel.add(titleLabel);
        
        for (Humidity constant : constants) {
            JLabel item = new JLabel(constant.getName(), constant.getIcon(), SwingConstants.LEFT);
            item.setFont(AssetStyles.FONT_NORMAL);
            item.setForeground(AssetStyles.FONT_COLOR);
            panel.add(item);
        }
        return panel;
    }

    private static ImageIcon sourceSpriteTier(ResourceType res, int tier) {
        switch (tier) {
            case 0:
                return res.getSourceSpriteSmall();
            case 1:
                return res.getSourceSpriteMedium();
            case 2:
                return res.getSourceSpriteBig();
            case 3:
                return res.getSourceSpriteHuge();
            default:
                return null;
        }
    }

    private JComponent createWorldPanel() {
        JPanel panel = new VerticalScrollPanel();

        JPanel resourcesPanel = new JPanel(new BorderLayout());
        resourcesPanel.setBackground(AssetStyles.BACKGROUND_COLOR);
        resourcesPanel.setBorder(BorderFactory.createTitledBorder(AssetStyles.PANEL_BORDER, LanguageStrings.get("PANEL_RESOURCES"), 
                javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION, 
                javax.swing.border.TitledBorder.DEFAULT_POSITION, 
                AssetStyles.FONT_BOLD, AssetStyles.FONT_COLOR_HEADER));

        List<ResourceType> resourceList = GameConstants.getResources();
        List<ResourceType> visibleResources = new ArrayList<>();
        for (ResourceType res : resourceList) {
            boolean discovered = isDiscovered(Category.RESOURCE, res.getId());
            if (passesFilter(discovered, res.getName())) {
                visibleResources.add(res);
            }
        }
        int n = visibleResources.size();

        JPanel grid = new JPanel(new GridBagLayout());
        grid.setBackground(AssetStyles.BACKGROUND_COLOR);
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(4, 8, 4, 8);
        gc.anchor = GridBagConstraints.CENTER;

        if (n > 0) {
            gc.gridx = 0;
            gc.gridy = 0;
            gc.weightx = 0;
            JPanel corner = new JPanel();
            corner.setBackground(AssetStyles.BACKGROUND_COLOR);
            grid.add(corner, gc);

            for (int i = 0; i < n; i++) {
                ResourceType res = visibleResources.get(i);
                boolean discovered = isDiscovered(Category.RESOURCE, res.getId());
                gc.gridx = i + 1;
                gc.gridy = 0;
                gc.weightx = 1.0 / Math.max(1, n);
                gc.anchor = GridBagConstraints.WEST;
                String resName = discovered ? res.getName() : LanguageStrings.get(LanguageStrings.HELP_UNDISCOVERED_TITLE);
                ImageIcon resIcon = discovered ? res.getIcon() : GameConstants.ICON_UNKNOWN;
                JLabel hdr = new JLabel(resName, resIcon, SwingConstants.LEFT);
                hdr.setFont(AssetStyles.FONT_NORMAL);
                hdr.setForeground(AssetStyles.FONT_COLOR);
                if (!discovered) {
                    hdr.setToolTipText(LanguageStrings.get(LanguageStrings.HELP_HINT_RESOURCE));
                }
                grid.add(hdr, gc);
            }
            gc.anchor = GridBagConstraints.CENTER;

            String[] sizeKeys = {
                    LanguageStrings.HELP_RESOURCE_SOURCE_SMALL,
                    LanguageStrings.HELP_RESOURCE_SOURCE_MEDIUM,
                    LanguageStrings.HELP_RESOURCE_SOURCE_BIG,
                    LanguageStrings.HELP_RESOURCE_SOURCE_HUGE
            };
            for (int r = 0; r < 4; r++) {
                gc.gridx = 0;
                gc.gridy = r + 1;
                gc.weightx = 0;
                gc.anchor = GridBagConstraints.EAST;
                JLabel sizeLabel = new JLabel(LanguageStrings.get(sizeKeys[r]));
                sizeLabel.setFont(AssetStyles.FONT_SMALL);
                sizeLabel.setForeground(AssetStyles.FONT_COLOR);
                grid.add(sizeLabel, gc);
                gc.anchor = GridBagConstraints.CENTER;
                for (int i = 0; i < n; i++) {
                    ResourceType res = visibleResources.get(i);
                    boolean discovered = isDiscovered(Category.RESOURCE, res.getId());
                    gc.gridx = i + 1;
                    gc.weightx = 1.0 / Math.max(1, n);
                    ImageIcon sp = discovered ? sourceSpriteTier(res, r) : GameConstants.ICON_UNKNOWN;
                    JLabel spLabel = new JLabel(sp);
                    if (!discovered) {
                        spLabel.setToolTipText(LanguageStrings.get(LanguageStrings.HELP_HINT_RESOURCE));
                    }
                    grid.add(spLabel, gc);
                }
            }
        }

        resourcesPanel.add(grid);
        panel.add(resourcesPanel);

        // Biomes
        JPanel biomesPanel = new JPanel(new GridLayout(0, 3, 10, 10));
        biomesPanel.setBackground(AssetStyles.BACKGROUND_COLOR);
        biomesPanel.setBorder(BorderFactory.createTitledBorder(AssetStyles.PANEL_BORDER, LanguageStrings.get("HELP_BIOMES_TITLE"), 
                javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION, 
                javax.swing.border.TitledBorder.DEFAULT_POSITION, 
                AssetStyles.FONT_BOLD, AssetStyles.FONT_COLOR_HEADER));
        
        for (Biome b : GameConstants.getBiomes()) {
            boolean discovered = isDiscovered(Category.BIOME, b.getId());
            if (!passesFilter(discovered, b.getName())) {
                continue;
            }
            String bInfo;
            ImageIcon bIcon;
            if (discovered) {
                String heightRange = b.getMinElevation() == b.getMaxElevation()
                        ? String.valueOf(b.getMinElevation())
                        : b.getMinElevation() + "-" + b.getMaxElevation();
                bInfo = helpHtml("width:120px;",
                        "<b>" + b.getName() + "</b><br>"
                                + LanguageStrings.get(LanguageStrings.HELP_BIOME_TEMP) + b.getTemperature() + "°C<br>"
                                + LanguageStrings.get(LanguageStrings.HELP_BIOME_HUMID) + b.isIsHumid() + "/5<br>"
                                + LanguageStrings.get(LanguageStrings.HELP_BIOME_HEIGHT) + heightRange + "<br>"
                                + LanguageStrings.get("RESOURCE_PLANT") + ": " + b.getPlantAbundance() + "x<br>"
                                + LanguageStrings.get("RESOURCE_MEAT") + ": " + b.getAnimalAbundance() + "x<br>"
                                + LanguageStrings.get("RESOURCE_ROCK") + ": " + b.getMineralAbundance() + "x<br>"
                                + LanguageStrings.get("RESOURCE_FUNGI") + ": " + b.getMushroomAbundance() + "x<br>"
                                + LanguageStrings.get("RESOURCE_RESIN") + ": " + b.getResinAbundance() + "x");
                bIcon = b.getIcon();
            } else {
                bInfo = helpHtml("width:120px;",
                        "<b>" + LanguageStrings.get(LanguageStrings.HELP_UNDISCOVERED_TITLE) + "</b><br>"
                                + LanguageStrings.get(LanguageStrings.HELP_HINT_BIOME));
                bIcon = GameConstants.ICON_UNKNOWN;
            }
            JLabel bLabel = new JLabel(bInfo, bIcon, SwingConstants.LEFT);
            bLabel.setFont(AssetStyles.FONT_SMALL);
            bLabel.setForeground(AssetStyles.FONT_COLOR);
            biomesPanel.add(bLabel);
        }
        panel.add(biomesPanel);

        // World Info (Seasons, Weather, etc.)
        JPanel worldInfoPanel = new JPanel(new GridLayout(0, 3, 10, 10));
        worldInfoPanel.setBackground(AssetStyles.BACKGROUND_COLOR);
        worldInfoPanel.setBorder(BorderFactory.createTitledBorder(AssetStyles.PANEL_BORDER, LanguageStrings.get("HELP_WORLD_INFO_TITLE"), 
                javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION, 
                javax.swing.border.TitledBorder.DEFAULT_POSITION, 
                AssetStyles.FONT_BOLD, AssetStyles.FONT_COLOR_HEADER));
        
        worldInfoPanel.add(createSeasonListPanel(LanguageStrings.get("HELP_SEASONS"), GameConstants.getSeasons()));
        worldInfoPanel.add(createWeatherListPanel(LanguageStrings.get("HELP_WEATHER"), GameConstants.getWeathers()));
        worldInfoPanel.add(createTimeOfDayListPanel(LanguageStrings.get("HELP_TIME_DAY"), GameConstants.getTimesOfDay()));
        worldInfoPanel.add(createMoonPhaseListPanel(LanguageStrings.get("HELP_MOON"), GameConstants.getMoonPhases()));
        worldInfoPanel.add(createTemperatureListPanel(LanguageStrings.get("HELP_TEMP"), GameConstants.getTemperature()));
        worldInfoPanel.add(createHumidityListPanel(LanguageStrings.get("HELP_HUMID"), GameConstants.getHumidity()));

        panel.add(worldInfoPanel);

        JPanel disastersPanel = new JPanel(new BorderLayout(8, 8));
        disastersPanel.setBackground(AssetStyles.BACKGROUND_COLOR);
        disastersPanel.setBorder(BorderFactory.createTitledBorder(AssetStyles.PANEL_BORDER,
                LanguageStrings.get(LanguageStrings.HELP_DISASTERS_TITLE),
                javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION,
                javax.swing.border.TitledBorder.DEFAULT_POSITION,
                AssetStyles.FONT_BOLD, AssetStyles.FONT_COLOR_HEADER));

        JLabel disastersSummary = new JLabel(helpHtml("width:650px;",
                LanguageStrings.get(LanguageStrings.HELP_DISASTERS_BODY)));
        disastersSummary.setFont(AssetStyles.FONT_SMALL);
        disastersSummary.setForeground(AssetStyles.FONT_COLOR);
        disastersSummary.setBorder(new EmptyBorder(4, 6, 8, 6));
        disastersPanel.add(disastersSummary, BorderLayout.NORTH);

        JPanel disastersGrid = new JPanel(new GridLayout(0, 2, 10, 8));
        disastersGrid.setBackground(AssetStyles.BACKGROUND_COLOR);
        for (DisasterType d : GameConstants.getDisasterTypes()) {
            boolean discovered = isDiscovered(Category.DISASTER, d.getId());
            if (!passesFilter(discovered, d.getName() + " " + d.getDescription())) {
                continue;
            }
            String dInfo;
            ImageIcon dIcon;
            if (discovered) {
                dInfo = helpHtml("width:240px;",
                        "<b>" + d.getName() + "</b><br>" + d.getDescription());
                dIcon = d.getIcon() != GameConstants.ICON_UNKNOWN ? d.getIcon() : null;
            } else {
                dInfo = helpHtml("width:240px;",
                        "<b>" + LanguageStrings.get(LanguageStrings.HELP_UNDISCOVERED_TITLE) + "</b><br>"
                                + LanguageStrings.get(LanguageStrings.HELP_HINT_DISASTER));
                dIcon = GameConstants.ICON_UNKNOWN;
            }
            JLabel dLabel = new JLabel(dInfo, dIcon, SwingConstants.LEFT);
            dLabel.setFont(AssetStyles.FONT_SMALL);
            dLabel.setForeground(AssetStyles.FONT_COLOR);
            disastersGrid.add(dLabel);
        }
        disastersPanel.add(disastersGrid, BorderLayout.CENTER);
        panel.add(disastersPanel);
        
        return createVerticalScrollPane(panel);
    }

    private JComponent createUiControlsPanel() {
        JPanel panel = new VerticalScrollPanel();

        JLabel intro = new JLabel(tutorialHtml(LanguageStrings.get(LanguageStrings.HELP_UI_INTRO)));
        styleTutorialLabel(intro);
        intro.setBorder(new EmptyBorder(0, 0, 10, 0));
        panel.add(intro);

        panel.add(createUiControlBarSection());
        panel.add(Box.createRigidArea(new Dimension(0, 10)));
        panel.add(createMusicControlsSection());
        panel.add(Box.createRigidArea(new Dimension(0, 10)));
        panel.add(createGameSpeedIconsSection());
        panel.add(Box.createRigidArea(new Dimension(0, 10)));
        panel.add(createMapLayersSection());

        return createVerticalScrollPane(panel);
    }

    private JPanel createUiControlBarSection() {
        JPanel section = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 8));
        section.setBackground(AssetStyles.BACKGROUND_COLOR);
        section.setBorder(BorderFactory.createTitledBorder(AssetStyles.PANEL_BORDER, LanguageStrings.get(LanguageStrings.HELP_UI_BAR_TITLE),
                javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION,
                javax.swing.border.TitledBorder.DEFAULT_POSITION,
                AssetStyles.FONT_BOLD, AssetStyles.FONT_COLOR_HEADER));
        section.setAlignmentX(Component.LEFT_ALIGNMENT);

        section.add(buildUiControlCell(GameConstants.ICON_SPEED_DOWN, LanguageStrings.UI_CONTROL_SPEED_DOWN_TT));
        section.add(buildUiControlCell(GameConstants.ICON_SPEED_UP, LanguageStrings.UI_CONTROL_SPEED_UP_TT));
        section.add(buildUiControlCell(GameConstants.SPEED_NORMAL.getIcon(), LanguageStrings.UI_CONTROL_SPEED_TT,
                GameConstants.SPEED_NORMAL.getName(), GameConstants.SPEED_NORMAL.getDelayMs()));
        section.add(buildUiControlCell(GameConstants.ICON_SPEED_PAUSE, LanguageStrings.UI_CONTROL_PAUSE_TT));
        section.add(buildUiControlCell(GameConstants.ICON_SPEED_PLAY, LanguageStrings.UI_CONTROL_PLAY_TT));
        section.add(buildUiMenuControlCell());

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBackground(AssetStyles.BACKGROUND_COLOR);
        wrapper.setAlignmentX(Component.LEFT_ALIGNMENT);
        wrapper.add(section, BorderLayout.CENTER);
        return wrapper;
    }

    private JPanel createMusicControlsSection() {
        JPanel section = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 8));
        section.setBackground(AssetStyles.BACKGROUND_COLOR);
        section.setBorder(BorderFactory.createTitledBorder(AssetStyles.PANEL_BORDER, LanguageStrings.get(LanguageStrings.HELP_UI_MUSIC_TITLE),
                javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION,
                javax.swing.border.TitledBorder.DEFAULT_POSITION,
                AssetStyles.FONT_BOLD, AssetStyles.FONT_COLOR_HEADER));
        section.setAlignmentX(Component.LEFT_ALIGNMENT);

        section.add(buildUiControlCell(GameConstants.ICON_MUSIC_PREV, LanguageStrings.MUSIC_PREV_TT));
        section.add(buildUiControlCell(GameConstants.ICON_MUSIC_PLAY, LanguageStrings.MUSIC_PLAY_TT));
        section.add(buildUiControlCell(GameConstants.ICON_MUSIC_PAUSE, LanguageStrings.MUSIC_PAUSE_TT));
        section.add(buildUiControlCell(GameConstants.ICON_MUSIC_NEXT, LanguageStrings.MUSIC_NEXT_TT));
        section.add(buildUiControlCell(GameConstants.ICON_MUSIC_SHUFFLE, LanguageStrings.MUSIC_SHUFFLE_TT));
        section.add(buildUiControlCell(GameConstants.ICON_MUSIC_MUTE, LanguageStrings.MUSIC_MUTE_TT));
        section.add(buildUiControlCell(GameConstants.ICON_MUSIC_UNMUTE, LanguageStrings.MUSIC_UNMUTE_TT));

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBackground(AssetStyles.BACKGROUND_COLOR);
        wrapper.setAlignmentX(Component.LEFT_ALIGNMENT);
        wrapper.add(section, BorderLayout.CENTER);
        return wrapper;
    }

    private JPanel createGameSpeedIconsSection() {
        JPanel grid = new JPanel(new GridLayout(0, 3, 10, 10));
        grid.setBackground(AssetStyles.BACKGROUND_COLOR);
        grid.setBorder(BorderFactory.createTitledBorder(AssetStyles.PANEL_BORDER, LanguageStrings.get(LanguageStrings.HELP_UI_SPEEDS_TITLE),
                javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION,
                javax.swing.border.TitledBorder.DEFAULT_POSITION,
                AssetStyles.FONT_BOLD, AssetStyles.FONT_COLOR_HEADER));
        grid.setAlignmentX(Component.LEFT_ALIGNMENT);

        grid.add(buildSpeedIconCell(LanguageStrings.get(LanguageStrings.HELP_UI_SPEED_PAUSED),
                GameConstants.ICON_SPEED_ZERO,
                LanguageStrings.get(LanguageStrings.UI_CONTROL_PAUSED_TT)));

        for (GameSpeed speed : GameConstants.getGameSpeeds()) {
            grid.add(buildSpeedIconCell(speed.getName(), speed.getIcon(),
                    LanguageStrings.format(LanguageStrings.HELP_UI_SPEED_MS,
                            AssetStyles.formatNumber(speed.getDelayMs()))));
        }

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBackground(AssetStyles.BACKGROUND_COLOR);
        wrapper.setAlignmentX(Component.LEFT_ALIGNMENT);
        wrapper.add(grid, BorderLayout.CENTER);
        return wrapper;
    }

    private JPanel createMapLayersSection() {
        JPanel section = new JPanel(new BorderLayout(8, 8));
        section.setBackground(AssetStyles.BACKGROUND_COLOR);
        section.setBorder(BorderFactory.createTitledBorder(AssetStyles.PANEL_BORDER, LanguageStrings.get(LanguageStrings.HELP_UI_MAP_LAYERS),
                javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION,
                javax.swing.border.TitledBorder.DEFAULT_POSITION,
                AssetStyles.FONT_BOLD, AssetStyles.FONT_COLOR_HEADER));
        section.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel label = new JLabel(tutorialHtml(LanguageStrings.get(LanguageStrings.HELP_UI_MAP_LAYERS_DESC)));
        styleTutorialLabel(label);
        label.setBorder(new EmptyBorder(4, 8, 6, 8));
        section.add(label, BorderLayout.CENTER);

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBackground(AssetStyles.BACKGROUND_COLOR);
        wrapper.setAlignmentX(Component.LEFT_ALIGNMENT);
        wrapper.add(section, BorderLayout.CENTER);
        return wrapper;
    }

    private JPanel buildUiControlCell(ImageIcon icon, String descKey) {
        return buildUiControlCell(icon, null, descKey, null, null);
    }

    private JPanel buildUiControlCell(ImageIcon icon, String descFormatKey, String speedName, int delayMs) {
        return buildUiControlCell(icon, descFormatKey, null, speedName, delayMs);
    }

    private JPanel buildUiControlCell(ImageIcon icon, String descFormatKey, String descKey,
            String speedName, Integer delayMs) {
        JPanel cell = new JPanel();
        cell.setLayout(new BoxLayout(cell, BoxLayout.Y_AXIS));
        cell.setBackground(AssetStyles.BACKGROUND_COLOR);

        JLabel iconLabel = new JLabel(icon);
        iconLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        iconLabel.setBorder(new EmptyBorder(0, 0, 4, 0));
        cell.add(iconLabel);

        String desc = descKey != null
                ? LanguageStrings.get(descKey)
                : LanguageStrings.format(descFormatKey, speedName, AssetStyles.formatNumber(delayMs));
        JLabel descLabel = new JLabel(helpHtml("width:110px;font-size:10pt;text-align:center;", desc));
        descLabel.setFont(AssetStyles.FONT_SMALL);
        descLabel.setForeground(AssetStyles.FONT_COLOR);
        descLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        cell.add(descLabel);
        return cell;
    }

    private JPanel buildUiMenuControlCell() {
        JPanel cell = new JPanel();
        cell.setLayout(new BoxLayout(cell, BoxLayout.Y_AXIS));
        cell.setBackground(AssetStyles.BACKGROUND_COLOR);

        JButton menuPreview = new JButton(LanguageStrings.get(LanguageStrings.UI_MENU));
        menuPreview.setEnabled(false);
        menuPreview.setFocusable(false);
        AssetStyles.styleButton(menuPreview);
        menuPreview.setAlignmentX(Component.CENTER_ALIGNMENT);
        cell.add(menuPreview);

        JLabel descLabel = new JLabel(helpHtml("width:110px;font-size:10pt;text-align:center;",
                LanguageStrings.get(LanguageStrings.UI_CONTROL_MENU_TT)));
        descLabel.setFont(AssetStyles.FONT_SMALL);
        descLabel.setForeground(AssetStyles.FONT_COLOR);
        descLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        descLabel.setBorder(new EmptyBorder(4, 0, 0, 0));
        cell.add(descLabel);
        return cell;
    }

    private JLabel buildSpeedIconCell(String title, ImageIcon icon, String detail) {
        String info = helpHtml("width:120px;font-size:11pt;",
                "<b>" + title + "</b><br>" + detail);
        JLabel label = new JLabel(info, icon, SwingConstants.LEFT);
        label.setFont(AssetStyles.FONT_SMALL);
        label.setForeground(AssetStyles.FONT_COLOR);
        label.setIconTextGap(8);
        return label;
    }

    private Colony resolveHelpColony() {
        Engine engine = resolveEngine();
        if (engine == null || engine.getWorld() == null || engine.getWorld().getActiveHex() == null) {
            return null;
        }
        return engine.getWorld().getActiveHex().getColony();
    }

    private JComponent createResearchTreeHelpPanel() {
        Engine engine = resolveEngine();
        ResearchTreePanel panel = new ResearchTreePanel(resolveHelpColony(), engine, null, true);
        panel.updateData();
        return panel;
    }

    private JComponent createBuildingTreeHelpPanel() {
        BuildingTreePanel treePanel = new BuildingTreePanel(
                resolveHelpColony(),
                resolveEngine(),
                null,
                true);
        treePanel.updateData();

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBackground(AssetStyles.BACKGROUND_COLOR);

        JPanel specialInfo = new JPanel(new BorderLayout());
        specialInfo.setBackground(AssetStyles.BACKGROUND_COLOR);
        specialInfo.setBorder(BorderFactory.createCompoundBorder(
                new EmptyBorder(6, 6, 4, 6),
                BorderFactory.createTitledBorder(AssetStyles.PANEL_BORDER,
                        LanguageStrings.get(LanguageStrings.HELP_BUILDINGS_SPECIAL_TITLE),
                        javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION,
                        javax.swing.border.TitledBorder.DEFAULT_POSITION,
                        AssetStyles.FONT_BOLD, AssetStyles.FONT_COLOR_HEADER)));
        JLabel infoLabel = new JLabel(helpHtml("width:650px;font-size:10pt;",
                LanguageStrings.get(LanguageStrings.HELP_BUILDINGS_SPECIAL_BODY)));
        infoLabel.setFont(AssetStyles.FONT_NORMAL);
        infoLabel.setForeground(AssetStyles.FONT_COLOR);
        infoLabel.setBorder(new EmptyBorder(4, 8, 6, 8));
        specialInfo.add(infoLabel, BorderLayout.CENTER);

        wrapper.add(specialInfo, BorderLayout.NORTH);
        wrapper.add(treePanel, BorderLayout.CENTER);
        return wrapper;
    }

    private JComponent createDictionaryPanel(List<Constant> items) {
        return createDictionaryPanel(items, true);
    }

    private static String displayName(Constant c) {
        if (c instanceof Upgrade) {
            return ((Upgrade) c).getDisplayName();
        }
        if (c instanceof Building) {
            return ((Building) c).getDisplayName();
        }
        return c.getName();
    }

    private static ImageIcon tierIconOf(Constant c) {
        if (c instanceof Upgrade) {
            return ((Upgrade) c).getTierIcon();
        }
        if (c instanceof Building) {
            return ((Building) c).getTierIcon();
        }
        return null;
    }

    private static String tierNameOf(Constant c) {
        if (c instanceof Upgrade) {
            return ((Upgrade) c).getTier().getName();
        }
        if (c instanceof Building) {
            return ((Building) c).getTier().getName();
        }
        return null;
    }

    private static int tierIdOf(Constant c) {
        if (c instanceof Upgrade) {
            return ((Upgrade) c).getTier().getId();
        }
        if (c instanceof Building) {
            return ((Building) c).getTier().getId();
        }
        return Integer.MAX_VALUE;
    }

    private boolean isDictionaryItemDiscovered(Constant c) {
        if (c instanceof Synergy) {
            return isDiscovered(Category.SYNERGY, c.getId());
        }
        if (c instanceof Upgrade) {
            return isDiscovered(Category.UPGRADE, c.getId());
        }
        if (c instanceof Building) {
            return isDiscovered(Category.BUILDING, c.getId());
        }
        if (c instanceof Assimilation) {
            return isDiscovered(Category.ASSIMILATION, c.getId());
        }
        return true;
    }

    private static String dictionaryHintKey(Constant c) {
        if (c instanceof Synergy) {
            return LanguageStrings.HELP_HINT_SYNERGY;
        }
        if (c instanceof Upgrade) {
            return LanguageStrings.HELP_HINT_UPGRADE;
        }
        if (c instanceof Building) {
            return LanguageStrings.HELP_HINT_BUILDING;
        }
        if (c instanceof Assimilation) {
            return LanguageStrings.HELP_HINT_ASSIMILATION;
        }
        return LanguageStrings.HELP_HINT_SYNERGY;
    }

    private static String dictionarySearchText(Constant c) {
        if (c instanceof Synergy) {
            Synergy s = (Synergy) c;
            String reward = s.getReward() != null ? s.getReward().getFlavorName() : "";
            return s.getName() + " " + s.getDescription() + " " + s.formatRequirementFlavorNames() + " " + reward;
        }
        if (c instanceof Upgrade) {
            Upgrade u = (Upgrade) c;
            return u.getDisplayName() + " " + u.getDescription();
        }
        if (c instanceof Building) {
            Building b = (Building) c;
            return b.getDisplayName() + " " + b.getDescription();
        }
        if (c instanceof Assimilation) {
            Assimilation a = (Assimilation) c;
            return a.getName() + " " + a.getDescription();
        }
        return displayName(c);
    }

    private JComponent createDictionaryPanel(List<Constant> items, boolean showIcons) {
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        splitPane.setBackground(AssetStyles.BACKGROUND_COLOR);
        
        JList<Constant> list = new JList<>();
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setBackground(AssetStyles.BACKGROUND_COLOR);
        list.setForeground(AssetStyles.FONT_COLOR);
        list.setSelectionBackground(AssetStyles.BACKGROUND_SECONDARY);
        list.setSelectionForeground(AssetStyles.FONT_COLOR_HEADER);
        list.setFont(AssetStyles.FONT_NORMAL);
        
        DefaultListModel<Constant> model = new DefaultListModel<>();
        
        List<Constant> sortedItems = new ArrayList<>(items);
        Collections.sort(sortedItems, (a, b) -> {
            boolean da = isDictionaryItemDiscovered(a);
            boolean db = isDictionaryItemDiscovered(b);
            if (da != db) {
                return da ? -1 : 1;
            }
            if (!da) {
                return Integer.compare(a.getId(), b.getId());
            }
            int byTier = Integer.compare(tierIdOf(a), tierIdOf(b));
            if (byTier != 0) {
                return byTier;
            }
            return displayName(a).compareTo(displayName(b));
        });
        
        for (Constant item : sortedItems) {
            boolean discovered = isDictionaryItemDiscovered(item);
            if (passesFilter(discovered, dictionarySearchText(item))) {
                model.addElement(item);
            }
        }
        
        list.setModel(model);
        list.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (!(value instanceof Constant)) {
                    return label;
                }
                Constant c = (Constant) value;
                if (!isDictionaryItemDiscovered(c)) {
                    label.setText(LanguageStrings.get(LanguageStrings.HELP_UNDISCOVERED_TITLE));
                    label.setIcon(showIcons ? GameConstants.ICON_UNKNOWN : null);
                    label.setToolTipText(LanguageStrings.get(dictionaryHintKey(c)));
                    return label;
                }
                label.setText(displayName(c));
                ImageIcon tierIcon = tierIconOf(c);
                if (showIcons && c.getIcon() != null) {
                    label.setIcon(c.getIcon());
                } else if (tierIcon != null) {
                    label.setIcon(tierIcon);
                    label.setToolTipText(tierNameOf(c));
                } else {
                    label.setIcon(null);
                }
                if (showIcons && tierIcon != null) {
                    JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
                    row.setOpaque(true);
                    row.setBackground(label.getBackground());
                    JLabel itemIcon = new JLabel(c.getIcon());
                    JLabel nameLabel = new JLabel(displayName(c));
                    nameLabel.setFont(label.getFont());
                    nameLabel.setForeground(label.getForeground());
                    JLabel tierLabel = new JLabel(tierIcon);
                    tierLabel.setToolTipText(tierNameOf(c));
                    row.add(itemIcon);
                    row.add(nameLabel);
                    row.add(tierLabel);
                    return row;
                }
                return label;
            }
        });
        
        JScrollPane listScrollPane = new JScrollPane(list);
        listScrollPane.setMinimumSize(new Dimension(200, 100));
        splitPane.setLeftComponent(listScrollPane);

        JEditorPane descriptionArea = new JEditorPane();
        descriptionArea.setEditorKit(new HTMLEditorKit());
        descriptionArea.setEditable(false);
        descriptionArea.setFocusable(false);
        descriptionArea.setBorder(new EmptyBorder(10, 10, 10, 10));
        descriptionArea.setBackground(AssetStyles.BACKGROUND_COLOR);
        
        JScrollPane textScrollPane = new JScrollPane(descriptionArea);
        textScrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        splitPane.setRightComponent(textScrollPane);
        
        list.addListSelectionListener(new ListSelectionListener() {
            @Override
            public void valueChanged(ListSelectionEvent e) {
                if (!e.getValueIsAdjusting()) {
                    Constant selected = list.getSelectedValue();
                    if (selected == null) {
                        descriptionArea.setText(helpHtml("font-size:11pt;", LanguageStrings.get("HELP_SELECT_ITEM")));
                        return;
                    }
                    if (!isDictionaryItemDiscovered(selected)) {
                        String obscuredBody = "<b>" + LanguageStrings.get(LanguageStrings.HELP_UNDISCOVERED_TITLE) + "</b><br><br>"
                                + LanguageStrings.get(dictionaryHintKey(selected));
                        descriptionArea.setText(helpHtml("font-size:11pt;width:250px;", obscuredBody));
                        descriptionArea.setCaretPosition(0);
                        return;
                    }
                    
                    StringBuilder body = new StringBuilder();
                    
                    if (selected instanceof Upgrade) {
                        Upgrade u = (Upgrade) selected;
                        body.append("<b>").append(u.getDisplayName()).append("</b><br><br>");
                        body.append(u.getDescription()).append("<br><br>");
                        body.append("<b>").append(LanguageStrings.get("UI_COST")).append(":</b> ").append(AssetStyles.formatNumber(u.getCost())).append(" RP");
                        Assimilation subtypeAssimilation = GameUnlocks.getAssimilationRequiredForSubtypeRoleUpgrade(u);
                        if (subtypeAssimilation != null) {
                            body.append("<br><b>").append(LanguageStrings.get("UI_REQUIREMENTS")).append(":</b> ")
                                    .append(LanguageStrings.format(
                                            LanguageStrings.UPGRADE_REQUIRES_ASSIMILATION_FMT,
                                            subtypeAssimilation.getName()));
                        } else if (u.getRequirement() != null) {
                            body.append("<br><b>").append(LanguageStrings.get("UI_REQUIREMENTS")).append(":</b> ").append(u.getRequirement().getDisplayName());
                        }
                    } else if (selected instanceof Building) {
                        Building b = (Building) selected;
                        body.append("<b>").append(b.getDisplayName()).append("</b><br><br>");
                        body.append(b.getDescription());
                        if (b.getBuildTime() > 0) {
                             body.append("<br><br><b>").append(LanguageStrings.get("HELP_BUILD_BASE_COST")).append(":</b><br>");
                             body.append(AssetStyles.formatNumber(b.getMineralCost())).append(" ").append(LanguageStrings.get("RESOURCE_ROCK")).append(", ");
                             body.append(AssetStyles.formatNumber(b.getResinCost())).append(" ").append(LanguageStrings.get("RESOURCE_RESIN")).append(", ");
                             if (b.getPlantCost() > 0) {
                                 body.append(AssetStyles.formatNumber(b.getPlantCost())).append(" ").append(LanguageStrings.get("RESOURCE_PLANT")).append(", ");
                             }
                             body.append(LanguageStrings.format(LanguageStrings.UI_HOURS_FMT, AssetStyles.formatNumber(b.getBuildTime())));
                        }
                    } else if (selected instanceof Assimilation) {
                        Assimilation a = (Assimilation) selected;
                        body.append("<b>").append(a.getName()).append("</b><br><br>");
                        body.append(a.getDescription()).append("<br><br>");
                        body.append("<b>").append(LanguageStrings.get("UI_COST")).append(":</b> ").append(AssetStyles.formatNumber(a.getCost())).append(" RP");
                    } else if (selected instanceof Synergy) {
                        Synergy s = (Synergy) selected;
                        body.append("<b>").append(s.getName()).append("</b><br><br>");
                        body.append(s.getDescription()).append("<br><br>");
                        body.append("<b>").append(LanguageStrings.get("UI_REQUIREMENTS")).append(":</b> ")
                                .append(s.formatRequirementFlavorNames());
                        if (s.getReward() != null) {
                            body.append("<br><b>").append(LanguageStrings.get(LanguageStrings.TAB_SYNERGIES)).append(":</b> ")
                                    .append(s.getReward().getFlavorName());
                        }
                    }
                    
                    descriptionArea.setText(helpHtml("font-size:11pt;width:250px;", body.toString()));
                    descriptionArea.setCaretPosition(0);
                }
            }
        });
        
        splitPane.setDividerLocation(250);
        return splitPane;
    }

    public static void showTutorialDialog(Component parent) {
        showTutorialDialog(parent, null);
    }

    public static void showTutorialDialog(Component parent, Engine engine) {
        Window window = SwingUtilities.getWindowAncestor(parent);
        JDialog dialog = new JDialog(window, LanguageStrings.withAppDisplayName(LanguageStrings.HELP_TUTORIAL_TITLE), Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setLayout(new BorderLayout());

        String[] pageTitleKeys = {
                LanguageStrings.HELP_TUTORIAL_PAGE_STORY,
                LanguageStrings.HELP_TUTORIAL_PAGE_SURVIVAL,
                LanguageStrings.HELP_TUTORIAL_PAGE_THREATS,
                LanguageStrings.HELP_TUTORIAL_PAGE_COMBAT_ABILITIES,
                LanguageStrings.HELP_TUTORIAL_PAGE_DYNASTY,
                LanguageStrings.HELP_TAB_HOTKEYS
        };
        String[] textContentKeys = {
                LanguageStrings.HELP_WELCOME_STORY,
                LanguageStrings.HELP_TUTORIAL_TIPS,
                LanguageStrings.HELP_TUTORIAL_THREATS,
                LanguageStrings.HELP_TUTORIAL_COMBAT_ABILITIES,
                LanguageStrings.HELP_TUTORIAL_DYNASTY
        };
        Icon[] pageIcons = {
                GameConstants.CLASS_QUEEN.getIcon(),
                GameConstants.CLASS_WORKER.getIcon(),
                GameConstants.ICON_ATTACK,
                GameUnlocks.ABILITY_ABILITY.getIcon(),
                GameUnlocks.ABILITY_DYNASTY.getIcon(),
                GameConstants.ICON_SOCIAL_HELP
        };
        String[] pageHotkeys = {
                "Z / Space",
                "Q - T / P",
                "H",
                "C / Y / U",
                "A / S / D / F / M",
                "ESC / G"
        };
        final int MAX_PAGES = pageTitleKeys.length;

        JPanel rootPanel = new JPanel(new BorderLayout());
        rootPanel.setBackground(AssetStyles.BACKGROUND_COLOR);
        rootPanel.setBorder(TutorialSpotlightOverlay.createCardBorder());

        JPanel headerPanel = new JPanel(new BorderLayout(8, 0));
        headerPanel.setBackground(AssetStyles.BACKGROUND_SECONDARY);
        headerPanel.setBorder(new EmptyBorder(10, 12, 10, 12));

        JLabel iconLabel = new JLabel(pageIcons[0]);
        headerPanel.add(iconLabel, BorderLayout.WEST);

        JLabel pageTitleLabel = new JLabel(LanguageStrings.get(pageTitleKeys[0]));
        pageTitleLabel.setFont(AssetStyles.FONT_TITLE);
        pageTitleLabel.setForeground(AssetStyles.FONT_COLOR_HEADER);
        headerPanel.add(pageTitleLabel, BorderLayout.CENTER);

        JLabel stepLabel = new JLabel(LanguageStrings.format(LanguageStrings.HELP_TUTORIAL_STEP_FMT, 1, MAX_PAGES));
        stepLabel.setFont(AssetStyles.FONT_BOLD);
        stepLabel.setForeground(AssetStyles.FONT_COLOR);
        headerPanel.add(stepLabel, BorderLayout.EAST);

        JPanel centerWrapper = new JPanel(new BorderLayout(0, 8));
        centerWrapper.setBackground(AssetStyles.BACKGROUND_COLOR);
        centerWrapper.setBorder(new EmptyBorder(10, 14, 8, 14));

        JPanel hotkeyPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        hotkeyPanel.setBackground(AssetStyles.BACKGROUND_COLOR);
        JLabel hotkeyBadgeLabel = TutorialSpotlightOverlay.createHotkeyBadgeLabel();
        hotkeyPanel.add(hotkeyBadgeLabel);
        centerWrapper.add(hotkeyPanel, BorderLayout.NORTH);

        JPanel cardPanel = new JPanel(new CardLayout());
        cardPanel.setBackground(AssetStyles.BACKGROUND_COLOR);
        cardPanel.setPreferredSize(new Dimension(540, 340));

        for (int i = 0; i < textContentKeys.length; i++) {
            JTextArea bodyArea = new JTextArea(LanguageStrings.get(textContentKeys[i]));
            bodyArea.setFont(AssetStyles.FONT_NORMAL);
            bodyArea.setForeground(AssetStyles.FONT_COLOR);
            bodyArea.setBackground(AssetStyles.BACKGROUND_COLOR);
            bodyArea.setWrapStyleWord(true);
            bodyArea.setLineWrap(true);
            bodyArea.setEditable(false);
            bodyArea.setFocusable(false);
            bodyArea.setBorder(new EmptyBorder(4, 4, 4, 4));
            bodyArea.setCaretPosition(0);

            JScrollPane pageScroll = new JScrollPane(bodyArea);
            pageScroll.setBorder(null);
            pageScroll.setBackground(AssetStyles.BACKGROUND_COLOR);
            pageScroll.getViewport().setBackground(AssetStyles.BACKGROUND_COLOR);
            pageScroll.getVerticalScrollBar().setUnitIncrement(16);
            pageScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
            cardPanel.add(pageScroll, String.valueOf(i));
        }

        JScrollPane hotkeyScroll = new JScrollPane(buildHotkeysGridContent());
        hotkeyScroll.setBorder(null);
        hotkeyScroll.getVerticalScrollBar().setUnitIncrement(16);
        hotkeyScroll.setBackground(AssetStyles.BACKGROUND_COLOR);
        hotkeyScroll.getViewport().setBackground(AssetStyles.BACKGROUND_COLOR);
        cardPanel.add(hotkeyScroll, String.valueOf(MAX_PAGES - 1));

        centerWrapper.add(cardPanel, BorderLayout.CENTER);

        JPanel footerPanel = new JPanel(new BorderLayout());
        footerPanel.setBackground(AssetStyles.BACKGROUND_COLOR);
        footerPanel.setBorder(new EmptyBorder(6, 12, 10, 12));

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        buttonPanel.setBackground(AssetStyles.BACKGROUND_COLOR);

        JButton skipBtn = new JButton(LanguageStrings.get(LanguageStrings.HELP_SKIP_TUTORIAL));
        JButton backBtn = new JButton("< " + LanguageStrings.get(LanguageStrings.UI_BACK));
        JButton nextOrFinishBtn = new JButton(LanguageStrings.get(LanguageStrings.UI_NEXT) + " >");

        for (JButton btn : new JButton[]{skipBtn, backBtn, nextOrFinishBtn}) {
            AssetStyles.styleButton(btn);
            btn.setFocusable(false);
        }

        skipBtn.addActionListener(e -> dialog.dispose());

        final int[] currentPage = {0};

        Runnable updateButtons = () -> {
            int idx = currentPage[0];
            Icon icon = pageIcons[idx];
            iconLabel.setIcon(icon);
            iconLabel.setVisible(icon != null);
            pageTitleLabel.setText(LanguageStrings.get(pageTitleKeys[idx]));
            stepLabel.setText(LanguageStrings.format(LanguageStrings.HELP_TUTORIAL_STEP_FMT, idx + 1, MAX_PAGES));

            String hotkey = pageHotkeys[idx];
            if (hotkey != null && !hotkey.isBlank()) {
                hotkeyBadgeLabel.setText(LanguageStrings.format(LanguageStrings.SPOTLIGHT_HOTKEY_FMT, hotkey));
                hotkeyPanel.setVisible(true);
            } else {
                hotkeyPanel.setVisible(false);
            }

            backBtn.setEnabled(idx > 0);
            nextOrFinishBtn.setText(idx == MAX_PAGES - 1
                    ? LanguageStrings.get(LanguageStrings.UI_FINISH)
                    : LanguageStrings.get(LanguageStrings.UI_NEXT) + " >");
            CardLayout cl = (CardLayout) cardPanel.getLayout();
            cl.show(cardPanel, String.valueOf(idx));
        };

        Runnable goNextOrFinish = () -> {
            if (currentPage[0] < MAX_PAGES - 1) {
                currentPage[0]++;
                updateButtons.run();
            } else {
                dialog.dispose();
            }
        };

        backBtn.addActionListener(e -> {
            if (currentPage[0] > 0) {
                currentPage[0]--;
                updateButtons.run();
            }
        });

        nextOrFinishBtn.addActionListener(e -> goNextOrFinish.run());

        InputMap rootInput = dialog.getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap rootActions = dialog.getRootPane().getActionMap();
        rootInput.put(KeyStroke.getKeyStroke(KeyEvent.VK_RIGHT, 0), "tutorialNext");
        rootActions.put("tutorialNext", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (currentPage[0] < MAX_PAGES - 1) {
                    currentPage[0]++;
                    updateButtons.run();
                }
            }
        });
        rootInput.put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "tutorialContinue");
        rootActions.put("tutorialContinue", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                goNextOrFinish.run();
            }
        });
        rootInput.put(KeyStroke.getKeyStroke(KeyEvent.VK_LEFT, 0), "tutorialBack");
        rootActions.put("tutorialBack", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (currentPage[0] > 0) {
                    currentPage[0]--;
                    updateButtons.run();
                }
            }
        });
        rootInput.put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "tutorialClose");
        rootActions.put("tutorialClose", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                dialog.dispose();
            }
        });

        buttonPanel.add(skipBtn);
        buttonPanel.add(backBtn);
        buttonPanel.add(nextOrFinishBtn);
        footerPanel.add(buttonPanel, BorderLayout.CENTER);

        updateButtons.run();

        rootPanel.add(headerPanel, BorderLayout.NORTH);
        rootPanel.add(centerWrapper, BorderLayout.CENTER);
        rootPanel.add(footerPanel, BorderLayout.SOUTH);
        dialog.add(rootPanel, BorderLayout.CENTER);
        UiDialogUtils.show(dialog, parent);
    }

    public static void showRoadmapDialog(Component parent) {
        showTextFileDialog(parent, LanguageStrings.ROADMAP_TITLE,
                ClasspathTextFiles.load(AssetStyles.META_ROADMAP, LanguageStrings.ROADMAP_UNAVAILABLE));
    }

    public static void showCreditsDialog(Component parent) {
        showTextFileDialog(parent, LanguageStrings.CREDITS_TITLE,
                ClasspathTextFiles.load(AssetStyles.META_CREDITS, LanguageStrings.CREDITS_UNAVAILABLE));
    }

    public static void showAuditDialog(Component parent) {
        showTextFileDialog(parent, LanguageStrings.AUDIT_TITLE,
                ClasspathTextFiles.load(AssetStyles.META_AUDIT, LanguageStrings.AUDIT_UNAVAILABLE));
    }

    public static void showLicenseDialog(Component parent) {
        showTextFileDialog(parent, LanguageStrings.LICENSE_TITLE,
                ClasspathTextFiles.load(AssetStyles.META_LICENSE, LanguageStrings.LICENSE_UNAVAILABLE));
    }

    public static String loadVersionText() {
        String version = ClasspathTextFiles.load(AssetStyles.META_VERSION, LanguageStrings.VERSION_UNAVAILABLE).trim();
        return version.isEmpty()
                ? LanguageStrings.get(LanguageStrings.VERSION_UNAVAILABLE)
                : version;
    }

    private static void showTextFileDialog(Component parent, String titleKey, String text) {
        Window window = SwingUtilities.getWindowAncestor(parent);
        JDialog dialog = new JDialog(window, LanguageStrings.get(titleKey), Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setLayout(new BorderLayout());

        JTextArea textArea = new JTextArea(text);
        textArea.setEditable(false);
        textArea.setLineWrap(false);
        textArea.setFont(AssetStyles.FONT_MONOSPACED);
        textArea.setBackground(AssetStyles.BACKGROUND_COLOR);
        textArea.setForeground(AssetStyles.FONT_COLOR);
        textArea.setBorder(new EmptyBorder(12, 12, 12, 12));
        textArea.setCaretPosition(0);

        JScrollPane scrollPane = new JScrollPane(textArea);
        scrollPane.setPreferredSize(new Dimension(720, 520));
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        dialog.add(scrollPane, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttonPanel.setBackground(AssetStyles.BACKGROUND_COLOR);

        JButton closeButton = new JButton(LanguageStrings.get(LanguageStrings.UI_CLOSE));
        AssetStyles.styleButton(closeButton);
        closeButton.addActionListener(e -> dialog.dispose());
        buttonPanel.add(closeButton);

        dialog.add(buttonPanel, BorderLayout.SOUTH);
        UiDialogUtils.show(dialog, window != null ? window : parent);
    }

    JTabbedPane getMainTabsForTest() {
        return mainTabs;
    }

    String getDiscoveryProgressTextForTest() {
        return discoveryProgressLabel.getText();
    }

    void setSearchTextForTest(String text) {
        searchField.setText(text != null ? text : "");
    }

    void setFilterModeForTest(int mode) {
        filterCombo.setSelectedIndex(mode);
    }

    public static class HelpDialog extends ZeroDialog {
        private final HelpPanel helpPanel;

        public HelpDialog(MainFrame frame) {
            super(frame, LanguageStrings.UI_HELP, AssetStyles.DEFAULT_DIALOG_SIZE);

            setLayout(new BorderLayout());

            helpPanel = new HelpPanel(frame, true);
            helpPanel.ensureTabsContentCurrent();

            add(helpPanel, BorderLayout.CENTER);
            registerCloseKey(KeyEvent.VK_G);
        }

        public void selectTab(int index) {
            if (index >= 0 && index < helpPanel.mainTabs.getTabCount()) {
                helpPanel.mainTabs.setSelectedIndex(index);
            }
        }

        public void markDirty() {
            helpPanel.markDirty();
        }

        public void refreshFromDiscoveryChange() {
            helpPanel.markDirty();
            helpPanel.ensureTabsContentCurrent();
        }

        @Override
        public void showDialog() {
            if (getOwner() != null && getOwner().isVisible()) {
                setBounds(getOwner().getBounds());
                setPreferredSize(getOwner().getSize());
            }
            refreshDialog();
            normalizeSouthPanelButtons();
            disableFocusTraversal(this);
            if (getOwner() != null && getOwner().isVisible()) {
                setBounds(getOwner().getBounds());
            } else {
                Dimension size = getPreferredSize();
                if (size == null || size.width < AssetStyles.DEFAULT_DIALOG_SIZE.width) {
                    size = AssetStyles.DEFAULT_DIALOG_SIZE;
                }
                setSize(size);
                setLocationRelativeTo(null);
            }
            if (getOwner() instanceof MainFrame mainFrame) {
                mainFrame.applyGameCursors(this);
            }
            setVisible(true);
        }

        @Override
        protected void refreshDialog() {
            helpPanel.markDirty();
            helpPanel.ensureTabsContentCurrent();
            helpPanel.refreshTranslations();
        }

        @Override
        public void refreshTheme() {
            super.refreshTheme();
            helpPanel.refreshTheme();
        }
    }
}
