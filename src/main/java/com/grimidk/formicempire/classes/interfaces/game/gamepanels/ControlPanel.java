package com.grimidk.formicempire.classes.interfaces.game.gamepanels;

import com.grimidk.formicempire.classes.constants.misc.GameSpeed;
import com.grimidk.formicempire.classes.infrasctructure.Engine;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameUnlocks;
import com.grimidk.formicempire.classes.interfaces.ui.AssetStyles;
import com.grimidk.formicempire.classes.interfaces.ui.util.EdgeTriggeredKeyBindings;
import com.grimidk.formicempire.classes.infrasctructure.i18n.LanguageStrings;
import com.grimidk.formicempire.classes.interfaces.HelpPanel;
import com.grimidk.formicempire.classes.interfaces.MainFrame;
import com.grimidk.formicempire.classes.interfaces.game.TriggerTutorialCatalog.ActionTarget;

import java.util.EnumSet;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.awt.*;
import java.awt.event.KeyEvent;
import javax.swing.*;

public class ControlPanel extends ZeroGamePanel {

    private static final Dimension SPEED_ICON_SLOT_SIZE = new Dimension(32, 32);

    private final MainFrame frame;
    private final Runnable handleBackButtonCallback;
    private final Runnable showHatchRateDialogCallback;
    private final Runnable showResearchDialogCallback;
    private final Runnable showBuildDialogCallback;
    private final Runnable showAssimilationDialogCallback;
    private final Runnable showSynergyDialogCallback;
    private final RoleManagementCallback showRoleManagementDialogCallback;
    private final Runnable showAbilitiesDialogCallback;
    private final Runnable showHuntsDialogCallback;
    private final Runnable showStatsDialogCallback; 
    private final Runnable toggleViewCallback;
    private final Runnable showMapDialogCallback;
    private final Runnable showDynastyDialogCallback;
    private final Runnable showTradeDialogCallback;
    private final Runnable showDiplomacyDialogCallback;
    private final Runnable showWarDialogCallback;
    private final Runnable showSettingsDialogCallback;
    private final Runnable showHelpDialogCallback;
    private final BooleanSupplier dynastyDialogOpenCheck;
    private final BooleanSupplier huntsUnlockedCheck;

    // --- UI Components ---
    private final JButton speedUpButton = new JButton();
    private final JButton speedDownButton = new JButton();
    private final JLabel tickLabel = new JLabel();
    private final JButton playPauseButton = new JButton();
    private final JButton menuButton = new JButton(LanguageStrings.get(LanguageStrings.UI_MENU));
    private final JPopupMenu gameMenu = new JPopupMenu();
    private JMenu colonyMenu;
    private JMenu dynastyMenu;
    
    private JMenuItem backToGame;
    private JMenuItem toggleView;
    private JMenuItem showMap;
    private JMenuItem showStats;
    private JMenuItem manageRoles;
    private JMenuItem manageHatchRates;
    private JMenuItem manageResearch;
    private JMenuItem manageBuilding;
    private JMenuItem manageAssimilation;
    private JMenuItem manageSynergy;
    private JMenuItem manageAbilities;
    private JMenuItem manageHunts;
    private JMenuItem manageDynasty;
    private JMenuItem manageTrade;
    private JMenuItem manageDiplomacy;
    private JMenuItem manageWars;
    private JMenuItem openSettings;
    private JMenuItem showHelp;
    private JMenuItem showTutorial;
    private JMenuItem showAudit;
    private JMenuItem quitToMenu;
    private final Set<ActionTarget> newActionTargets = EnumSet.noneOf(ActionTarget.class);
    private javax.swing.border.Border defaultMenuButtonBorder;
    
    public interface RoleManagementCallback {
        void showDialog(int tabIndex);
    }

