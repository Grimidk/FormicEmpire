package com.grimidk.formicempire.classes.interfaces;

import com.grimidk.formicempire.classes.constants.critter.ant.AntRole;
import com.grimidk.formicempire.classes.constants.critter.ant.AntClass;
import com.grimidk.formicempire.classes.entities.services.shared.SandboxCheatService;
import com.grimidk.formicempire.classes.infrasctructure.Engine;
import com.grimidk.formicempire.classes.infrasctructure.i18n.LanguageStrings;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameNumbers;
import com.grimidk.formicempire.classes.interfaces.game.dialogs.MultiMapGalleryDialog;
import com.grimidk.formicempire.classes.interfaces.game.dialogs.ZeroDialog;
import com.grimidk.formicempire.classes.interfaces.ui.AssetStyles;
import com.grimidk.formicempire.classes.interfaces.ui.util.InWindowDialog;
import com.grimidk.formicempire.classes.interfaces.ui.util.UiOptionPane;

import javax.swing.*;
import javax.swing.event.AncestorEvent;
import javax.swing.event.AncestorListener;
import java.awt.*;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class SettingsPanel extends JPanel {
    private static final String SECTION_GENERAL = "general";
    private static final String SECTION_VIDEO = "video";
    private static final String SECTION_AUDIO = "audio";
    private static final String SECTION_ROLES = "roles";
    private static final String SECTION_SANDBOX = "sandbox";
    private static final String SECTION_CHEATS = "cheats";
    private static final String[] WINDOW_SIZE_PRESETS = {
            "1000x700", "1280x720", "1366x768", "1440x900", "1600x900", "1920x1080", "2560x1440"
    };

    private final MainFrame frame;
    private final Engine engine;
    private final boolean inDialog;

    private final CardLayout sectionLayout = new CardLayout();
    private final JPanel sectionCards = new JPanel(sectionLayout);
    private final JPanel sectionTabs = new JPanel();
    private JButton generalTabButton;
    private JButton videoTabButton;
    private JButton audioTabButton;
    private JButton rolesTabButton;
    private JButton sandboxTabButton;
    private JButton cheatsTabButton;
    private String selectedSection = SECTION_GENERAL;
    
    // --- General Tab ---
    private JComboBox<LanguageOption> languageCombo;
    private JComboBox<AutosaveOption> autosaveCombo;
    private JCheckBox arachnophobiaCheck;
    private JCheckBox pauseFocusCheck;
    private JCheckBox confirmQuitCheck;
    private JCheckBox escapeKeyGameActionsCheck;
    private JCheckBox showTooltipsCheck;
    private JCheckBox disablePopupsCheck;
    private JCheckBox skipTutorialsCheck;
    private JCheckBox fuzzParasiteAntsCheck;
    private JCheckBox autoSaveGeneratedMapsCheck;
    private JCheckBox overworldAutoRecenterCheck;

    // --- Sandbox Tab ---
    private JCheckBox turboCheck;
    private JCheckBox showAuditMenuCheck;
    private JCheckBox showFpsCounterCheck;
    private JCheckBox freeAbilitiesCheck;
    private JCheckBox infiniteResearchCheck;
    private JCheckBox instantBuildingsCheck;
    private JCheckBox assimilateAllCheck;
    private JCheckBox mapEditorEnabledCheck;
    private JCheckBox easyConqueringCheck;
    private JCheckBox instantIntegrationCheck;
    private JCheckBox cheatFogOfWarCheck;
    private JCheckBox cheatRandomDisasterCheck;
    private JCheckBox cheatRandomWarCheck;
    private JCheckBox cheatRandomWeatherCheck;
    private JCheckBox cheatRevealGlossaryCheck;
    private JCheckBox animateWorldGenCheck;
    private JCheckBox allowNonOmniAssimilationCheck;
    
    // --- Video Tab ---
    private JComboBox<String> sizeCombo;
    private JCheckBox fullScreenCheck;
    private JCheckBox borderlessCheck;
    private JCheckBox daylightColorOverlayCheck;
    private JCheckBox weatherColorOverlayCheck;
    private JCheckBox darkModeCheck;
    private JComboBox<FrameRateOption> frameRateCombo;

    // --- Audio Tab ---
    private JSlider masterVolSlider;
    private JSlider musicVolSlider;
    private JSlider sfxVolSlider;
    
    private JLabel langLabel, autoLabel, arachLabel, pauseFocusLabel, confirmQuitLabel, escapeKeyGameActionsLabel, tooltipsLabel, disablePopupsLabel, skipTutorialsLabel, overworldAutoRecenterLabel, fuzzParasiteAntsLabel, autoSaveGeneratedMapsLabel;
    private JLabel sandboxNoteLabel, turboLabel, showAuditMenuLabel, showFpsCounterLabel, freeAbilitiesLabel, infiniteResearchLabel, instantBuildingsLabel, assimilateAllLabel, allowNonOmniAssimilationLabel, mapEditorEnabledLabel, easyConqueringLabel, instantIntegrationLabel, cheatFogOfWarLabel, cheatRandomDisasterLabel, cheatRandomWarLabel, cheatRandomWeatherLabel, cheatRevealGlossaryLabel, animateWorldGenLabel;
    private JLabel sizeLabel, fsLabel, borderlessLabel, daylightColorOverlayLabel, weatherColorOverlayLabel, darkModeLabel, frameRateLabel;
    private JLabel masterLabel, musicLabel, sfxLabel;
    private JLabel defaultRoleWorkerLabel, defaultRoleSoldierLabel, defaultRoleMajorLabel, defaultRolePrincessLabel, defaultRoleQueenLabel;
    private JComboBox<AntRole> defaultRoleWorkerCombo, defaultRoleSoldierCombo, defaultRoleMajorCombo, defaultRolePrincessCombo, defaultRoleQueenCombo;
    
    private JButton saveButton;
    private JButton backButton;
    private JButton resetGeneralButton;
    private JButton resetVideoButton;
    private JButton resetAudioButton;
    private JButton resetRolesButton;
    private JButton resetSandboxButton;
    private JButton resetGlossaryButton;
    private JButton resetCheatsButton;
    private JButton resetMapButton;
    private boolean loadedFullScreen;
    private boolean loadedBorderless;
    private String loadedScreenSize;

    private static class AutosaveOption {
        String label;
        int value;
        public AutosaveOption(String label, int value) {
            this.label = label;
            this.value = value;
        }
        @Override
        public String toString() { return label; }
    }

    private static class FrameRateOption {
        String label;
        int hz;
        public FrameRateOption(String label, int hz) {
            this.label = label;
            this.hz = hz;
        }
        @Override
        public String toString() { return label; }
    }
    
    private static class LanguageOption {
        String code;
        String name;
        public LanguageOption(String code, String name) {
            this.code = code;
            this.name = name;
        }
        @Override
        public String toString() { return name; }
    }

    public SettingsPanel(MainFrame frame) {
        this(frame, false);
    }

    public SettingsPanel(MainFrame frame, boolean isInDialog) {
        this.frame = frame;
        this.engine = frame.getEngine();
        this.inDialog = isInDialog;
        setLayout(new BorderLayout());
        setBackground(AssetStyles.BACKGROUND_COLOR);

        sectionTabs.setLayout(new java.awt.GridLayout(1, 6, -1, 0));
        sectionTabs.setBackground(AssetStyles.BACKGROUND_DARK);
        sectionCards.setBackground(AssetStyles.BACKGROUND_COLOR);

        initUI();

        generalTabButton = createSectionTab(SECTION_GENERAL);
        videoTabButton = createSectionTab(SECTION_VIDEO);
        audioTabButton = createSectionTab(SECTION_AUDIO);
        rolesTabButton = createSectionTab(SECTION_ROLES);
        sandboxTabButton = createSectionTab(SECTION_SANDBOX);
        cheatsTabButton = createSectionTab(SECTION_CHEATS);
        sectionTabs.add(generalTabButton);
        sectionTabs.add(videoTabButton);
        sectionTabs.add(audioTabButton);
        sectionTabs.add(rolesTabButton);
        sectionTabs.add(sandboxTabButton);
        sectionTabs.add(cheatsTabButton);

        JPanel body = new JPanel(new BorderLayout());
        body.setBackground(AssetStyles.BACKGROUND_COLOR);
        body.add(sectionTabs, BorderLayout.NORTH);
        body.add(sectionCards, BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);

        showSection(SECTION_GENERAL);
        
        JPanel southPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        southPanel.setBackground(AssetStyles.BACKGROUND_COLOR);
        
        saveButton = new JButton();
        styleButton(saveButton);
        saveButton.addActionListener(e -> saveSettings());
        setupNavigation(saveButton);

        backButton = new JButton();
        styleButton(backButton);
        backButton.addActionListener(e -> {
            if (isInDialog) {
                InWindowDialog host = InWindowDialog.findAncestor(this);
                if (host != null) {
                    host.dispose();
                }
            } else {
                this.frame.showCard(this.frame.getMenuReturnCard());
            }
        });
        setupNavigation(backButton);
        
        southPanel.add(saveButton);
        southPanel.add(backButton);
        add(southPanel, BorderLayout.SOUTH);
        
        refreshTranslations();

        addAncestorListener(new AncestorListener() {
            @Override
            public void ancestorAdded(AncestorEvent event) {
                backButton.requestFocusInWindow();
            }
            @Override
            public void ancestorRemoved(AncestorEvent event) {}
            @Override
            public void ancestorMoved(AncestorEvent event) {}
        });
    }
    
    private void initUI() {
        sectionCards.removeAll();

        sectionCards.add(createGeneralTab(), SECTION_GENERAL);
        sectionCards.add(createVideoTab(), SECTION_VIDEO);
        sectionCards.add(createAudioTab(), SECTION_AUDIO);
        sectionCards.add(createRolesTab(), SECTION_ROLES);
        sectionCards.add(createSandboxTab(), SECTION_SANDBOX);
        sectionCards.add(createCheatsTab(), SECTION_CHEATS);
    }

    private JButton createSectionTab(String sectionId) {
        JButton button = new JButton();
        AssetStyles.styleSectionTabButton(button);
        button.addActionListener(e -> showSection(sectionId));
        setupNavigation(button);
        return button;
    }

    private void showSection(String sectionId) {
        selectedSection = sectionId;
        sectionLayout.show(sectionCards, sectionId);
        styleSectionTab(generalTabButton, SECTION_GENERAL.equals(sectionId));
        styleSectionTab(videoTabButton, SECTION_VIDEO.equals(sectionId));
        styleSectionTab(audioTabButton, SECTION_AUDIO.equals(sectionId));
        styleSectionTab(rolesTabButton, SECTION_ROLES.equals(sectionId));
        styleSectionTab(sandboxTabButton, SECTION_SANDBOX.equals(sectionId));
        styleSectionTab(cheatsTabButton, SECTION_CHEATS.equals(sectionId));
    }

    private void styleSectionTab(JButton button, boolean selected) {
        AssetStyles.applyTabSelection(button, selected);
    }
    
    private JPanel createGeneralTab() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(AssetStyles.BACKGROUND_COLOR);
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(5, 15, 5, 15);
        c.anchor = GridBagConstraints.WEST;

        // Language
        c.gridy = 0; c.gridx = 0; 
        langLabel = new JLabel();
        langLabel.setFont(AssetStyles.FONT_NORMAL);
        langLabel.setForeground(AssetStyles.FONT_COLOR);
        panel.add(langLabel, c);
        
        List<String> codes = LanguageStrings.getAvailableLanguageCodes();
        LanguageOption[] options = new LanguageOption[codes.size()];
        for (int i = 0; i < codes.size(); i++) {
            options[i] = new LanguageOption(codes.get(i), LanguageStrings.getLanguageName(codes.get(i)));
        }
        languageCombo = new JComboBox<>(options);
        styleComboBox(languageCombo);
        c.gridx = 1; panel.add(languageCombo, c);

        // Autosave Frequency
        c.gridy = 1; c.gridx = 0; 
        autoLabel = new JLabel();
        autoLabel.setFont(AssetStyles.FONT_NORMAL);
        autoLabel.setForeground(AssetStyles.FONT_COLOR);
        panel.add(autoLabel, c);
        
        autosaveCombo = new JComboBox<>();
        styleComboBox(autosaveCombo);
        c.gridx = 1; panel.add(autosaveCombo, c);
        
        // Arachnophobia
        c.gridy = 2; c.gridx = 0;
        arachLabel = new JLabel();
        arachLabel.setFont(AssetStyles.FONT_NORMAL);
        arachLabel.setForeground(AssetStyles.FONT_COLOR);
        panel.add(arachLabel, c);
        
        arachnophobiaCheck = new JCheckBox();
        styleCheckBox(arachnophobiaCheck);
        c.gridx = 1; panel.add(arachnophobiaCheck, c);
        
        // Pause on Focus Loss
        c.gridy = 3; c.gridx = 0;
        pauseFocusLabel = new JLabel();
        pauseFocusLabel.setFont(AssetStyles.FONT_NORMAL);
        pauseFocusLabel.setForeground(AssetStyles.FONT_COLOR);
        panel.add(pauseFocusLabel, c);
        
        pauseFocusCheck = new JCheckBox();
        styleCheckBox(pauseFocusCheck);
        c.gridx = 1; panel.add(pauseFocusCheck, c);
        
        // Confirm on Quit
        c.gridy = 4; c.gridx = 0;
        confirmQuitLabel = new JLabel();
        confirmQuitLabel.setFont(AssetStyles.FONT_NORMAL);
        confirmQuitLabel.setForeground(AssetStyles.FONT_COLOR);
        panel.add(confirmQuitLabel, c);
        
        confirmQuitCheck = new JCheckBox();
        styleCheckBox(confirmQuitCheck);
        c.gridx = 1; panel.add(confirmQuitCheck, c);

        // Escape key: close dialogs / open menu
        c.gridy = 5; c.gridx = 0;
        escapeKeyGameActionsLabel = new JLabel();
        escapeKeyGameActionsLabel.setFont(AssetStyles.FONT_NORMAL);
        escapeKeyGameActionsLabel.setForeground(AssetStyles.FONT_COLOR);
        panel.add(escapeKeyGameActionsLabel, c);

        escapeKeyGameActionsCheck = new JCheckBox();
        styleCheckBox(escapeKeyGameActionsCheck);
        c.gridx = 1; panel.add(escapeKeyGameActionsCheck, c);
        
        // Show Tooltips
        c.gridy = 6; c.gridx = 0;
        tooltipsLabel = new JLabel();
        tooltipsLabel.setFont(AssetStyles.FONT_NORMAL);
        tooltipsLabel.setForeground(AssetStyles.FONT_COLOR);
        panel.add(tooltipsLabel, c);
        
        showTooltipsCheck = new JCheckBox();
        styleCheckBox(showTooltipsCheck);
        c.gridx = 1; panel.add(showTooltipsCheck, c);

        // Disable popups
        c.gridy = 7; c.gridx = 0;
        disablePopupsLabel = new JLabel();
        disablePopupsLabel.setFont(AssetStyles.FONT_NORMAL);
        disablePopupsLabel.setForeground(AssetStyles.FONT_COLOR);
        panel.add(disablePopupsLabel, c);

        disablePopupsCheck = new JCheckBox();
        styleCheckBox(disablePopupsCheck);
        c.gridx = 1; panel.add(disablePopupsCheck, c);
        
        // Overworld auto-recenter
        c.gridy = 8; c.gridx = 0;
        overworldAutoRecenterLabel = new JLabel();
        overworldAutoRecenterLabel.setFont(AssetStyles.FONT_NORMAL);
        overworldAutoRecenterLabel.setForeground(AssetStyles.FONT_COLOR);
        panel.add(overworldAutoRecenterLabel, c);

        overworldAutoRecenterCheck = new JCheckBox();
        styleCheckBox(overworldAutoRecenterCheck);
        c.gridx = 1; panel.add(overworldAutoRecenterCheck, c);

        // Fuzz parasite ants
        c.gridy = 9; c.gridx = 0;
        fuzzParasiteAntsLabel = new JLabel();
        fuzzParasiteAntsLabel.setFont(AssetStyles.FONT_NORMAL);
        fuzzParasiteAntsLabel.setForeground(AssetStyles.FONT_COLOR);
        panel.add(fuzzParasiteAntsLabel, c);
        
        fuzzParasiteAntsCheck = new JCheckBox();
        styleCheckBox(fuzzParasiteAntsCheck);
        c.gridx = 1; panel.add(fuzzParasiteAntsCheck, c);

        c.gridy = 10; c.gridx = 0;
        autoSaveGeneratedMapsLabel = new JLabel();
        autoSaveGeneratedMapsLabel.setFont(AssetStyles.FONT_NORMAL);
        autoSaveGeneratedMapsLabel.setForeground(AssetStyles.FONT_COLOR);
        panel.add(autoSaveGeneratedMapsLabel, c);

        autoSaveGeneratedMapsCheck = new JCheckBox();
        styleCheckBox(autoSaveGeneratedMapsCheck);
        c.gridx = 1; panel.add(autoSaveGeneratedMapsCheck, c);

        c.gridy = 11;
        c.gridx = 0;
        c.gridwidth = 2;
        c.anchor = GridBagConstraints.EAST;
        c.insets = new Insets(16, 15, 5, 15);
        resetGeneralButton = new JButton();
        styleButton(resetGeneralButton);
        resetGeneralButton.addActionListener(e -> resetGeneralTabToDefaults());
        setupNavigation(resetGeneralButton);
        panel.add(resetGeneralButton, c);
        
        return panel;
    }

    private JPanel createSandboxTab() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(AssetStyles.BACKGROUND_COLOR);
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(5, 15, 5, 15);
        c.anchor = GridBagConstraints.WEST;

        c.gridy = 0;
        c.gridx = 0;
        turboLabel = new JLabel();
        turboLabel.setFont(AssetStyles.FONT_NORMAL);
        turboLabel.setForeground(AssetStyles.FONT_COLOR);
        panel.add(turboLabel, c);

        turboCheck = new JCheckBox();
        styleCheckBox(turboCheck);
        c.gridx = 1;
        panel.add(turboCheck, c);

        c.gridy = 1;
        c.gridx = 0;
        showAuditMenuLabel = new JLabel();
        showAuditMenuLabel.setFont(AssetStyles.FONT_NORMAL);
        showAuditMenuLabel.setForeground(AssetStyles.FONT_COLOR);
        panel.add(showAuditMenuLabel, c);

        showAuditMenuCheck = new JCheckBox();
        styleCheckBox(showAuditMenuCheck);
        c.gridx = 1;
        panel.add(showAuditMenuCheck, c);

        c.gridy = 2;
        c.gridx = 0;
        showFpsCounterLabel = new JLabel();
        showFpsCounterLabel.setFont(AssetStyles.FONT_NORMAL);
        showFpsCounterLabel.setForeground(AssetStyles.FONT_COLOR);
        panel.add(showFpsCounterLabel, c);

        showFpsCounterCheck = new JCheckBox();
        styleCheckBox(showFpsCounterCheck);
        c.gridx = 1;
        panel.add(showFpsCounterCheck, c);

        c.gridy = 3;
        c.gridx = 0;
        mapEditorEnabledLabel = new JLabel();
        mapEditorEnabledLabel.setFont(AssetStyles.FONT_NORMAL);
        mapEditorEnabledLabel.setForeground(AssetStyles.FONT_COLOR);
        panel.add(mapEditorEnabledLabel, c);

        mapEditorEnabledCheck = new JCheckBox();
        styleCheckBox(mapEditorEnabledCheck);
        
        resetMapButton = new JButton();
        AssetStyles.styleCompactButton(resetMapButton);
        resetMapButton.addActionListener(e -> {
            for (com.grimidk.formicempire.classes.constants.unlocks.Upgrade u : com.grimidk.formicempire.classes.infrasctructure.registries.GameUnlocks.getUpgrades()) {
                u.setGridX(u.getDefaultGridX());
                u.setGridY(u.getDefaultGridY());
            }
            if (frame.getGamePanel() != null) {
                frame.getGamePanel().refreshAllGUIData();
            }
        });

        JPanel editorPanel = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 10, 0));
        editorPanel.setOpaque(false);
        editorPanel.add(mapEditorEnabledCheck);
        editorPanel.add(resetMapButton);
        
        c.gridx = 1;
        panel.add(editorPanel, c);

        c.gridy = 4;
        c.gridx = 0;
        animateWorldGenLabel = new JLabel();
        animateWorldGenLabel.setFont(AssetStyles.FONT_NORMAL);
        animateWorldGenLabel.setForeground(AssetStyles.FONT_COLOR);
        panel.add(animateWorldGenLabel, c);

        animateWorldGenCheck = new JCheckBox();
        styleCheckBox(animateWorldGenCheck);
        c.gridx = 1;
        panel.add(animateWorldGenCheck, c);

        c.gridy = 5;
        c.gridx = 0;
        allowNonOmniAssimilationLabel = new JLabel();
        allowNonOmniAssimilationLabel.setFont(AssetStyles.FONT_NORMAL);
        allowNonOmniAssimilationLabel.setForeground(AssetStyles.FONT_COLOR);
        panel.add(allowNonOmniAssimilationLabel, c);

        allowNonOmniAssimilationCheck = new JCheckBox();
        styleCheckBox(allowNonOmniAssimilationCheck);
        c.gridx = 1;
        panel.add(allowNonOmniAssimilationCheck, c);

        c.gridy = 6;
        c.gridx = 0;
        skipTutorialsLabel = new JLabel();
        skipTutorialsLabel.setFont(AssetStyles.FONT_NORMAL);
        skipTutorialsLabel.setForeground(AssetStyles.FONT_COLOR);
        panel.add(skipTutorialsLabel, c);

        skipTutorialsCheck = new JCheckBox();
        styleCheckBox(skipTutorialsCheck);
        c.gridx = 1;
        panel.add(skipTutorialsCheck, c);

        c.gridy = 7;
        c.gridx = 0;
        c.gridwidth = 2;
        c.anchor = GridBagConstraints.EAST;
        c.insets = new Insets(16, 15, 5, 15);
        resetSandboxButton = new JButton();
        styleButton(resetSandboxButton);
        resetSandboxButton.addActionListener(e -> resetSandboxTabToDefaults());
        setupNavigation(resetSandboxButton);
        panel.add(resetSandboxButton, c);

        return panel;
    }

    private JPanel createCheatsTab() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(AssetStyles.BACKGROUND_COLOR);
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(5, 15, 5, 15);
        c.anchor = GridBagConstraints.WEST;

        c.gridy = 0;
        c.gridx = 0;
        c.gridwidth = 2;
        sandboxNoteLabel = new JLabel();
        sandboxNoteLabel.setFont(AssetStyles.FONT_NORMAL);
        sandboxNoteLabel.setForeground(AssetStyles.FONT_COLOR);
        panel.add(sandboxNoteLabel, c);

        c.gridwidth = 1;
        c.gridy = 1;
        c.gridx = 0;
        freeAbilitiesLabel = new JLabel();
        freeAbilitiesLabel.setFont(AssetStyles.FONT_NORMAL);
        freeAbilitiesLabel.setForeground(AssetStyles.FONT_COLOR);
        panel.add(freeAbilitiesLabel, c);

        freeAbilitiesCheck = new JCheckBox();
        styleCheckBox(freeAbilitiesCheck);
        c.gridx = 1;
        panel.add(freeAbilitiesCheck, c);

        c.gridy = 2;
        c.gridx = 0;
        infiniteResearchLabel = new JLabel();
        infiniteResearchLabel.setFont(AssetStyles.FONT_NORMAL);
        infiniteResearchLabel.setForeground(AssetStyles.FONT_COLOR);
        panel.add(infiniteResearchLabel, c);

        infiniteResearchCheck = new JCheckBox();
        styleCheckBox(infiniteResearchCheck);
        c.gridx = 1;
        panel.add(infiniteResearchCheck, c);

        c.gridy = 3;
        c.gridx = 0;
        instantBuildingsLabel = new JLabel();
        instantBuildingsLabel.setFont(AssetStyles.FONT_NORMAL);
        instantBuildingsLabel.setForeground(AssetStyles.FONT_COLOR);
        panel.add(instantBuildingsLabel, c);

        instantBuildingsCheck = new JCheckBox();
        styleCheckBox(instantBuildingsCheck);
        c.gridx = 1;
        panel.add(instantBuildingsCheck, c);

        c.gridy = 4;
        c.gridx = 0;
        assimilateAllLabel = new JLabel();
        assimilateAllLabel.setFont(AssetStyles.FONT_NORMAL);
        assimilateAllLabel.setForeground(AssetStyles.FONT_COLOR);
        panel.add(assimilateAllLabel, c);

        assimilateAllCheck = new JCheckBox();
        styleCheckBox(assimilateAllCheck);
        c.gridx = 1;
        panel.add(assimilateAllCheck, c);

        c.gridy = 5;
        c.gridx = 0;
        easyConqueringLabel = new JLabel();
        easyConqueringLabel.setFont(AssetStyles.FONT_NORMAL);
        easyConqueringLabel.setForeground(AssetStyles.FONT_COLOR);
        panel.add(easyConqueringLabel, c);

        easyConqueringCheck = new JCheckBox();
        styleCheckBox(easyConqueringCheck);
        c.gridx = 1;
        panel.add(easyConqueringCheck, c);

        c.gridy = 6;
        c.gridx = 0;
        instantIntegrationLabel = new JLabel();
        instantIntegrationLabel.setFont(AssetStyles.FONT_NORMAL);
        instantIntegrationLabel.setForeground(AssetStyles.FONT_COLOR);
        panel.add(instantIntegrationLabel, c);

        instantIntegrationCheck = new JCheckBox();
        styleCheckBox(instantIntegrationCheck);
        c.gridx = 1;
        panel.add(instantIntegrationCheck, c);

        c.gridy = 7;
        c.gridx = 0;
        cheatFogOfWarLabel = new JLabel();
        cheatFogOfWarLabel.setFont(AssetStyles.FONT_NORMAL);
        cheatFogOfWarLabel.setForeground(AssetStyles.FONT_COLOR);
        panel.add(cheatFogOfWarLabel, c);

        cheatFogOfWarCheck = new JCheckBox();
        styleCheckBox(cheatFogOfWarCheck);
        c.gridx = 1;
        panel.add(cheatFogOfWarCheck, c);

        c.gridy = 8;
        c.gridx = 0;
        cheatRandomDisasterLabel = new JLabel();
        cheatRandomDisasterLabel.setFont(AssetStyles.FONT_NORMAL);
        cheatRandomDisasterLabel.setForeground(AssetStyles.FONT_COLOR);
        panel.add(cheatRandomDisasterLabel, c);

        cheatRandomDisasterCheck = new JCheckBox();
        styleCheckBox(cheatRandomDisasterCheck);
        c.gridx = 1;
        panel.add(cheatRandomDisasterCheck, c);

        c.gridy = 9;
        c.gridx = 0;
        cheatRandomWarLabel = new JLabel();
        cheatRandomWarLabel.setFont(AssetStyles.FONT_NORMAL);
        cheatRandomWarLabel.setForeground(AssetStyles.FONT_COLOR);
        panel.add(cheatRandomWarLabel, c);

        cheatRandomWarCheck = new JCheckBox();
        styleCheckBox(cheatRandomWarCheck);
        c.gridx = 1;
        panel.add(cheatRandomWarCheck, c);

        c.gridy = 10;
        c.gridx = 0;
        cheatRandomWeatherLabel = new JLabel();
        cheatRandomWeatherLabel.setFont(AssetStyles.FONT_NORMAL);
        cheatRandomWeatherLabel.setForeground(AssetStyles.FONT_COLOR);
        panel.add(cheatRandomWeatherLabel, c);

        cheatRandomWeatherCheck = new JCheckBox();
        styleCheckBox(cheatRandomWeatherCheck);
        c.gridx = 1;
        panel.add(cheatRandomWeatherCheck, c);

        c.gridy = 11;
        c.gridx = 0;
        cheatRevealGlossaryLabel = new JLabel();
        cheatRevealGlossaryLabel.setFont(AssetStyles.FONT_NORMAL);
        cheatRevealGlossaryLabel.setForeground(AssetStyles.FONT_COLOR);
        panel.add(cheatRevealGlossaryLabel, c);

        cheatRevealGlossaryCheck = new JCheckBox();
        styleCheckBox(cheatRevealGlossaryCheck);
        c.gridx = 1;
        panel.add(cheatRevealGlossaryCheck, c);

        c.gridy = 12;
        c.gridx = 0;
        c.gridwidth = 2;
        c.anchor = GridBagConstraints.EAST;
        c.insets = new Insets(16, 15, 5, 15);
        JPanel cheatButtonsRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        cheatButtonsRow.setOpaque(false);
        resetGlossaryButton = new JButton();
        styleButton(resetGlossaryButton);
        resetGlossaryButton.addActionListener(e -> confirmAndResetGlossaryDiscoveries());
        setupNavigation(resetGlossaryButton);
        cheatButtonsRow.add(resetGlossaryButton);

        resetCheatsButton = new JButton();
        styleButton(resetCheatsButton);
        resetCheatsButton.addActionListener(e -> resetCheatsTabToDefaults());
        setupNavigation(resetCheatsButton);
        cheatButtonsRow.add(resetCheatsButton);
        panel.add(cheatButtonsRow, c);

        return panel;
    }

    private JPanel createRolesTab() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(AssetStyles.BACKGROUND_COLOR);
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(5, 15, 5, 15);
        c.anchor = GridBagConstraints.WEST;

        defaultRoleWorkerLabel = new JLabel();
        defaultRoleWorkerLabel.setFont(AssetStyles.FONT_NORMAL);
        defaultRoleWorkerLabel.setForeground(AssetStyles.FONT_COLOR);
        c.gridy = 0;
        c.gridx = 0;
        panel.add(defaultRoleWorkerLabel, c);
        defaultRoleWorkerCombo = createAntRoleCombo(GameConstants.CLASS_WORKER);
        c.gridx = 1;
        panel.add(defaultRoleWorkerCombo, c);

        defaultRoleSoldierLabel = new JLabel();
        defaultRoleSoldierLabel.setFont(AssetStyles.FONT_NORMAL);
        defaultRoleSoldierLabel.setForeground(AssetStyles.FONT_COLOR);
        c.gridy = 1;
        c.gridx = 0;
        panel.add(defaultRoleSoldierLabel, c);
        defaultRoleSoldierCombo = createAntRoleCombo(GameConstants.CLASS_SOLDIER);
        c.gridx = 1;
        panel.add(defaultRoleSoldierCombo, c);

        defaultRoleMajorLabel = new JLabel();
        defaultRoleMajorLabel.setFont(AssetStyles.FONT_NORMAL);
        defaultRoleMajorLabel.setForeground(AssetStyles.FONT_COLOR);
        c.gridy = 2;
        c.gridx = 0;
        panel.add(defaultRoleMajorLabel, c);
        defaultRoleMajorCombo = createAntRoleCombo(GameConstants.CLASS_MAJOR);
        c.gridx = 1;
        panel.add(defaultRoleMajorCombo, c);

        defaultRolePrincessLabel = new JLabel();
        defaultRolePrincessLabel.setFont(AssetStyles.FONT_NORMAL);
        defaultRolePrincessLabel.setForeground(AssetStyles.FONT_COLOR);
        c.gridy = 3;
        c.gridx = 0;
        panel.add(defaultRolePrincessLabel, c);
        defaultRolePrincessCombo = createAntRoleCombo(GameConstants.CLASS_PRINCESS);
        c.gridx = 1;
        panel.add(defaultRolePrincessCombo, c);

        defaultRoleQueenLabel = new JLabel();
        defaultRoleQueenLabel.setFont(AssetStyles.FONT_NORMAL);
        defaultRoleQueenLabel.setForeground(AssetStyles.FONT_COLOR);
        c.gridy = 4;
        c.gridx = 0;
        panel.add(defaultRoleQueenLabel, c);
        defaultRoleQueenCombo = createAntRoleCombo(GameConstants.CLASS_QUEEN);
        c.gridx = 1;
        panel.add(defaultRoleQueenCombo, c);

        c.gridy = 5;
        c.gridx = 0;
        c.gridwidth = 2;
        c.anchor = GridBagConstraints.EAST;
        c.insets = new Insets(16, 15, 5, 15);
        resetRolesButton = new JButton();
        styleButton(resetRolesButton);
        resetRolesButton.addActionListener(e -> resetRolesTabToDefaults());
        setupNavigation(resetRolesButton);
        panel.add(resetRolesButton, c);

        return panel;
    }

    private JComboBox<AntRole> createAntRoleCombo(AntClass type) {
        JComboBox<AntRole> combo = new JComboBox<>();
        refillAntRoleCombo(combo, type);
        styleComboBox(combo);
        combo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof AntRole role) {
                    setText(role.getName());
                    setIcon(role.getIcon());
                    setIconTextGap(8);
                }
                return this;
            }
        });
        return combo;
    }

    private void refillAntRoleCombo(JComboBox<AntRole> combo, AntClass type) {
        AntRole selected = (AntRole) combo.getSelectedItem();
        combo.removeAllItems();
        for (AntRole role : GameConstants.eligibleDefaultHatchRoles(type)) {
            combo.addItem(role);
        }
        if (selected != null) {
            selectRoleCombo(combo, type, selected.getId());
        }
    }

    private void applyDefaultRoleFromCombo(JComboBox<AntRole> combo, AntClass type) {
        AntRole selected = (AntRole) combo.getSelectedItem();
        AntRole builtin = Engine.builtinDefaultRoleForAntClass(type);
        int fallbackId = builtin != null ? builtin.getId() : -1;
        if (selected == null) {
            if (builtin == null) {
                return;
            }
            selected = builtin;
        }
        int safe = Engine.sanitizeDefaultRoleId(type, selected.getId(), fallbackId);
        if (type == GameConstants.CLASS_WORKER) {
            engine.setDefaultRoleWorker(safe);
        } else if (type == GameConstants.CLASS_SOLDIER) {
            engine.setDefaultRoleSoldier(safe);
        } else if (type == GameConstants.CLASS_MAJOR) {
            engine.setDefaultRoleMajor(safe);
        } else if (type == GameConstants.CLASS_PRINCESS) {
            engine.setDefaultRolePrincess(safe);
        } else if (type == GameConstants.CLASS_QUEEN) {
            engine.setDefaultRoleQueen(safe);
        }
    }

    private void selectLanguageByCode(String code) {
        if (code == null) {
            return;
        }
        for (int i = 0; i < languageCombo.getItemCount(); i++) {
            if (languageCombo.getItemAt(i).code.equals(code)) {
                languageCombo.setSelectedIndex(i);
                return;
            }
        }
    }

    private void selectAutosaveByValue(int value) {
        for (int i = 0; i < autosaveCombo.getItemCount(); i++) {
            if (autosaveCombo.getItemAt(i).value == value) {
                autosaveCombo.setSelectedIndex(i);
                return;
            }
        }
    }

    private void selectFrameRateByValue(int hz) {
        int safe = Engine.sanitizeFrameRateCap(hz);
        for (int i = 0; i < frameRateCombo.getItemCount(); i++) {
            if (frameRateCombo.getItemAt(i).hz == safe) {
                frameRateCombo.setSelectedIndex(i);
                return;
            }
        }
        if (frameRateCombo.getItemCount() > 0) {
            frameRateCombo.setSelectedIndex(0);
        }
    }

    private void resetGeneralTabToDefaults() {
        selectLanguageByCode("en");
        selectAutosaveByValue(1);
        arachnophobiaCheck.setSelected(false);
        pauseFocusCheck.setSelected(true);
        confirmQuitCheck.setSelected(true);
        escapeKeyGameActionsCheck.setSelected(true);
        showTooltipsCheck.setSelected(true);
        disablePopupsCheck.setSelected(false);
        overworldAutoRecenterCheck.setSelected(true);
        fuzzParasiteAntsCheck.setSelected(true);
        autoSaveGeneratedMapsCheck.setSelected(true);
    }

    private void resetSandboxTabToDefaults() {
        turboCheck.setSelected(false);
        showAuditMenuCheck.setSelected(false);
        showFpsCounterCheck.setSelected(false);
        mapEditorEnabledCheck.setSelected(false);
        animateWorldGenCheck.setSelected(true);
        allowNonOmniAssimilationCheck.setSelected(false);
        skipTutorialsCheck.setSelected(false);
    }

    private void resetCheatsTabToDefaults() {
        freeAbilitiesCheck.setSelected(false);
        infiniteResearchCheck.setSelected(false);
        instantBuildingsCheck.setSelected(false);
        assimilateAllCheck.setSelected(false);
        easyConqueringCheck.setSelected(false);
        instantIntegrationCheck.setSelected(false);
        cheatFogOfWarCheck.setSelected(false);
        cheatRandomDisasterCheck.setSelected(false);
        cheatRandomWarCheck.setSelected(false);
        cheatRandomWeatherCheck.setSelected(false);
        cheatRevealGlossaryCheck.setSelected(false);
    }

    private void confirmAndResetGlossaryDiscoveries() {
        int res = UiOptionPane.showConfirmDialog(
                this,
                LanguageStrings.get(LanguageStrings.SETTINGS_RESET_GLOSSARY_CONFIRM),
                LanguageStrings.get(LanguageStrings.SETTINGS_RESET_GLOSSARY),
                JOptionPane.YES_NO_OPTION);
        if (res != JOptionPane.YES_OPTION) {
            return;
        }
        engine.getGlossaryDiscoveryService().clearAll();
        engine.saveGlobalSettings();
        frame.markHelpDirty();
    }

    private void resetVideoTabToDefaults() {
        sizeCombo.setSelectedItem("1000x700");
        if (sizeCombo.getSelectedItem() == null) {
            sizeCombo.setSelectedIndex(0);
        }
        fullScreenCheck.setSelected(true);
        borderlessCheck.setSelected(true);
        daylightColorOverlayCheck.setSelected(true);
        weatherColorOverlayCheck.setSelected(true);
        darkModeCheck.setSelected(true);
        selectFrameRateByValue(60);
    }

    private void resetAudioTabToDefaults() {
        masterVolSlider.setValue(GameNumbers.VOLUME_DEFAULT_PERCENT);
        musicVolSlider.setValue(GameNumbers.VOLUME_DEFAULT_PERCENT);
        sfxVolSlider.setValue(GameNumbers.VOLUME_DEFAULT_PERCENT);
    }

    private void resetRolesTabToDefaults() {
        selectBuiltinDefaultRole(defaultRoleWorkerCombo, GameConstants.CLASS_WORKER);
        selectBuiltinDefaultRole(defaultRoleSoldierCombo, GameConstants.CLASS_SOLDIER);
        selectBuiltinDefaultRole(defaultRoleMajorCombo, GameConstants.CLASS_MAJOR);
        selectBuiltinDefaultRole(defaultRolePrincessCombo, GameConstants.CLASS_PRINCESS);
        selectBuiltinDefaultRole(defaultRoleQueenCombo, GameConstants.CLASS_QUEEN);
    }

    private void selectBuiltinDefaultRole(JComboBox<AntRole> combo, AntClass type) {
        AntRole builtin = Engine.builtinDefaultRoleForAntClass(type);
        if (builtin != null) {
            selectRoleCombo(combo, type, builtin.getId());
        }
    }

    private void selectRoleCombo(JComboBox<AntRole> combo, AntClass type, int id) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            if (combo.getItemAt(i).getId() == id) {
                combo.setSelectedIndex(i);
                return;
            }
        }
        AntRole resolved = Engine.resolveDefaultRoleForAntClass(type, engine);
        if (resolved != null) {
            for (int i = 0; i < combo.getItemCount(); i++) {
                if (combo.getItemAt(i).getId() == resolved.getId()) {
                    combo.setSelectedIndex(i);
                    return;
                }
            }
        }
        AntRole builtin = Engine.builtinDefaultRoleForAntClass(type);
        if (builtin != null) {
            for (int i = 0; i < combo.getItemCount(); i++) {
                if (combo.getItemAt(i).getId() == builtin.getId()) {
                    combo.setSelectedIndex(i);
                    return;
                }
            }
        }
        if (combo.getItemCount() > 0) {
            combo.setSelectedIndex(0);
        }
    }

    private void loadDefaultRoleCombos() {
        refillAntRoleCombo(defaultRoleWorkerCombo, GameConstants.CLASS_WORKER);
        refillAntRoleCombo(defaultRoleSoldierCombo, GameConstants.CLASS_SOLDIER);
        refillAntRoleCombo(defaultRoleMajorCombo, GameConstants.CLASS_MAJOR);
        refillAntRoleCombo(defaultRolePrincessCombo, GameConstants.CLASS_PRINCESS);
        refillAntRoleCombo(defaultRoleQueenCombo, GameConstants.CLASS_QUEEN);

        selectResolvedDefaultRole(defaultRoleWorkerCombo, GameConstants.CLASS_WORKER);
        selectResolvedDefaultRole(defaultRoleSoldierCombo, GameConstants.CLASS_SOLDIER);
        selectResolvedDefaultRole(defaultRoleMajorCombo, GameConstants.CLASS_MAJOR);
        selectResolvedDefaultRole(defaultRolePrincessCombo, GameConstants.CLASS_PRINCESS);
        selectResolvedDefaultRole(defaultRoleQueenCombo, GameConstants.CLASS_QUEEN);
    }

    private void selectResolvedDefaultRole(JComboBox<AntRole> combo, AntClass type) {
        AntRole resolved = Engine.resolveDefaultRoleForAntClass(type, engine);
        if (resolved != null) {
            selectRoleCombo(combo, type, resolved.getId());
        } else {
            selectBuiltinDefaultRole(combo, type);
        }
    }
    
    private JPanel createVideoTab() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(AssetStyles.BACKGROUND_COLOR);
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(10, 15, 10, 15);
        c.anchor = GridBagConstraints.WEST;

        // Screen Size
        c.gridy = 0; c.gridx = 0; 
        sizeLabel = new JLabel();
        sizeLabel.setFont(AssetStyles.FONT_NORMAL);
        sizeLabel.setForeground(AssetStyles.FONT_COLOR);
        panel.add(sizeLabel, c);
        
        sizeCombo = new JComboBox<>();
        styleComboBox(sizeCombo);
        sizeCombo.setEditable(false);
        refreshScreenSizeCombo(null);
        c.gridx = 1; panel.add(sizeCombo, c);

        // Full Screen
        c.gridy = 1; c.gridx = 0; 
        fsLabel = new JLabel();
        fsLabel.setFont(AssetStyles.FONT_NORMAL);
        fsLabel.setForeground(AssetStyles.FONT_COLOR);
        panel.add(fsLabel, c);
        
        fullScreenCheck = new JCheckBox();
        styleCheckBox(fullScreenCheck);
        c.gridx = 1; panel.add(fullScreenCheck, c);

        c.gridy = 2; c.gridx = 0;
        borderlessLabel = new JLabel();
        borderlessLabel.setFont(AssetStyles.FONT_NORMAL);
        borderlessLabel.setForeground(AssetStyles.FONT_COLOR);
        panel.add(borderlessLabel, c);

        borderlessCheck = new JCheckBox();
        styleCheckBox(borderlessCheck);
        c.gridx = 1; panel.add(borderlessCheck, c);

        c.gridy = 3; c.gridx = 0;
        daylightColorOverlayLabel = new JLabel();
        daylightColorOverlayLabel.setFont(AssetStyles.FONT_NORMAL);
        daylightColorOverlayLabel.setForeground(AssetStyles.FONT_COLOR);
        panel.add(daylightColorOverlayLabel, c);

        daylightColorOverlayCheck = new JCheckBox();
        styleCheckBox(daylightColorOverlayCheck);
        c.gridx = 1; panel.add(daylightColorOverlayCheck, c);

        c.gridy = 4; c.gridx = 0;
        weatherColorOverlayLabel = new JLabel();
        weatherColorOverlayLabel.setFont(AssetStyles.FONT_NORMAL);
        weatherColorOverlayLabel.setForeground(AssetStyles.FONT_COLOR);
        panel.add(weatherColorOverlayLabel, c);

        weatherColorOverlayCheck = new JCheckBox();
        styleCheckBox(weatherColorOverlayCheck);
        c.gridx = 1; panel.add(weatherColorOverlayCheck, c);

        c.gridy = 5; c.gridx = 0;
        c.gridwidth = 1;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(10, 15, 10, 15);
        darkModeLabel = new JLabel();
        darkModeLabel.setFont(AssetStyles.FONT_NORMAL);
        darkModeLabel.setForeground(AssetStyles.FONT_COLOR);
        panel.add(darkModeLabel, c);

        darkModeCheck = new JCheckBox();
        styleCheckBox(darkModeCheck);
        c.gridx = 1; panel.add(darkModeCheck, c);

        c.gridy = 6; c.gridx = 0;
        frameRateLabel = new JLabel();
        frameRateLabel.setFont(AssetStyles.FONT_NORMAL);
        frameRateLabel.setForeground(AssetStyles.FONT_COLOR);
        panel.add(frameRateLabel, c);

        frameRateCombo = new JComboBox<>(buildFrameRateOptions());
        styleComboBox(frameRateCombo);
        c.gridx = 1; panel.add(frameRateCombo, c);

        c.gridy = 7;
        c.gridx = 0;
        c.gridwidth = 2;
        c.anchor = GridBagConstraints.EAST;
        c.insets = new Insets(16, 15, 5, 15);
        resetVideoButton = new JButton();
        styleButton(resetVideoButton);
        resetVideoButton.addActionListener(e -> resetVideoTabToDefaults());
        setupNavigation(resetVideoButton);
        panel.add(resetVideoButton, c);
        
        return panel;
    }

    private FrameRateOption[] buildFrameRateOptions() {
        return new FrameRateOption[]{
                new FrameRateOption(LanguageStrings.get(LanguageStrings.SETTINGS_FRAME_RATE_UNCAPPED), 0),
                new FrameRateOption("30 Hz", 30),
                new FrameRateOption("60 Hz", 60),
                new FrameRateOption("120 Hz", 120)
        };
    }
    
    private JPanel createAudioTab() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(AssetStyles.BACKGROUND_COLOR);
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(10, 15, 10, 15);
        c.anchor = GridBagConstraints.WEST;
        c.weightx = 1.0;

        c.gridy = 0;
        c.gridx = 0;
        masterLabel = new JLabel();
        masterLabel.setFont(AssetStyles.FONT_NORMAL);
        masterLabel.setForeground(AssetStyles.FONT_COLOR);
        panel.add(masterLabel, c);

        masterVolSlider = createVolumeSlider();
        c.gridx = 1;
        panel.add(masterVolSlider, c);

        c.gridy = 1;
        c.gridx = 0;
        musicLabel = new JLabel();
        musicLabel.setFont(AssetStyles.FONT_NORMAL);
        musicLabel.setForeground(AssetStyles.FONT_COLOR);
        panel.add(musicLabel, c);

        musicVolSlider = createVolumeSlider();
        c.gridx = 1;
        panel.add(musicVolSlider, c);

        c.gridy = 2;
        c.gridx = 0;
        sfxLabel = new JLabel();
        sfxLabel.setFont(AssetStyles.FONT_NORMAL);
        sfxLabel.setForeground(AssetStyles.FONT_COLOR);
        panel.add(sfxLabel, c);

        sfxVolSlider = createVolumeSlider();
        c.gridx = 1;
        panel.add(sfxVolSlider, c);

        c.gridy = 3;
        c.gridx = 0;
        c.gridwidth = 2;
        c.anchor = GridBagConstraints.EAST;
        c.insets = new Insets(16, 15, 5, 15);
        resetAudioButton = new JButton();
        styleButton(resetAudioButton);
        resetAudioButton.addActionListener(e -> resetAudioTabToDefaults());
        setupNavigation(resetAudioButton);
        panel.add(resetAudioButton, c);

        return panel;
    }

    private JSlider createVolumeSlider() {
        JSlider slider = new JSlider(
                GameNumbers.VOLUME_MIN_PERCENT,
                GameNumbers.VOLUME_MAX_PERCENT,
                GameNumbers.VOLUME_DEFAULT_PERCENT);
        slider.setMajorTickSpacing(GameNumbers.VOLUME_STEP_PERCENT);
        slider.setPaintTicks(true);
        slider.setSnapToTicks(true);
        AssetStyles.styleSlider(slider);
        return slider;
    }
    
    public void refreshTranslations() {
        if (generalTabButton != null) {
            generalTabButton.setText(LanguageStrings.get(LanguageStrings.SETTINGS_TAB_GENERAL));
            videoTabButton.setText(LanguageStrings.get(LanguageStrings.SETTINGS_TAB_VIDEO));
            audioTabButton.setText(LanguageStrings.get(LanguageStrings.SETTINGS_TAB_AUDIO));
            rolesTabButton.setText(LanguageStrings.get(LanguageStrings.SETTINGS_TAB_ROLES));
            sandboxTabButton.setText(LanguageStrings.get(LanguageStrings.SETTINGS_TAB_SANDBOX));
            cheatsTabButton.setText(LanguageStrings.get(LanguageStrings.SETTINGS_TAB_CHEATS));
            showSection(selectedSection);
        }
        
        langLabel.setText(LanguageStrings.get(LanguageStrings.SETTINGS_LANGUAGE));
        autoLabel.setText(LanguageStrings.get(LanguageStrings.SETTINGS_AUTOSAVE));
        arachLabel.setText(LanguageStrings.get(LanguageStrings.SETTINGS_ARACHNOPHOBIA));
        pauseFocusLabel.setText(LanguageStrings.get(LanguageStrings.SETTINGS_PAUSE_FOCUS));
        confirmQuitLabel.setText(LanguageStrings.get(LanguageStrings.SETTINGS_CONFIRM_QUIT));
        escapeKeyGameActionsLabel.setText(LanguageStrings.get(LanguageStrings.SETTINGS_ESCAPE_KEY_GAME_ACTIONS));
        tooltipsLabel.setText(LanguageStrings.get(LanguageStrings.SETTINGS_SHOW_TOOLTIPS));
        disablePopupsLabel.setText(LanguageStrings.get(LanguageStrings.SETTINGS_DISABLE_POPUPS));
        skipTutorialsLabel.setText(LanguageStrings.get(LanguageStrings.SETTINGS_SKIP_TUTORIALS));
        overworldAutoRecenterLabel.setText(LanguageStrings.get(LanguageStrings.SETTINGS_OVERWORLD_AUTO_RECENTER));
        fuzzParasiteAntsLabel.setText(LanguageStrings.get(LanguageStrings.SETTINGS_FUZZ_PARASITE_ANTS));
        autoSaveGeneratedMapsLabel.setText(LanguageStrings.get(LanguageStrings.SETTINGS_AUTO_SAVE_GENERATED_MAPS));

        sandboxNoteLabel.setText(LanguageStrings.get(LanguageStrings.SETTINGS_SANDBOX_NOTE));
        turboLabel.setText(LanguageStrings.get(LanguageStrings.SETTINGS_TURBO));
        showAuditMenuLabel.setText(LanguageStrings.get(LanguageStrings.SETTINGS_SHOW_AUDIT_MENU));
        showFpsCounterLabel.setText(LanguageStrings.get(LanguageStrings.SETTINGS_SHOW_FPS_COUNTER));
        String starPrefix = LanguageStrings.get(LanguageStrings.SETTINGS_SANDBOX_STAR_PREFIX);
        freeAbilitiesLabel.setText(starPrefix + LanguageStrings.get(LanguageStrings.SETTINGS_FREE_ABILITIES));
        infiniteResearchLabel.setText(starPrefix + LanguageStrings.get(LanguageStrings.SETTINGS_INFINITE_RESEARCH));
        instantBuildingsLabel.setText(starPrefix + LanguageStrings.get(LanguageStrings.SETTINGS_INSTANT_BUILDINGS));
        assimilateAllLabel.setText(starPrefix + LanguageStrings.get(LanguageStrings.SETTINGS_ASSIMILATE_ALL));
        mapEditorEnabledLabel.setText(LanguageStrings.get("SETTINGS_MAP_EDITOR_ENABLED") + " " + LanguageStrings.get("SETTINGS_MAP_EDITOR_NOTE"));
        easyConqueringLabel.setText(starPrefix + LanguageStrings.get(LanguageStrings.SETTINGS_EASY_CONQUERING));
        instantIntegrationLabel.setText(starPrefix + LanguageStrings.get(LanguageStrings.SETTINGS_INSTANT_INTEGRATION));
        cheatFogOfWarLabel.setText(starPrefix + LanguageStrings.get(LanguageStrings.SETTINGS_CHEAT_FOG_OF_WAR));
        cheatRandomDisasterLabel.setText(starPrefix + LanguageStrings.get(LanguageStrings.SETTINGS_CHEAT_RANDOM_DISASTER));
        cheatRandomWarLabel.setText(starPrefix + LanguageStrings.get(LanguageStrings.SETTINGS_CHEAT_RANDOM_WAR));
        cheatRandomWeatherLabel.setText(starPrefix + LanguageStrings.get(LanguageStrings.SETTINGS_CHEAT_RANDOM_WEATHER));
        cheatRevealGlossaryLabel.setText(LanguageStrings.get(LanguageStrings.SETTINGS_CHEAT_REVEAL_GLOSSARY));
        animateWorldGenLabel.setText(LanguageStrings.get(LanguageStrings.SETTINGS_ANIMATE_WORLD_GEN));
        allowNonOmniAssimilationLabel.setText(LanguageStrings.get(LanguageStrings.SETTINGS_ALLOW_NON_OMNI_ASSIMILATION));
        
        sizeLabel.setText(LanguageStrings.get(LanguageStrings.SETTINGS_SCREEN_SIZE));
        fsLabel.setText(LanguageStrings.get(LanguageStrings.SETTINGS_FULLSCREEN));
        borderlessLabel.setText(LanguageStrings.get(LanguageStrings.SETTINGS_BORDERLESS));
        daylightColorOverlayLabel.setText(LanguageStrings.get(LanguageStrings.SETTINGS_DAYLIGHT_COLOR_OVERLAY));
        weatherColorOverlayLabel.setText(LanguageStrings.get(LanguageStrings.SETTINGS_WEATHER_COLOR_OVERLAY));
        darkModeLabel.setText(LanguageStrings.get(LanguageStrings.SETTINGS_DARK_MODE));
        frameRateLabel.setText(LanguageStrings.get(LanguageStrings.SETTINGS_FRAME_RATE));
        
        masterLabel.setText(LanguageStrings.get(LanguageStrings.SETTINGS_MASTER_VOL));
        musicLabel.setText(LanguageStrings.get(LanguageStrings.SETTINGS_MUSIC_VOL));
        sfxLabel.setText(LanguageStrings.get(LanguageStrings.SETTINGS_SFX_VOL));

        defaultRoleWorkerLabel.setText(LanguageStrings.get(LanguageStrings.SETTINGS_DEFAULT_ROLE_WORKER));
        defaultRoleSoldierLabel.setText(LanguageStrings.get(LanguageStrings.SETTINGS_DEFAULT_ROLE_SOLDIER));
        defaultRoleMajorLabel.setText(LanguageStrings.get(LanguageStrings.SETTINGS_DEFAULT_ROLE_MAJOR));
        defaultRolePrincessLabel.setText(LanguageStrings.get(LanguageStrings.SETTINGS_DEFAULT_ROLE_PRINCESS));
        defaultRoleQueenLabel.setText(LanguageStrings.get(LanguageStrings.SETTINGS_DEFAULT_ROLE_QUEEN));
        
        applySettingTooltips();
        
        saveButton.setText(LanguageStrings.get(LanguageStrings.SETTINGS_SAVE_APPLY));
        backButton.setText(LanguageStrings.get(LanguageStrings.UI_BACK));
        resetGeneralButton.setText(LanguageStrings.get(LanguageStrings.SETTINGS_RESET_TAB));
        resetVideoButton.setText(LanguageStrings.get(LanguageStrings.SETTINGS_RESET_TAB));
        resetAudioButton.setText(LanguageStrings.get(LanguageStrings.SETTINGS_RESET_TAB));
        resetRolesButton.setText(LanguageStrings.get(LanguageStrings.SETTINGS_RESET_TAB));
        resetSandboxButton.setText(LanguageStrings.get(LanguageStrings.SETTINGS_RESET_TAB));
        resetGlossaryButton.setText(LanguageStrings.get(LanguageStrings.SETTINGS_RESET_GLOSSARY));
        resetCheatsButton.setText(LanguageStrings.get(LanguageStrings.SETTINGS_RESET_TAB));
        if (resetMapButton != null) {
            resetMapButton.setText(LanguageStrings.get(LanguageStrings.SETTINGS_RESET_SETUP));
        }
        
        int currentFreq = (autosaveCombo.getSelectedItem() != null) ? ((AutosaveOption)autosaveCombo.getSelectedItem()).value : 0;
        autosaveCombo.setModel(new DefaultComboBoxModel<>(new AutosaveOption[]{
                new AutosaveOption(LanguageStrings.get(LanguageStrings.SETTINGS_EVERY_MONTH), 1),
                new AutosaveOption(LanguageStrings.get(LanguageStrings.SETTINGS_EVERY_3_MONTHS), 3),
                new AutosaveOption(LanguageStrings.get(LanguageStrings.SETTINGS_EVERY_6_MONTHS), 6),
                new AutosaveOption(LanguageStrings.get(LanguageStrings.SETTINGS_EVERY_YEAR), 12),
                new AutosaveOption(LanguageStrings.get(LanguageStrings.UI_DISABLED), 0)
        }));
        for (int i = 0; i < autosaveCombo.getItemCount(); i++) {
            if (autosaveCombo.getItemAt(i).value == currentFreq) {
                autosaveCombo.setSelectedIndex(i);
                break;
            }
        }

        int currentFrameRate = (frameRateCombo.getSelectedItem() != null)
                ? ((FrameRateOption) frameRateCombo.getSelectedItem()).hz
                : 0;
        frameRateCombo.setModel(new DefaultComboBoxModel<>(buildFrameRateOptions()));
        selectFrameRateByValue(currentFrameRate);
    }
    
    private void styleComboBox(JComboBox<?> box) {
        AssetStyles.styleComboBox(box);
    }
    
    private void styleCheckBox(JCheckBox box) {
        AssetStyles.styleCheckBox(box);
    }
    
    private void styleButton(JButton btn) {
        AssetStyles.styleButton(btn);
    }

    private void applySettingTooltips() {
        setSettingTooltip(langLabel, languageCombo, LanguageStrings.SETTINGS_LANGUAGE_TT);
        setSettingTooltip(autoLabel, autosaveCombo, LanguageStrings.SETTINGS_AUTOSAVE_TT);
        setSettingTooltip(arachLabel, arachnophobiaCheck, LanguageStrings.SETTINGS_ARACHNOPHOBIA_TT);
        setSettingTooltip(pauseFocusLabel, pauseFocusCheck, LanguageStrings.SETTINGS_PAUSE_FOCUS_TT);
        setSettingTooltip(confirmQuitLabel, confirmQuitCheck, LanguageStrings.SETTINGS_CONFIRM_QUIT_TT);
        setSettingTooltip(escapeKeyGameActionsLabel, escapeKeyGameActionsCheck, LanguageStrings.SETTINGS_ESCAPE_KEY_GAME_ACTIONS_TT);
        setSettingTooltip(tooltipsLabel, showTooltipsCheck, LanguageStrings.SETTINGS_SHOW_TOOLTIPS_TT);
        setSettingTooltip(disablePopupsLabel, disablePopupsCheck, LanguageStrings.SETTINGS_DISABLE_POPUPS_TT);
        setSettingTooltip(skipTutorialsLabel, skipTutorialsCheck, LanguageStrings.SETTINGS_SKIP_TUTORIALS_TT);
        setSettingTooltip(overworldAutoRecenterLabel, overworldAutoRecenterCheck, LanguageStrings.SETTINGS_OVERWORLD_AUTO_RECENTER_TT);
        setSettingTooltip(fuzzParasiteAntsLabel, fuzzParasiteAntsCheck, LanguageStrings.SETTINGS_FUZZ_PARASITE_ANTS_TT);
        setSettingTooltip(autoSaveGeneratedMapsLabel, autoSaveGeneratedMapsCheck, LanguageStrings.SETTINGS_AUTO_SAVE_GENERATED_MAPS_TT);
        setSettingTooltip(turboLabel, turboCheck, LanguageStrings.SETTINGS_TURBO_TT);
        setSettingTooltip(showAuditMenuLabel, showAuditMenuCheck, LanguageStrings.SETTINGS_SHOW_AUDIT_MENU_TT);
        setSettingTooltip(showFpsCounterLabel, showFpsCounterCheck, LanguageStrings.SETTINGS_SHOW_FPS_COUNTER_TT);
        setSettingTooltip(freeAbilitiesLabel, freeAbilitiesCheck, LanguageStrings.SETTINGS_FREE_ABILITIES_TT);
        setSettingTooltip(infiniteResearchLabel, infiniteResearchCheck, LanguageStrings.SETTINGS_INFINITE_RESEARCH_TT);
        setSettingTooltip(instantBuildingsLabel, instantBuildingsCheck, LanguageStrings.SETTINGS_INSTANT_BUILDINGS_TT);
        setSettingTooltip(assimilateAllLabel, assimilateAllCheck, LanguageStrings.SETTINGS_ASSIMILATE_ALL_TT);
        setSettingTooltip(mapEditorEnabledLabel, mapEditorEnabledCheck, "SETTINGS_MAP_EDITOR_ENABLED_TT");
        setSettingTooltip(easyConqueringLabel, easyConqueringCheck, LanguageStrings.SETTINGS_EASY_CONQUERING_TT);
        setSettingTooltip(instantIntegrationLabel, instantIntegrationCheck, LanguageStrings.SETTINGS_INSTANT_INTEGRATION_TT);
        setSettingTooltip(cheatFogOfWarLabel, cheatFogOfWarCheck, LanguageStrings.SETTINGS_CHEAT_FOG_OF_WAR_TT);
        setSettingTooltip(cheatRandomDisasterLabel, cheatRandomDisasterCheck, LanguageStrings.SETTINGS_CHEAT_RANDOM_DISASTER_TT);
        setSettingTooltip(cheatRandomWarLabel, cheatRandomWarCheck, LanguageStrings.SETTINGS_CHEAT_RANDOM_WAR_TT);
        setSettingTooltip(cheatRandomWeatherLabel, cheatRandomWeatherCheck, LanguageStrings.SETTINGS_CHEAT_RANDOM_WEATHER_TT);
        setSettingTooltip(cheatRevealGlossaryLabel, cheatRevealGlossaryCheck, LanguageStrings.SETTINGS_CHEAT_REVEAL_GLOSSARY_TT);
        setSettingTooltip(animateWorldGenLabel, animateWorldGenCheck, LanguageStrings.SETTINGS_ANIMATE_WORLD_GEN_TT);
        setSettingTooltip(allowNonOmniAssimilationLabel, allowNonOmniAssimilationCheck, LanguageStrings.SETTINGS_ALLOW_NON_OMNI_ASSIMILATION_TT);
        setSettingTooltip(sizeLabel, sizeCombo, LanguageStrings.SETTINGS_SCREEN_SIZE_TT);
        setSettingTooltip(fsLabel, fullScreenCheck, LanguageStrings.SETTINGS_FULLSCREEN_TT);
        setSettingTooltip(borderlessLabel, borderlessCheck, LanguageStrings.SETTINGS_BORDERLESS_TT);
        setSettingTooltip(daylightColorOverlayLabel, daylightColorOverlayCheck, LanguageStrings.SETTINGS_DAYLIGHT_COLOR_OVERLAY_TT);
        setSettingTooltip(weatherColorOverlayLabel, weatherColorOverlayCheck, LanguageStrings.SETTINGS_WEATHER_COLOR_OVERLAY_TT);
        setSettingTooltip(darkModeLabel, darkModeCheck, LanguageStrings.SETTINGS_DARK_MODE_TT);
        setSettingTooltip(frameRateLabel, frameRateCombo, LanguageStrings.SETTINGS_FRAME_RATE_TT);
        setSettingTooltip(masterLabel, masterVolSlider, LanguageStrings.SETTINGS_MASTER_VOL_TT);
        setSettingTooltip(musicLabel, musicVolSlider, LanguageStrings.SETTINGS_MUSIC_VOL_TT);
        setSettingTooltip(sfxLabel, sfxVolSlider, LanguageStrings.SETTINGS_SFX_VOL_TT);
        setSettingTooltip(defaultRoleWorkerLabel, defaultRoleWorkerCombo, LanguageStrings.SETTINGS_DEFAULT_ROLE_WORKER_TT);
        setSettingTooltip(defaultRoleSoldierLabel, defaultRoleSoldierCombo, LanguageStrings.SETTINGS_DEFAULT_ROLE_SOLDIER_TT);
        setSettingTooltip(defaultRoleMajorLabel, defaultRoleMajorCombo, LanguageStrings.SETTINGS_DEFAULT_ROLE_MAJOR_TT);
        setSettingTooltip(defaultRolePrincessLabel, defaultRolePrincessCombo, LanguageStrings.SETTINGS_DEFAULT_ROLE_PRINCESS_TT);
        setSettingTooltip(defaultRoleQueenLabel, defaultRoleQueenCombo, LanguageStrings.SETTINGS_DEFAULT_ROLE_QUEEN_TT);
    }

    private static void setSettingTooltip(JLabel label, JComponent control, String tooltipKey) {
        String text = LanguageStrings.get(tooltipKey);
        label.setToolTipText(text);
        control.setToolTipText(text);
    }
    
    private void setupNavigation(JComponent component) {
        Set<AWTKeyStroke> forwardKeys = new HashSet<>(component.getFocusTraversalKeys(KeyboardFocusManager.FORWARD_TRAVERSAL_KEYS));
        forwardKeys.add(KeyStroke.getKeyStroke("DOWN"));
        forwardKeys.add(KeyStroke.getKeyStroke("RIGHT"));
        component.setFocusTraversalKeys(KeyboardFocusManager.FORWARD_TRAVERSAL_KEYS, forwardKeys);

        Set<AWTKeyStroke> backwardKeys = new HashSet<>(component.getFocusTraversalKeys(KeyboardFocusManager.BACKWARD_TRAVERSAL_KEYS));
        backwardKeys.add(KeyStroke.getKeyStroke("UP"));
        backwardKeys.add(KeyStroke.getKeyStroke("LEFT"));
        component.setFocusTraversalKeys(KeyboardFocusManager.BACKWARD_TRAVERSAL_KEYS, backwardKeys);
    }

    public void loadSettings() {
        selectLanguageByCode(engine.getLanguage());
        selectAutosaveByValue(engine.getAutosaveFrequency());
        
        arachnophobiaCheck.setSelected(engine.isArachnophobiaMode());
        pauseFocusCheck.setSelected(engine.isPauseOnFocusLoss());
        confirmQuitCheck.setSelected(engine.isConfirmOnQuit());
        escapeKeyGameActionsCheck.setSelected(engine.isEscapeKeyGameActions());
        showTooltipsCheck.setSelected(engine.isShowTooltips());
        disablePopupsCheck.setSelected(engine.isDisablePopups());
        skipTutorialsCheck.setSelected(engine.isSkipTutorials());
        overworldAutoRecenterCheck.setSelected(engine.isOverworldAutoRecenter());
        fuzzParasiteAntsCheck.setSelected(engine.isFuzzParasiteAnts());
        autoSaveGeneratedMapsCheck.setSelected(engine.isAutoSaveGeneratedMaps());

        turboCheck.setSelected(engine.isAllowTurboMode());
        showAuditMenuCheck.setSelected(engine.isShowAuditMenu());
        showFpsCounterCheck.setSelected(engine.isShowFpsCounter());
        freeAbilitiesCheck.setSelected(engine.isFreeAbilities());
        infiniteResearchCheck.setSelected(engine.isInfiniteResearch());
        instantBuildingsCheck.setSelected(engine.isInstantBuildings());
        assimilateAllCheck.setSelected(engine.isAssimilateAll());
        mapEditorEnabledCheck.setSelected(engine.isMapEditorEnabled());
        easyConqueringCheck.setSelected(engine.isEasyConquering());
        instantIntegrationCheck.setSelected(engine.isInstantIntegration());
        cheatFogOfWarCheck.setSelected(engine.isCheatFogOfWarToggle());
        cheatRandomDisasterCheck.setSelected(engine.isCheatRandomDisaster());
        cheatRandomWarCheck.setSelected(engine.isCheatRandomWar());
        cheatRandomWeatherCheck.setSelected(engine.isCheatRandomWeather());
        cheatRevealGlossaryCheck.setSelected(engine.isCheatRevealGlossary());
        animateWorldGenCheck.setSelected(engine.isAnimateWorldGen());
        allowNonOmniAssimilationCheck.setSelected(engine.isAllowNonOmniAssimilation());
        
        refreshScreenSizeCombo(engine.getScreenSize());
        fullScreenCheck.setSelected(engine.isFullScreen());
        borderlessCheck.setSelected(engine.isBorderless());
        daylightColorOverlayCheck.setSelected(engine.isDaylightColorOverlayEnabled());
        weatherColorOverlayCheck.setSelected(engine.isWeatherColorOverlayEnabled());
        darkModeCheck.setSelected(engine.isDarkMode());
        selectFrameRateByValue(engine.getFrameRateCap());

        masterVolSlider.setValue(engine.getMasterVolume());
        musicVolSlider.setValue(engine.getMusicVolume());
        sfxVolSlider.setValue(engine.getSfxVolume());

        loadDefaultRoleCombos();

        loadedFullScreen = engine.isFullScreen();
        loadedBorderless = engine.isBorderless();
        loadedScreenSize = engine.getScreenSize();
    }

    private void refreshScreenSizeCombo(String preferredSize) {
        Rectangle usable = MainFrame.resolveUsableWindowBounds();
        sizeCombo.removeAllItems();
        for (String preset : WINDOW_SIZE_PRESETS) {
            if (fitsUsableBounds(preset, usable)) {
                sizeCombo.addItem(preset);
            }
        }
        String maxSize = usable.width + "x" + usable.height;
        ensureScreenSizeInCombo(maxSize);
        if (preferredSize != null && !preferredSize.isBlank()) {
            ensureScreenSizeInCombo(preferredSize);
            sizeCombo.setSelectedItem(preferredSize);
        }
        if (sizeCombo.getSelectedItem() == null && sizeCombo.getItemCount() > 0) {
            sizeCombo.setSelectedIndex(0);
        }
    }

    private static boolean fitsUsableBounds(String size, Rectangle usable) {
        if (size == null || !size.contains("x") || usable == null) {
            return false;
        }
        String[] parts = size.split("x");
        try {
            int width = Integer.parseInt(parts[0].trim());
            int height = Integer.parseInt(parts[1].trim());
            return width <= usable.width && height <= usable.height;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private void ensureScreenSizeInCombo(String size) {
        if (size == null || size.isBlank()) {
            return;
        }
        for (int i = 0; i < sizeCombo.getItemCount(); i++) {
            if (size.equals(sizeCombo.getItemAt(i))) {
                return;
            }
        }
        sizeCombo.addItem(size);
    }

    private boolean windowChromeChanged() {
        if (fullScreenCheck.isSelected() != loadedFullScreen) {
            return true;
        }
        if (borderlessCheck.isSelected() != loadedBorderless) {
            return true;
        }
        if (!fullScreenCheck.isSelected()) {
            return !resolveSelectedScreenSize().equals(loadedScreenSize);
        }
        return false;
    }

    private String resolveSelectedScreenSize() {
        Object selectedSize = sizeCombo.getSelectedItem();
        if (selectedSize instanceof String size && !size.isBlank()) {
            return size;
        }
        return engine.getScreenSize() != null ? engine.getScreenSize() : "1000x700";
    }

    private void showSavedMessage() {
        Component parent = inDialog ? frame : this;
        SwingUtilities.invokeLater(() -> UiOptionPane.showMessageDialog(parent,
                LanguageStrings.get(LanguageStrings.SETTINGS_SAVED_MSG),
                LanguageStrings.get(LanguageStrings.UI_SETTINGS),
                JOptionPane.INFORMATION_MESSAGE));
    }

    private boolean isActiveGameSession() {
        return frame.getGamePanel() != null && frame.getGamePanel().isEngineStarted();
    }

    private boolean wouldEnableNewTaintingSandbox() {
        return (freeAbilitiesCheck.isSelected() && !engine.isFreeAbilities())
                || (infiniteResearchCheck.isSelected() && !engine.isInfiniteResearch())
                || (instantBuildingsCheck.isSelected() && !engine.isInstantBuildings())
                || (assimilateAllCheck.isSelected() && !engine.isAssimilateAll())
                || (easyConqueringCheck.isSelected() && !engine.isEasyConquering())
                || (instantIntegrationCheck.isSelected() && !engine.isInstantIntegration());
    }

    private void clearNewlySelectedTaintingSandboxChecks() {
        if (freeAbilitiesCheck.isSelected() && !engine.isFreeAbilities()) {
            freeAbilitiesCheck.setSelected(false);
        }
        if (infiniteResearchCheck.isSelected() && !engine.isInfiniteResearch()) {
            infiniteResearchCheck.setSelected(false);
        }
        if (instantBuildingsCheck.isSelected() && !engine.isInstantBuildings()) {
            instantBuildingsCheck.setSelected(false);
        }
        if (assimilateAllCheck.isSelected() && !engine.isAssimilateAll()) {
            assimilateAllCheck.setSelected(false);
        }
        if (easyConqueringCheck.isSelected() && !engine.isEasyConquering()) {
            easyConqueringCheck.setSelected(false);
        }
        if (instantIntegrationCheck.isSelected() && !engine.isInstantIntegration()) {
            instantIntegrationCheck.setSelected(false);
        }
    }

    private boolean confirmSandboxCheatsForActiveSession() {
        if (!isActiveGameSession() || !wouldEnableNewTaintingSandbox()) {
            return true;
        }
        Component parent = inDialog ? frame : this;
        int result = UiOptionPane.showConfirmDialog(
                parent,
                LanguageStrings.get(LanguageStrings.SETTINGS_SANDBOX_WARN_IN_GAME),
                LanguageStrings.get(LanguageStrings.SAVE_ACHIEVEMENTS_WARN_TITLE),
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (result == JOptionPane.YES_OPTION) {
            return true;
        }
        clearNewlySelectedTaintingSandboxChecks();
        return false;
    }

    private void saveSettings() {
        confirmSandboxCheatsForActiveSession();

        LanguageOption selectedLang = (LanguageOption) languageCombo.getSelectedItem();
        if (selectedLang != null) {
            engine.setLanguage(selectedLang.code);
        }
        
        AutosaveOption selectedFreq = (AutosaveOption) autosaveCombo.getSelectedItem();
        if (selectedFreq != null) {
            engine.setAutosaveFrequency(selectedFreq.value);
        }
        
        engine.setArachnophobiaMode(arachnophobiaCheck.isSelected());
        engine.setPauseOnFocusLoss(pauseFocusCheck.isSelected());
        engine.setConfirmOnQuit(confirmQuitCheck.isSelected());
        engine.setEscapeKeyGameActions(escapeKeyGameActionsCheck.isSelected());
        engine.setShowTooltips(showTooltipsCheck.isSelected());
        engine.setDisablePopups(disablePopupsCheck.isSelected());
        engine.setSkipTutorials(skipTutorialsCheck.isSelected());
        engine.setOverworldAutoRecenter(overworldAutoRecenterCheck.isSelected());
        engine.setFuzzParasiteAnts(fuzzParasiteAntsCheck.isSelected());
        engine.setAutoSaveGeneratedMaps(autoSaveGeneratedMapsCheck.isSelected());

        engine.setAllowTurboMode(turboCheck.isSelected());
        engine.setShowAuditMenu(showAuditMenuCheck.isSelected());
        engine.setShowFpsCounter(showFpsCounterCheck.isSelected());
        engine.setFreeAbilities(freeAbilitiesCheck.isSelected());
        engine.setInfiniteResearch(infiniteResearchCheck.isSelected());
        engine.setInstantBuildings(instantBuildingsCheck.isSelected());
        engine.setAssimilateAll(assimilateAllCheck.isSelected());
        engine.setMapEditorEnabled(mapEditorEnabledCheck.isSelected());
        engine.setEasyConquering(easyConqueringCheck.isSelected());
        engine.setInstantIntegration(instantIntegrationCheck.isSelected());
        engine.setCheatFogOfWarToggle(cheatFogOfWarCheck.isSelected());
        engine.setCheatRandomDisaster(cheatRandomDisasterCheck.isSelected());
        engine.setCheatRandomWar(cheatRandomWarCheck.isSelected());
        engine.setCheatRandomWeather(cheatRandomWeatherCheck.isSelected());
        engine.setCheatRevealGlossary(cheatRevealGlossaryCheck.isSelected());
        engine.setAnimateWorldGen(animateWorldGenCheck.isSelected());
        engine.setAllowNonOmniAssimilation(allowNonOmniAssimilationCheck.isSelected());
        engine.applySandboxTaintToActiveWorld();
        SandboxCheatService.applyEnabledCheats(engine);
        frame.markHelpDirty();
        if (frame.getGamePanel() != null) {
            frame.getGamePanel().forceControlPanelMenuRefresh();
            frame.getGamePanel().refreshAllGUIData();
        }
        
        engine.setScreenSize(resolveSelectedScreenSize());
        engine.setFullScreen(fullScreenCheck.isSelected());
        engine.setBorderless(borderlessCheck.isSelected());
        engine.setDaylightColorOverlayEnabled(daylightColorOverlayCheck.isSelected());
        engine.setWeatherColorOverlayEnabled(weatherColorOverlayCheck.isSelected());
        engine.setDarkMode(darkModeCheck.isSelected());
        FrameRateOption selectedFrameRate = (FrameRateOption) frameRateCombo.getSelectedItem();
        if (selectedFrameRate != null) {
            engine.setFrameRateCap(selectedFrameRate.hz);
        }

        engine.setMasterVolume(masterVolSlider.getValue());
        engine.setMusicVolume(musicVolSlider.getValue());
        engine.setSfxVolume(sfxVolSlider.getValue());

        applyDefaultRoleFromCombo(defaultRoleWorkerCombo, GameConstants.CLASS_WORKER);
        applyDefaultRoleFromCombo(defaultRoleSoldierCombo, GameConstants.CLASS_SOLDIER);
        applyDefaultRoleFromCombo(defaultRoleMajorCombo, GameConstants.CLASS_MAJOR);
        applyDefaultRoleFromCombo(defaultRolePrincessCombo, GameConstants.CLASS_PRINCESS);
        applyDefaultRoleFromCombo(defaultRoleQueenCombo, GameConstants.CLASS_QUEEN);

        engine.saveGlobalSettings();
        boolean chromeChanged = windowChromeChanged();

        if (inDialog) {
            frame.applyRuntimeSettings();
            if (chromeChanged) {
                InWindowDialog host = InWindowDialog.findAncestor(this);
                if (host != null) {
                    host.dispose();
                }
                SwingUtilities.invokeLater(() -> {
                    frame.applyEngineSettings();
                    if (frame.getGamePanel() != null) {
                        frame.getGamePanel().applyOverworldRecenterSetting();
                    }
                    loadedFullScreen = engine.isFullScreen();
                    loadedBorderless = engine.isBorderless();
                    loadedScreenSize = engine.getScreenSize();
                    showSavedMessage();
                });
                return;
            }
        } else if (chromeChanged) {
            frame.applyEngineSettings();
        } else {
            frame.applyRuntimeSettings();
        }
        if (frame.getGamePanel() != null) {
            frame.getGamePanel().applyOverworldRecenterSetting();
        }

        loadedFullScreen = engine.isFullScreen();
        loadedBorderless = engine.isBorderless();
        loadedScreenSize = engine.getScreenSize();
        showSavedMessage();
    }

    public void refreshTheme() {
        setBackground(AssetStyles.BACKGROUND_COLOR);
        sectionTabs.setBackground(AssetStyles.BACKGROUND_DARK);
        sectionCards.setBackground(AssetStyles.BACKGROUND_COLOR);
        showSection(selectedSection);
        styleButton(saveButton);
        styleButton(backButton);
        styleButton(resetGeneralButton);
        styleButton(resetVideoButton);
        styleButton(resetAudioButton);
        styleButton(resetRolesButton);
        styleButton(resetSandboxButton);
        styleButton(resetCheatsButton);
        AssetStyles.applyThemeToContainer(this);
    }

    public static class SettingsDialog extends ZeroDialog {
        private final SettingsPanel settingsPanel;

        public SettingsDialog(MainFrame frame, Engine engine) {
            super(frame, LanguageStrings.UI_SETTINGS, AssetStyles.DEFAULT_DIALOG_SIZE);
            
            setLayout(new BorderLayout());
            
            settingsPanel = new SettingsPanel(frame, true);
            settingsPanel.loadSettings();
            
            add(settingsPanel, BorderLayout.CENTER);
        }

        @Override
        protected void refreshDialog() {
            settingsPanel.refreshTranslations();
        }

        @Override
        public void refreshTheme() {
            super.refreshTheme();
            settingsPanel.refreshTheme();
        }
    }
}