    public ControlPanel(MainFrame frame, 
                        Runnable handleBackButtonCallback, 
                        Runnable showHatchRateDialogCallback, 
                        Runnable showResearchDialogCallback, 
                        Runnable showBuildDialogCallback,
                        Runnable showAssimilationDialogCallback,
                        Runnable showSynergyDialogCallback,
                        RoleManagementCallback showRoleManagementDialogCallback,
                        Runnable showAbilitiesDialogCallback,
                        Runnable showHuntsDialogCallback,
                        Runnable showStatsDialogCallback,
                        Runnable toggleViewCallback,
                        Runnable showMapDialogCallback,
                        Runnable showDynastyDialogCallback,
                        Runnable showTradeDialogCallback,
                        Runnable showDiplomacyDialogCallback,
                        Runnable showWarDialogCallback,
                        Runnable showSettingsDialogCallback,
                        Runnable showHelpDialogCallback,
                        BooleanSupplier dynastyDialogOpenCheck,
                        BooleanSupplier huntsUnlockedCheck) {
        super(new FlowLayout(FlowLayout.RIGHT));
        
        this.frame = frame;
        this.handleBackButtonCallback = handleBackButtonCallback;
        this.showHatchRateDialogCallback = showHatchRateDialogCallback;
        this.showResearchDialogCallback = showResearchDialogCallback;
        this.showBuildDialogCallback = showBuildDialogCallback;
        this.showAssimilationDialogCallback = showAssimilationDialogCallback;
        this.showSynergyDialogCallback = showSynergyDialogCallback;
        this.showRoleManagementDialogCallback = showRoleManagementDialogCallback;
        this.showAbilitiesDialogCallback = showAbilitiesDialogCallback;
        this.showHuntsDialogCallback = showHuntsDialogCallback;
        this.showStatsDialogCallback = showStatsDialogCallback;
        this.toggleViewCallback = toggleViewCallback;
        this.showMapDialogCallback = showMapDialogCallback;
        this.showDynastyDialogCallback = showDynastyDialogCallback;
        this.showTradeDialogCallback = showTradeDialogCallback;
        this.showDiplomacyDialogCallback = showDiplomacyDialogCallback;
        this.showWarDialogCallback = showWarDialogCallback;
        this.showSettingsDialogCallback = showSettingsDialogCallback;
        this.showHelpDialogCallback = showHelpDialogCallback;
        this.dynastyDialogOpenCheck = dynastyDialogOpenCheck;
        this.huntsUnlockedCheck = huntsUnlockedCheck;

        initComponents();
        initLayout();        
        initListeners();
        initKeyBindings();
        updateTickLabel(frame.getEngine());
        updatePlayPauseButton();
    }

    @Override
    protected void initComponents() {
        speedDownButton.setFocusable(false);
        speedUpButton.setFocusable(false);
        playPauseButton.setFocusable(false);
        menuButton.setFocusable(false);
        AssetStyles.styleButton(menuButton);
        defaultMenuButtonBorder = menuButton.getBorder();
        configureIconControlButton(speedUpButton, GameConstants.ICON_SPEED_UP);
        configureIconControlButton(speedDownButton, GameConstants.ICON_SPEED_DOWN);
        configureIconControlButton(playPauseButton, GameConstants.ICON_SPEED_PAUSE);

        tickLabel.setHorizontalAlignment(SwingConstants.CENTER);
        tickLabel.setVerticalAlignment(SwingConstants.CENTER);
        tickLabel.setIconTextGap(0);
        tickLabel.setText("");
        tickLabel.setPreferredSize(SPEED_ICON_SLOT_SIZE);
        tickLabel.setMinimumSize(SPEED_ICON_SLOT_SIZE);
        tickLabel.setMaximumSize(SPEED_ICON_SLOT_SIZE);
        
        // Init menu items
        backToGame = new JMenuItem();
        toggleView = new JMenuItem();
        showMap = new JMenuItem(); 
        showStats = new JMenuItem();
        manageRoles = new JMenuItem();
        manageHatchRates = new JMenuItem();
        manageResearch = new JMenuItem();
        manageBuilding = new JMenuItem();
        manageAssimilation = new JMenuItem();
        manageSynergy = new JMenuItem();
        manageAbilities = new JMenuItem();
        manageHunts = new JMenuItem();
        manageDynasty = new JMenuItem();
        manageTrade = new JMenuItem();
        manageDiplomacy = new JMenuItem();
        manageWars = new JMenuItem();
        openSettings = new JMenuItem();
        showHelp = new JMenuItem();
        showTutorial = new JMenuItem();
        showAudit = new JMenuItem();
        quitToMenu = new JMenuItem();
        
        refreshTranslations();
    }

    @Override
    protected void initLayout() {
        add(speedDownButton);
        add(speedUpButton);
        add(tickLabel);
        add(playPauseButton);
        add(menuButton);
    }
    
    @Override
    public void refreshTranslations() {
        speedUpButton.setToolTipText(LanguageStrings.get(LanguageStrings.UI_CONTROL_SPEED_UP_TT));
        speedDownButton.setToolTipText(LanguageStrings.get(LanguageStrings.UI_CONTROL_SPEED_DOWN_TT));
        menuButton.setText(LanguageStrings.get(LanguageStrings.UI_MENU));
        menuButton.setToolTipText(LanguageStrings.get(LanguageStrings.UI_CONTROL_MENU_TT));
        updateTickLabel(frame.getEngine());
        updatePlayPauseButton();
        
        backToGame.setText(LanguageStrings.get(LanguageStrings.UI_BACK_TO_GAME));
        toggleView.setText(LanguageStrings.get(LanguageStrings.MENU_TOGGLE_VIEW));
        showMap.setText(LanguageStrings.get(LanguageStrings.MENU_WORLD_MAP));
        showStats.setText(LanguageStrings.get(LanguageStrings.MENU_STATS));
        manageRoles.setText(LanguageStrings.get(LanguageStrings.MENU_ROLES));
        manageHatchRates.setText(LanguageStrings.get(LanguageStrings.MENU_HATCH_RATES));
        manageResearch.setText(LanguageStrings.get(LanguageStrings.MENU_RESEARCH));
        manageResearch.setIcon(GameUnlocks.ABILITY_RESEARCH.getIcon());
        manageBuilding.setText(LanguageStrings.get(LanguageStrings.MENU_BUILD));
        manageBuilding.setIcon(GameUnlocks.ABILITY_BUILD.getIcon());
        manageAssimilation.setText(LanguageStrings.get(LanguageStrings.MENU_ASSIMILATION));
        manageAssimilation.setIcon(GameUnlocks.ABILITY_ASSIMILATION.getIcon());
        manageSynergy.setText(LanguageStrings.get(LanguageStrings.MENU_SYNERGY));
        manageSynergy.setIcon(GameUnlocks.ABILITY_SYNERGY.getIcon());
        manageAbilities.setText(LanguageStrings.get(LanguageStrings.MENU_ABILITIES));
        manageAbilities.setIcon(GameUnlocks.ABILITY_ABILITY.getIcon());
        manageHunts.setText(LanguageStrings.get(LanguageStrings.MENU_CRITTER_MANAGEMENT));
        manageHunts.setIcon(GameConstants.ROLE_SCOUT.getIcon());
        manageDynasty.setText(LanguageStrings.get(LanguageStrings.MENU_DYNASTY));
        manageDynasty.setIcon(GameUnlocks.ABILITY_DYNASTY.getIcon());
        manageTrade.setText(LanguageStrings.get(LanguageStrings.MENU_TRADE));
        manageTrade.setIcon(GameConstants.ICON_TRADE);
        manageDiplomacy.setText(LanguageStrings.get(LanguageStrings.MENU_DIPLOMACY));
        manageDiplomacy.setIcon(GameConstants.ROLE_DIPLOMAT.getIcon());
        manageWars.setText(LanguageStrings.get(LanguageStrings.MENU_WARS));
        manageWars.setIcon(GameConstants.ICON_STAT_MILITARY_POWER);
        openSettings.setText(LanguageStrings.get(LanguageStrings.UI_SETTINGS));
        showHelp.setText(LanguageStrings.get(LanguageStrings.MENU_HELP));
        showTutorial.setText(LanguageStrings.get(LanguageStrings.UI_TUTORIAL));
        showAudit.setText(LanguageStrings.get(LanguageStrings.UI_AUDIT));
        quitToMenu.setText(LanguageStrings.get(LanguageStrings.UI_BACK_TO_MENU));
        if (colonyMenu != null) {
            colonyMenu.setText(LanguageStrings.get(LanguageStrings.MENU_GROUP_COLONY));
        }
        if (dynastyMenu != null) {
            dynastyMenu.setText(LanguageStrings.get(LanguageStrings.MENU_GROUP_DYNASTY));
        }
        refreshMenuBadges();
    }

    @Override
    public void refreshTheme() {
        super.refreshTheme();
        AssetStyles.styleButton(menuButton);
        defaultMenuButtonBorder = menuButton.getBorder();
        gameMenu.setBackground(AssetStyles.BACKGROUND_COLOR);
        gameMenu.setForeground(AssetStyles.FONT_COLOR);
        for (Component component : gameMenu.getComponents()) {
            styleMenuComponent(component);
        }
        refreshMenuBadges();
    }

    private void styleMenuComponent(Component component) {
        if (component instanceof JMenu menu) {
            menu.setBackground(AssetStyles.BACKGROUND_COLOR);
            menu.setForeground(AssetStyles.FONT_COLOR);
            for (Component child : menu.getMenuComponents()) {
                styleMenuComponent(child);
            }
        } else if (component instanceof JMenuItem menuItem) {
            AssetStyles.styleMenuItem(menuItem);
        }
    }

    private JMenu createSubmenu(String titleKey) {
        JMenu menu = new JMenu(LanguageStrings.get(titleKey));
        menu.setBackground(AssetStyles.BACKGROUND_COLOR);
        menu.setForeground(AssetStyles.FONT_COLOR);
        return menu;
    }

    private void refreshSubmenuVisibility(JMenu submenu) {
        if (submenu == null) {
            return;
        }
        boolean anyVisible = false;
        for (Component child : submenu.getMenuComponents()) {
            if (child.isVisible()) {
                anyVisible = true;
                break;
            }
        }
        submenu.setVisible(anyVisible);
    }
    
    private void updatePlayPauseButton() {
        Engine engine = frame.getEngine();
        if (engine != null) {
            setPlayPauseButtonText(engine.isPaused());
        }
    }

    private void applySpeedLevel() {
        Engine eng = frame.getEngine();
        if (eng == null) return;

        setPlayPauseButtonText(eng.isPaused());
        updateTickLabel(eng);
        if (frame.getGamePanel() != null) frame.getGamePanel().updateStatusIndicator(eng.isPaused());
    }

    public void stepSpeedFromInput(int direction) {
        changeSpeed(direction);
    }

    public void togglePauseFromInput() {
        Engine engine = frame.getEngine();
        if (engine == null || frame.getGamePanel() == null || !frame.getGamePanel().isEngineStarted()) {
            return;
        }
        engine.togglePause();
        frame.getGamePanel().onGameSpeedChanged();
        setPlayPauseButtonText(engine.isPaused());
        updateTickLabel(engine);
        frame.getGamePanel().updateStatusIndicator(engine.isPaused());
    }

    private void changeSpeed(int direction) {
        Engine eng = frame.getEngine();
        if (eng == null || frame.getGamePanel() == null || !frame.getGamePanel().isEngineStarted()) {
            return;
        }
        eng.adjustSpeedStep(direction);
        frame.getGamePanel().onGameSpeedChanged();
        applySpeedLevel();
    }

    private void initListeners() {
        speedDownButton.addActionListener(e -> changeSpeed(-1));

        speedUpButton.addActionListener(e -> changeSpeed(1));

        playPauseButton.addActionListener(e -> togglePauseFromInput());

        backToGame.addActionListener(e -> gameMenu.setVisible(false));
        toggleView.addActionListener(e -> toggleViewCallback.run());
        showMap.addActionListener(e -> showMapDialogCallback.run()); 
        showStats.addActionListener(e -> showStatsDialogCallback.run());
        manageRoles.addActionListener(e -> showRoleManagementDialogCallback.showDialog(0));
        manageHatchRates.addActionListener(e -> showHatchRateDialogCallback.run());
        
        manageResearch.addActionListener(e -> showResearchDialogCallback.run());
        manageResearch.setVisible(false); 
        
        manageBuilding.addActionListener(e -> showBuildDialogCallback.run());
        manageBuilding.setVisible(false);

        manageAssimilation.addActionListener(e -> showAssimilationDialogCallback.run());
        manageAssimilation.setVisible(false);

        manageSynergy.addActionListener(e -> showSynergyDialogCallback.run());
        manageSynergy.setVisible(false);

        manageAbilities.addActionListener(e -> showAbilitiesDialogCallback.run());
        manageAbilities.setVisible(false);

        manageHunts.addActionListener(e -> showHuntsDialogCallback.run());
        manageHunts.setVisible(false);

        manageDynasty.addActionListener(e -> showDynastyDialogCallback.run());
        manageDynasty.setVisible(false);

        manageTrade.addActionListener(e -> showTradeDialogCallback.run());
        manageTrade.setVisible(false);

        manageDiplomacy.addActionListener(e -> showDiplomacyDialogCallback.run());
        manageDiplomacy.setVisible(false);

        manageWars.addActionListener(e -> showWarDialogCallback.run());
        manageWars.setVisible(false);
        
        openSettings.addActionListener(e -> {
            showSettingsDialogCallback.run();
        });

        showHelp.addActionListener(e -> showHelpDialogCallback.run());
        
        showTutorial.addActionListener(e -> {
            if (frame.getGamePanel() != null && frame.getGamePanel().isEngineStarted()) {
                frame.getGamePanel().startTutorialSpotlightTour();
            } else {
                HelpPanel.showTutorialDialog(frame, frame.getEngine());
            }
        });

        showAudit.addActionListener(e -> HelpPanel.showAuditDialog(frame));
        showAudit.setVisible(false);

        quitToMenu.addActionListener(e -> handleBackButtonCallback.run());
        
        gameMenu.add(backToGame);
        gameMenu.add(toggleView);
        gameMenu.add(showMap);
        gameMenu.add(showStats);

        colonyMenu = createSubmenu(LanguageStrings.MENU_GROUP_COLONY);
        colonyMenu.add(manageRoles);
        colonyMenu.add(manageHatchRates);
        colonyMenu.add(manageResearch);
        colonyMenu.add(manageBuilding);
        colonyMenu.add(manageAssimilation);
        colonyMenu.add(manageSynergy);
        colonyMenu.add(manageAbilities);
        colonyMenu.add(manageHunts);
        gameMenu.add(colonyMenu);

        dynastyMenu = createSubmenu(LanguageStrings.MENU_GROUP_DYNASTY);
        dynastyMenu.add(manageDynasty);
        dynastyMenu.add(manageTrade);
        dynastyMenu.add(manageDiplomacy);
        dynastyMenu.add(manageWars);
        gameMenu.add(dynastyMenu);

        gameMenu.add(openSettings);
        gameMenu.add(showHelp);
        gameMenu.add(showTutorial);
        gameMenu.add(showAudit);
        gameMenu.add(AssetStyles.createInternalSeparator());
        gameMenu.add(quitToMenu);
        gameMenu.setBackground(AssetStyles.BACKGROUND_COLOR);
        gameMenu.setForeground(AssetStyles.FONT_COLOR);
        for (Component component : gameMenu.getComponents()) {
            styleMenuComponent(component);
        }

        menuButton.addActionListener(e -> {
            gameMenu.show(menuButton, 0, -gameMenu.getPreferredSize().height);
        });
    }

    private void initKeyBindings() {
        InputMap inputMap = this.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap actionMap = this.getActionMap();

        EdgeTriggeredKeyBindings.bind(inputMap, actionMap, KeyEvent.VK_Z, "toggleView", toggleViewCallback);
        EdgeTriggeredKeyBindings.bind(inputMap, actionMap, KeyEvent.VK_ESCAPE, "openMenu", () -> {
            if (frame.getGamePanel() != null && frame.getGamePanel().handleEscapeKey()) {
                return;
            }
            Engine engine = frame.getEngine();
            if (engine != null && engine.isEscapeKeyGameActions()) {
                toggleGameMenu();
            }
        });

        addRoleKeyBinding(inputMap, actionMap, "openRoles1", KeyEvent.VK_Q, 0);
        addRoleKeyBinding(inputMap, actionMap, "openRoles2", KeyEvent.VK_W, 1);
        addRoleKeyBinding(inputMap, actionMap, "openRoles3", KeyEvent.VK_E, 2);
        addRoleKeyBinding(inputMap, actionMap, "openRoles4", KeyEvent.VK_R, 3);
        addRoleKeyBinding(inputMap, actionMap, "openRoles5", KeyEvent.VK_T, 4);

        EdgeTriggeredKeyBindings.bind(inputMap, actionMap, KeyEvent.VK_P, "openHatchRates",
                showHatchRateDialogCallback);
        EdgeTriggeredKeyBindings.bind(inputMap, actionMap, KeyEvent.VK_Y, "openResearch", () -> {
            if (manageResearch.isVisible()) {
                showResearchDialogCallback.run();
            }
        });
        EdgeTriggeredKeyBindings.bind(inputMap, actionMap, KeyEvent.VK_U, "openBuilding", () -> {
            if (manageBuilding.isVisible()) {
                showBuildDialogCallback.run();
            }
        });
        EdgeTriggeredKeyBindings.bind(inputMap, actionMap, KeyEvent.VK_I, "openAssimilation", () -> {
            if (manageAssimilation.isVisible()) {
                showAssimilationDialogCallback.run();
            }
        });
        EdgeTriggeredKeyBindings.bind(inputMap, actionMap, KeyEvent.VK_O, "openSynergy", () -> {
            if (manageSynergy.isVisible()) {
                showSynergyDialogCallback.run();
            }
        });
        EdgeTriggeredKeyBindings.bind(inputMap, actionMap, KeyEvent.VK_M, "openMap", showMapDialogCallback);
        EdgeTriggeredKeyBindings.bind(inputMap, actionMap, KeyEvent.VK_X, "openStats", showStatsDialogCallback);
        EdgeTriggeredKeyBindings.bind(inputMap, actionMap, KeyEvent.VK_C, "openAbilities", () -> {
            if (manageAbilities.isVisible()) {
                showAbilitiesDialogCallback.run();
            }
        });
        EdgeTriggeredKeyBindings.bind(inputMap, actionMap, KeyEvent.VK_H, "openHunts", () -> {
            if (huntsUnlockedCheck != null && huntsUnlockedCheck.getAsBoolean()) {
                showHuntsDialogCallback.run();
            }
        });
        EdgeTriggeredKeyBindings.bind(inputMap, actionMap, KeyEvent.VK_A, "openDynasty", () -> {
            if (manageDynasty.isVisible()) {
                showDynastyDialogCallback.run();
            }
        });
        EdgeTriggeredKeyBindings.bind(inputMap, actionMap, KeyEvent.VK_S, "openTrade", () -> {
            if (manageTrade.isVisible()) {
                showTradeDialogCallback.run();
            }
        });
        EdgeTriggeredKeyBindings.bind(inputMap, actionMap, KeyEvent.VK_D, "openDiplomacy", () -> {
            if (manageDynasty.isVisible()) {
                showDiplomacyDialogCallback.run();
            }
        });
        EdgeTriggeredKeyBindings.bind(inputMap, actionMap, KeyEvent.VK_F, "openWars", () -> {
            if ((dynastyDialogOpenCheck != null && dynastyDialogOpenCheck.getAsBoolean())
                    || manageWars.isVisible()) {
                showWarDialogCallback.run();
            }
        });
        EdgeTriggeredKeyBindings.bind(inputMap, actionMap, KeyEvent.VK_G, "openHelp", showHelpDialogCallback);
    }

    private void addRoleKeyBinding(InputMap im, ActionMap am, String name, int key, int tab) {
        EdgeTriggeredKeyBindings.bind(im, am, key, name,
                () -> showRoleManagementDialogCallback.showDialog(tab));
    }

    public void toggleGameMenu() {
        if (gameMenu.isVisible()) {
            gameMenu.setVisible(false);
        } else {
            menuButton.doClick();
        }
    }

    public void updateTickLabel(Engine eng) {
        if (eng == null) {
            tickLabel.setIcon(null);
            tickLabel.setToolTipText(null);
            return;
        }
        if (eng.isPaused()) {
            tickLabel.setIcon(GameConstants.ICON_SPEED_ZERO);
            tickLabel.setToolTipText(LanguageStrings.get(LanguageStrings.UI_CONTROL_PAUSED_TT));
            return;
        }
        GameSpeed speed = eng.getSpeed();
        if (speed != null && speed.getIcon() != null) {
            tickLabel.setIcon(speed.getIcon());
            tickLabel.setToolTipText(LanguageStrings.format(
                    LanguageStrings.UI_CONTROL_SPEED_TT, speed.getName(), speed.getDelayMs()));
        } else {
            tickLabel.setIcon(null);
            tickLabel.setToolTipText(eng.getSpeedLabel());
        }
    }
    
    public void setPlayPauseButtonText(boolean isPaused) {
        playPauseButton.setIcon(isPaused ? GameConstants.ICON_SPEED_PLAY : GameConstants.ICON_SPEED_PAUSE);
        playPauseButton.setText("");
        playPauseButton.setToolTipText(LanguageStrings.get(
                isPaused ? LanguageStrings.UI_CONTROL_PLAY_TT : LanguageStrings.UI_CONTROL_PAUSE_TT));
    }

    private static void configureIconControlButton(JButton button, ImageIcon icon) {
        AssetStyles.styleIconButton(button);
        button.setIcon(icon);
        button.setText("");
        button.setHorizontalAlignment(SwingConstants.CENTER);
        button.setVerticalAlignment(SwingConstants.CENTER);
        button.setHorizontalTextPosition(SwingConstants.CENTER);
        button.setVerticalTextPosition(SwingConstants.CENTER);
        button.setPreferredSize(SPEED_ICON_SLOT_SIZE);
        button.setMinimumSize(SPEED_ICON_SLOT_SIZE);
        button.setMaximumSize(SPEED_ICON_SLOT_SIZE);
    }

    public void updateResearchMenu(boolean visible) {
        if (manageResearch != null) {
            manageResearch.setVisible(visible);
        }
        refreshSubmenuVisibility(colonyMenu);
    }
    
    public void updateBuildMenu(boolean visible) {
        if (manageBuilding != null) {
            manageBuilding.setVisible(visible);
        }
        refreshSubmenuVisibility(colonyMenu);
    }

    public void updateAssimilationMenu(boolean visible) {
        if (manageAssimilation != null) {
            manageAssimilation.setVisible(visible);
        }
        refreshSubmenuVisibility(colonyMenu);
    }

    public void updateSynergyMenu(boolean visible) {
        if (manageSynergy != null) {
            manageSynergy.setVisible(visible);
        }
        refreshSubmenuVisibility(colonyMenu);
    }
    
    public void updateAbilitiesMenu(boolean visible) {
        if (manageAbilities != null) {
            manageAbilities.setVisible(visible);
        }
        refreshSubmenuVisibility(colonyMenu);
    }

    public void updateHuntsMenu(boolean visible) {
        if (manageHunts != null) {
            manageHunts.setVisible(visible);
        }
        refreshSubmenuVisibility(colonyMenu);
    }

    public void updateDynastyMenu(boolean visible) {
        if (manageDynasty != null) {
            manageDynasty.setVisible(visible);
        }
        if (manageDiplomacy != null) {
            manageDiplomacy.setVisible(visible);
        }
        refreshSubmenuVisibility(dynastyMenu);
    }

    public void updateTradeMenu(boolean visible) {
        if (manageTrade != null) {
            manageTrade.setVisible(visible);
        }
        refreshSubmenuVisibility(dynastyMenu);
    }

    public void updateWarsMenu(boolean visible) {
        if (manageWars != null) {
            manageWars.setVisible(visible);
        }
        refreshSubmenuVisibility(dynastyMenu);
    }

    public void updateAuditMenu(boolean visible) {
        if (showAudit != null) {
            showAudit.setVisible(visible);
        }
    }

    public JButton getMenuButton() {
        return menuButton;
    }

    public void markActionNew(ActionTarget target) {
        if (target == null || target == ActionTarget.NONE) {
            return;
        }
        if (newActionTargets.add(target)) {
            refreshMenuBadges();
        }
    }

    public void clearActionNew(ActionTarget target) {
        if (target == null || target == ActionTarget.NONE) {
            return;
        }
        boolean changed = newActionTargets.remove(target);
        if (isRoleTarget(target)) {
            changed |= newActionTargets.removeIf(ControlPanel::isRoleTarget);
        }
        if (changed) {
            refreshMenuBadges();
        }
    }

    public void clearAllNewBadges() {
        if (!newActionTargets.isEmpty()) {
            newActionTargets.clear();
            refreshMenuBadges();
        }
    }

    private static boolean isRoleTarget(ActionTarget target) {
        return target == ActionTarget.ROLES_WORKER
                || target == ActionTarget.ROLES_SOLDIER
                || target == ActionTarget.ROLES_MAJOR
                || target == ActionTarget.ROLES_PRINCESS
                || target == ActionTarget.ROLES_QUEEN;
    }

    private void refreshMenuBadges() {
        String badge = " [" + LanguageStrings.get(LanguageStrings.SPOTLIGHT_NEW_BADGE) + "]";
        boolean rolesNew = newActionTargets.stream().anyMatch(ControlPanel::isRoleTarget);
        applyBadge(showMap, LanguageStrings.MENU_WORLD_MAP, newActionTargets.contains(ActionTarget.WORLD_MAP), badge);
        applyBadge(manageRoles, LanguageStrings.MENU_ROLES, rolesNew, badge);
        applyBadge(manageHatchRates, LanguageStrings.MENU_HATCH_RATES, newActionTargets.contains(ActionTarget.HATCH_RATES), badge);
        applyBadge(manageResearch, LanguageStrings.MENU_RESEARCH, newActionTargets.contains(ActionTarget.RESEARCH), badge);
        applyBadge(manageBuilding, LanguageStrings.MENU_BUILD, newActionTargets.contains(ActionTarget.BUILD), badge);
        applyBadge(manageAssimilation, LanguageStrings.MENU_ASSIMILATION, newActionTargets.contains(ActionTarget.ASSIMILATION), badge);
        applyBadge(manageSynergy, LanguageStrings.MENU_SYNERGY, newActionTargets.contains(ActionTarget.SYNERGY), badge);
        applyBadge(manageAbilities, LanguageStrings.MENU_ABILITIES, newActionTargets.contains(ActionTarget.ABILITIES), badge);
        applyBadge(manageHunts, LanguageStrings.MENU_CRITTER_MANAGEMENT, newActionTargets.contains(ActionTarget.HUNTS), badge);
        applyBadge(manageDynasty, LanguageStrings.MENU_DYNASTY, newActionTargets.contains(ActionTarget.DYNASTY), badge);
        applyBadge(manageTrade, LanguageStrings.MENU_TRADE, newActionTargets.contains(ActionTarget.TRADE), badge);
        applyBadge(manageDiplomacy, LanguageStrings.MENU_DIPLOMACY, newActionTargets.contains(ActionTarget.DIPLOMACY), badge);
        applyBadge(manageWars, LanguageStrings.MENU_WARS, newActionTargets.contains(ActionTarget.WARS), badge);

        boolean colonyNew = rolesNew
                || newActionTargets.contains(ActionTarget.HATCH_RATES)
                || newActionTargets.contains(ActionTarget.RESEARCH)
                || newActionTargets.contains(ActionTarget.BUILD)
                || newActionTargets.contains(ActionTarget.ASSIMILATION)
                || newActionTargets.contains(ActionTarget.SYNERGY)
                || newActionTargets.contains(ActionTarget.ABILITIES)
                || newActionTargets.contains(ActionTarget.HUNTS);
        boolean dynastyNew = newActionTargets.contains(ActionTarget.DYNASTY)
                || newActionTargets.contains(ActionTarget.TRADE)
                || newActionTargets.contains(ActionTarget.DIPLOMACY)
                || newActionTargets.contains(ActionTarget.WARS);

        applyBadge(colonyMenu, LanguageStrings.MENU_GROUP_COLONY, colonyNew, badge);
        applyBadge(dynastyMenu, LanguageStrings.MENU_GROUP_DYNASTY, dynastyNew, badge);

        if (newActionTargets.isEmpty()) {
            menuButton.setText(LanguageStrings.get(LanguageStrings.UI_MENU));
            if (defaultMenuButtonBorder != null) {
                menuButton.setBorder(defaultMenuButtonBorder);
            }
        } else {
            menuButton.setText(LanguageStrings.get(LanguageStrings.UI_MENU) + badge);
            javax.swing.border.Border inner = defaultMenuButtonBorder != null
                    ? defaultMenuButtonBorder
                    : new javax.swing.border.EmptyBorder(4, 8, 4, 8);
            menuButton.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(AssetStyles.SPOTLIGHT_RING_COLOR, 2),
                    inner));
        }
    }

    private static void applyBadge(JMenuItem item, String key, boolean isNew, String badge) {
        if (item == null) {
            return;
        }
        String base = LanguageStrings.get(key);
        item.setText(isNew ? base + badge : base);
    }
}
