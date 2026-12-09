package com.grimidk.formicempire.classes.interfaces.game.dialogs;

import com.grimidk.formicempire.classes.constants.Constant;
import com.grimidk.formicempire.classes.constants.critter.BugRole;
import com.grimidk.formicempire.classes.constants.critter.Species;
import com.grimidk.formicempire.classes.constants.critter.ant.AntClass;
import com.grimidk.formicempire.classes.constants.critter.ant.AntMod;
import com.grimidk.formicempire.classes.constants.critter.ant.AntModProfile;
import com.grimidk.formicempire.classes.constants.critter.ant.AntModSlot;
import com.grimidk.formicempire.classes.constants.critter.ant.AntRole;
import com.grimidk.formicempire.classes.constants.critter.ant.AntSpecies;
import com.grimidk.formicempire.classes.constants.dynasty.BattleLine;
import com.grimidk.formicempire.classes.constants.dynasty.Rank;
import com.grimidk.formicempire.classes.constants.misc.GameSpeed;
import com.grimidk.formicempire.classes.constants.unlocks.Upgrade;
import com.grimidk.formicempire.classes.constants.world.Biome;
import com.grimidk.formicempire.classes.constants.world.DisasterType;
import com.grimidk.formicempire.classes.constants.world.TimeOfDay;
import com.grimidk.formicempire.classes.constants.world.Weather;
import com.grimidk.formicempire.classes.entities.critter.Ant;
import com.grimidk.formicempire.classes.entities.dynasty.Colony;
import com.grimidk.formicempire.classes.entities.dynasty.Dynasty;
import com.grimidk.formicempire.classes.entities.dynasty.War;
import com.grimidk.formicempire.classes.entities.hunt.KnownHuntTarget;
import com.grimidk.formicempire.classes.entities.invasion.InvasionAlert;
import com.grimidk.formicempire.classes.entities.services.colony.AntModService;
import com.grimidk.formicempire.classes.entities.services.colony.ColonyMilitaryService;
import com.grimidk.formicempire.classes.entities.services.colony.HuntBattleState;
import com.grimidk.formicempire.classes.entities.services.colony.HuntCreatureCombatService;
import com.grimidk.formicempire.classes.entities.services.colony.HuntCreatureCombatService.TickOutcome;
import com.grimidk.formicempire.classes.entities.services.world.WarBattleState;
import com.grimidk.formicempire.classes.entities.services.world.WarCreatureCombatService;
import com.grimidk.formicempire.classes.entities.world.Hex;
import com.grimidk.formicempire.classes.infrasctructure.Engine;
import com.grimidk.formicempire.classes.infrasctructure.World;
import com.grimidk.formicempire.classes.infrasctructure.audio.SfxService;
import com.grimidk.formicempire.classes.infrasctructure.i18n.LanguageStrings;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameNumbers;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameUnlocks;
import com.grimidk.formicempire.classes.infrasctructure.registries.SoundEffects;
import com.grimidk.formicempire.classes.infrasctructure.util.GameRandom;
import com.grimidk.formicempire.classes.interfaces.MainFrame;
import com.grimidk.formicempire.classes.interfaces.menu.MenuChaoticCatalog;
import com.grimidk.formicempire.classes.interfaces.menu.MenuChaoticKind;
import com.grimidk.formicempire.classes.interfaces.ui.AssetStyles;
import com.grimidk.formicempire.classes.interfaces.ui.util.DiceRollResource;
import com.grimidk.formicempire.classes.interfaces.ui.util.InWindowDialog;
import com.grimidk.formicempire.classes.interfaces.ui.util.UiDialogUtils;
import com.grimidk.formicempire.classes.interfaces.ui.util.UiOptionPane;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GraphicsEnvironment;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Function;

public class BattleSimulatorDialog extends ZeroDialog {

    public enum BattleMode {
        BORDER(LanguageStrings.BATTLE_SIM_MODE_BORDER),
        HEX(LanguageStrings.BATTLE_SIM_MODE_HEX),
        FULL_STAGE(LanguageStrings.BATTLE_SIM_MODE_FULL_STAGE);

        private final String labelKey;

        BattleMode(String labelKey) {
            this.labelKey = labelKey;
        }

        public String getLabel() {
            return LanguageStrings.get(labelKey);
        }

        @Override
        public String toString() {
            return getLabel();
        }
    }

    public record UnitSpec(
            AntRole role,
            AntClass antClass,
            Upgrade roleUpgrade,
            BattleLine battleLine,
            Constant labelSource,
            int defaultCount,
            int maxCount) {
        public String displayName() {
            return labelSource != null ? labelSource.getName() : role.getName();
        }

        public ImageIcon icon() {
            return labelSource != null ? labelSource.getIcon() : role.getIcon();
        }
    }

    public record SideConfig(
            AntSpecies species,
            Biome biome,
            Map<AntRole, Integer> unitCounts,
            Set<Upgrade> upgrades,
            AntMod headMod,
            AntMod abdomenMod) {
        public SideConfig(
                AntSpecies species,
                Biome biome,
                Map<AntRole, Integer> unitCounts,
                Set<Upgrade> upgrades) {
            this(species, biome, unitCounts, upgrades, GameConstants.MOD_HEAD_NONE, GameConstants.MOD_ABDOMEN_NONE);
        }
    }

    public record SimulationConfig(
            BattleMode mode,
            boolean riverCrossing,
            SideConfig attacker,
            SideConfig defender,
            TimeOfDay timeOfDay,
            Weather weather,
            DisasterType disaster) {
        public SimulationConfig(
                BattleMode mode,
                boolean riverCrossing,
                SideConfig attacker,
                SideConfig defender) {
            this(mode, riverCrossing, attacker, defender,
                    GameConstants.TIME_DAY, GameConstants.WEATHER_CLEAR, null);
        }
    }

    public record CritterSimulationConfig(
            Biome biome,
            SideConfig army,
            Species critter,
            TimeOfDay timeOfDay,
            Weather weather,
            DisasterType disaster) {
        public CritterSimulationConfig(
                Biome biome,
                SideConfig army,
                Species critter) {
            this(biome, army, critter,
                    GameConstants.TIME_DAY, GameConstants.WEATHER_CLEAR, null);
        }
    }

    public record BuiltSimulation(
            World world,
            Dynasty attacker,
            Dynasty defender,
            Colony attackerColony,
            Colony defenderColony,
            War war) {
    }

    public static final class BuiltCritterSimulation {
        private final World world;
        private final Dynasty dynasty;
        private final Colony colony;
        private final Species critter;
        private final int battleId;
        private final HuntBattleViewPanel.BattleKind battleKind;
        private volatile TickOutcome finalOutcome = TickOutcome.CONTINUE;

        BuiltCritterSimulation(
                World world,
                Dynasty dynasty,
                Colony colony,
                Species critter,
                int battleId,
                HuntBattleViewPanel.BattleKind battleKind) {
            this.world = world;
            this.dynasty = dynasty;
            this.colony = colony;
            this.critter = critter;
            this.battleId = battleId;
            this.battleKind = battleKind;
        }

        public World world() {
            return world;
        }

        public Dynasty dynasty() {
            return dynasty;
        }

        public Colony colony() {
            return colony;
        }

        public Species critter() {
            return critter;
        }

        public int battleId() {
            return battleId;
        }

        public HuntBattleViewPanel.BattleKind battleKind() {
            return battleKind;
        }

        public HuntBattleState getBattleState() {
            return battleKind == HuntBattleViewPanel.BattleKind.INVASION
                    ? HuntCreatureCombatService.getInvasionState(colony, battleId)
                    : HuntCreatureCombatService.getState(colony, battleId);
        }

        public boolean isFinished() {
            return finalOutcome != TickOutcome.CONTINUE;
        }

        public TickOutcome getFinalOutcome() {
            return finalOutcome;
        }

        public TickOutcome tickHour() {
            if (isFinished()) {
                return finalOutcome;
            }
            if (world != null && colony != null) {
                HuntCreatureCombatService.syncAtmosphere(
                        getBattleState(), world, world.getHexOfColony(colony));
            }
            TickOutcome outcome = battleKind == HuntBattleViewPanel.BattleKind.INVASION
                    ? HuntCreatureCombatService.tickInvasion(colony, battleId)
                    : HuntCreatureCombatService.tick(colony, battleId);
            if (outcome != TickOutcome.CONTINUE) {
                finalOutcome = outcome;
                clear();
            }
            return outcome;
        }

        public void clear() {
            if (battleKind == HuntBattleViewPanel.BattleKind.INVASION) {
                HuntCreatureCombatService.clearInvasion(colony, battleId);
            } else {
                HuntCreatureCombatService.clear(colony, battleId);
            }
        }
    }

    record BattleRunResult(boolean completed, GameSpeed endingSpeed) {
    }

    public enum RankPreset {
        COLONY(GameConstants.RANK_COLONY),
        COUNTY(GameConstants.RANK_COUNTY),
        DUCHY(GameConstants.RANK_DUCHY),
        KINGDOM(GameConstants.RANK_KINGDOM),
        EMPIRE(GameConstants.RANK_EMPIRE),
        SUPER(GameConstants.RANK_SUPER),
        ULTRA(GameConstants.RANK_ULTRA),
        HYPER(GameConstants.RANK_HYPER),
        MEGA(GameConstants.RANK_MEGA),
        ULTIMATE(GameConstants.RANK_ULTIMATE),
        SUPREME(GameConstants.RANK_SUPREME),
        GIGA(GameConstants.RANK_GIGA);

        private final Rank rank;

        RankPreset(Rank rank) {
            this.rank = rank;
        }

        public Rank getRank() {
            return rank;
        }

        public ImageIcon getIcon() {
            return rank != null ? rank.getIcon() : null;
        }

        public String getLabel() {
            return rank != null ? rank.getName() : name();
        }
    }

    static final int TAB_ARMY_VS_ARMY = 0;
    static final int TAB_ARMY_VS_CRITTER = 1;

    private static final Biome[] SIMULATOR_BIOMES = new Biome[] {
            GameConstants.BIOME_PLAINS,
            GameConstants.BIOME_FOREST,
            GameConstants.BIOME_JUNGLE,
            GameConstants.BIOME_SWAMP,
            GameConstants.BIOME_DESERT,
            GameConstants.BIOME_TUNDRA,
            GameConstants.BIOME_TAIGA,
            GameConstants.BIOME_MOUNTAIN,
            GameConstants.BIOME_VOLCANIC,
            GameConstants.BIOME_URBAN,
            GameConstants.BIOME_BEACH,
            GameConstants.BIOME_CLIFFS,
            GameConstants.BIOME_WETLANDS,
            GameConstants.BIOME_MANGROVE,
            GameConstants.BIOME_PRAIRIE,
            GameConstants.BIOME_SAVANNA
    };

    private static final int DEFAULT_ROLE_MAX_COUNT = 5000;

    private static final List<UnitSpec> UNIT_SPECS = List.of(
            new UnitSpec(GameConstants.ROLE_WARRIOR, GameConstants.CLASS_SOLDIER, GameUnlocks.ROLE_WARRIOR,
                    GameConstants.BATTLE_LINE_INFANTRY, GameConstants.ROLE_WARRIOR, 20, DEFAULT_ROLE_MAX_COUNT),
            new UnitSpec(GameConstants.ROLE_DEFENDER, GameConstants.CLASS_SOLDIER, GameUnlocks.ROLE_DEFENDER,
                    GameConstants.BATTLE_LINE_INFANTRY, GameConstants.ROLE_DEFENDER, 10, DEFAULT_ROLE_MAX_COUNT),
            new UnitSpec(GameConstants.ROLE_BOMBER, GameConstants.CLASS_SOLDIER, GameUnlocks.ROLE_BOMBER,
                    GameConstants.BATTLE_LINE_INFANTRY, GameConstants.ROLE_BOMBER, 0, DEFAULT_ROLE_MAX_COUNT),
            new UnitSpec(GameConstants.ROLE_BRUTE, GameConstants.CLASS_MAJOR, GameUnlocks.ROLE_BRUTE,
                    GameConstants.BATTLE_LINE_INFANTRY, GameConstants.ROLE_BRUTE, 0, DEFAULT_ROLE_MAX_COUNT),
            new UnitSpec(GameConstants.ROLE_SIEGE, GameConstants.CLASS_MAJOR, GameUnlocks.ROLE_SIEGE,
                    GameConstants.BATTLE_LINE_INFANTRY, GameConstants.ROLE_SIEGE, 0, DEFAULT_ROLE_MAX_COUNT),
            new UnitSpec(GameConstants.ROLE_CAPTAIN, GameConstants.CLASS_PRINCESS, GameUnlocks.ROLE_CAPTAIN,
                    GameConstants.BATTLE_LINE_INFANTRY, GameConstants.ROLE_CAPTAIN, 0, DEFAULT_ROLE_MAX_COUNT),
            new UnitSpec(GameConstants.ROLE_MILITIA, GameConstants.CLASS_WORKER, GameUnlocks.ROLE_MILITIA,
                    GameConstants.BATTLE_LINE_INFANTRY, GameConstants.ROLE_MILITIA, 0, DEFAULT_ROLE_MAX_COUNT),
            new UnitSpec(GameConstants.ROLE_FORAGER, GameConstants.CLASS_WORKER, GameUnlocks.ROLE_FORAGER,
                    GameConstants.BATTLE_LINE_INFANTRY, GameConstants.CLASS_WORKER, 0, DEFAULT_ROLE_MAX_COUNT),
            new UnitSpec(GameConstants.ROLE_LAYER, GameConstants.CLASS_QUEEN, GameUnlocks.ROLE_LAYER,
                    GameConstants.BATTLE_LINE_INFANTRY, GameConstants.CLASS_QUEEN, 1, DEFAULT_ROLE_MAX_COUNT),
            new UnitSpec(GameConstants.ROLE_ARTILLERY, GameConstants.CLASS_MAJOR, GameUnlocks.ROLE_ARTILLERY,
                    GameConstants.BATTLE_LINE_ARTILLERY, GameConstants.ROLE_ARTILLERY, 5, DEFAULT_ROLE_MAX_COUNT),
            new UnitSpec(GameConstants.ROLE_POTTER, GameConstants.CLASS_WORKER, GameUnlocks.ROLE_POTTER,
                    GameConstants.BATTLE_LINE_ARTILLERY, GameConstants.ROLE_POTTER, 0, DEFAULT_ROLE_MAX_COUNT),
            new UnitSpec(GameConstants.ROLE_COMMANDER, GameConstants.CLASS_QUEEN, GameUnlocks.ROLE_COMMANDER,
                    GameConstants.BATTLE_LINE_ARTILLERY, GameConstants.ROLE_COMMANDER, 0, GameNumbers.COMMANDER_MAX_PER_COLONY),
            new UnitSpec(GameConstants.ROLE_AIR_SUPPORT, GameConstants.CLASS_PRINCESS, GameUnlocks.ROLE_AIR_SUPPORT,
                    GameConstants.BATTLE_LINE_AIR_SUPPORT, GameConstants.ROLE_AIR_SUPPORT, 0, DEFAULT_ROLE_MAX_COUNT),
            new UnitSpec(GameConstants.ROLE_AIR_BOMBER, GameConstants.CLASS_PRINCESS, GameUnlocks.ROLE_AIR_BOMBER,
                    GameConstants.BATTLE_LINE_AIR_SUPPORT, GameConstants.ROLE_AIR_BOMBER, 0, DEFAULT_ROLE_MAX_COUNT),
            new UnitSpec(GameConstants.ROLE_CARRIER, GameConstants.CLASS_MAJOR, GameUnlocks.ROLE_CARRIER,
                    GameConstants.BATTLE_LINE_INFANTRY, GameConstants.ROLE_CARRIER, 0, DEFAULT_ROLE_MAX_COUNT)
    );

    private static final List<Upgrade> COMBAT_UPGRADES = List.of(
            GameUnlocks.STAT_HEALTH_1,
            GameUnlocks.STAT_HEALTH_2,
            GameUnlocks.STAT_ATTACK_1,
            GameUnlocks.STAT_ATTACK_2,
            GameUnlocks.STAT_DEFENSE_1,
            GameUnlocks.STAT_DEFENSE_2,
            GameUnlocks.STAT_ATTACK_SPEED_1,
            GameUnlocks.STAT_RAFTING_1,
            GameUnlocks.STAT_RAFTING_2,
            GameUnlocks.ASSIMILATED_FIREVENOM,
            GameUnlocks.ASSIMILATED_DEADLYVENOM,
            GameUnlocks.SYNERGY_SUPER_VENOM,
            GameUnlocks.ASSIMILATED_FASTBITE,
            GameUnlocks.ASSIMILATED_JUMPING,
            GameUnlocks.ASSIMILATED_SWARMING,
            GameUnlocks.ASSIMILATED_HEATRESIST,
            GameUnlocks.ASSIMILATED_ACIDSPIT,
            GameUnlocks.ASSIMILATED_SELFDESTRUCT,
            GameUnlocks.SYNERGY_CORROSIVE_BOMBS,
            GameUnlocks.ASSIMILATED_RAFTING,
            GameUnlocks.ASSIMILATED_MEDIC
    );

    static List<Upgrade> getCombatUpgrades() {
        return COMBAT_UPGRADES;
    }

    static int getRoleMaxCount(AntRole role) {
        if (role == null) {
            return DEFAULT_ROLE_MAX_COUNT;
        }
        for (UnitSpec spec : UNIT_SPECS) {
            if (spec.role() == role) {
                return spec.maxCount();
            }
        }
        return DEFAULT_ROLE_MAX_COUNT;
    }

    private final MainFrame mainFrame;
    private final Engine engine;
    private final AntSpecies defaultAttackerSpecies;
    private final AntSpecies defaultDefenderSpecies;

    private final JTabbedPane modeTabs = new JTabbedPane();
    private final JComboBox<BattleMode> modeCombo = new JComboBox<>(BattleMode.values());
    private final JCheckBox riverCheckBox = new JCheckBox(LanguageStrings.get(LanguageStrings.BATTLE_SIM_RIVER));
    private final JComboBox<Biome> attackerBiomeCombo = new JComboBox<>(SIMULATOR_BIOMES);
    private final JComboBox<Biome> defenderBiomeCombo = new JComboBox<>(SIMULATOR_BIOMES);
    private final JComboBox<TimeOfDay> warTimeCombo = new JComboBox<>(
            GameConstants.getTimesOfDay().toArray(new TimeOfDay[0]));
    private final JComboBox<Weather> warWeatherCombo = new JComboBox<>(
            GameConstants.getWeathers().toArray(new Weather[0]));
    private final JComboBox<DisasterType> warDisasterCombo = new JComboBox<>(buildSimDisasterItems());
    private final SideConfigPanel attackerPanel;
    private final SideConfigPanel defenderPanel;
    private final JComboBox<Biome> critterBiomeCombo = new JComboBox<>(SIMULATOR_BIOMES);
    private final JComboBox<TimeOfDay> critterTimeCombo = new JComboBox<>(
            GameConstants.getTimesOfDay().toArray(new TimeOfDay[0]));
    private final JComboBox<Weather> critterWeatherCombo = new JComboBox<>(
            GameConstants.getWeathers().toArray(new Weather[0]));
    private final JComboBox<DisasterType> critterDisasterCombo = new JComboBox<>(buildSimDisasterItems());
    private final SideConfigPanel critterArmyPanel;
    private final CritterPickerPanel critterPickerPanel;
    private final JLabel warWinChanceLabel = new JLabel();
    private final JLabel critterWinChanceLabel = new JLabel();
    private final JLabel critterPartyLimitLabel = new JLabel();
    private final JButton resetDefaultsButton = new JButton(LanguageStrings.get(LanguageStrings.BATTLE_SIM_RESET_DEFAULTS));
    private final JButton copyAttackerToDefenderButton = new JButton(LanguageStrings.get(LanguageStrings.BATTLE_SIM_COPY_ATK_TO_DEF));
    private final JButton randomizeArmiesButton = new JButton(LanguageStrings.get(LanguageStrings.BATTLE_SIM_RANDOMIZE));
    private final JButton battleRushButton = new JButton(LanguageStrings.get(LanguageStrings.BATTLE_SIM_RUSH));
    private final JButton startBattleButton = new JButton(LanguageStrings.get(LanguageStrings.BATTLE_SIM_START));
    private final JButton closeButton = new JButton(LanguageStrings.get(LanguageStrings.UI_CLOSE));

    public BattleSimulatorDialog(Window owner, Engine engine) {
        super(owner, LanguageStrings.UI_BATTLE_SIMULATOR, new Dimension(1180, 780));
        this.mainFrame = InWindowDialog.resolveMainFrame(owner);
        this.engine = engine;
        setFillParent(true);

        List<AntSpecies> allSpecies = GameConstants.getSpecies();
        this.defaultAttackerSpecies = GameConstants.SPECIES_OMNI;
        this.defaultDefenderSpecies = allSpecies.size() > 1 ? allSpecies.get(1) : this.defaultAttackerSpecies;
        attackerPanel = new SideConfigPanel(
                LanguageStrings.get(LanguageStrings.BATTLE_SIM_ATTACKER), this.defaultAttackerSpecies);
        defenderPanel = new SideConfigPanel(
                LanguageStrings.get(LanguageStrings.BATTLE_SIM_DEFENDER), this.defaultDefenderSpecies);
        critterArmyPanel = new SideConfigPanel(
                LanguageStrings.get(LanguageStrings.BATTLE_SIM_ARMY), this.defaultAttackerSpecies);
        critterPickerPanel = new CritterPickerPanel(LanguageStrings.get(LanguageStrings.BATTLE_SIM_CRITTER));

        buildLayout();
        southPanel.removeAll();
        southPanel.setLayout(new BorderLayout(10, 0));
        southPanel.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
        randomizeArmiesButton.setIcon(DiceRollResource.getFaceIcon(DiceRollResource.faceAtStep(0), 16));
        randomizeArmiesButton.setIconTextGap(6);

        JPanel actionButtonsPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        actionButtonsPanel.setOpaque(false);
        AssetStyles.styleButton(resetDefaultsButton);
        AssetStyles.styleButton(copyAttackerToDefenderButton);
        AssetStyles.styleButton(randomizeArmiesButton);
        AssetStyles.styleButton(battleRushButton);
        AssetStyles.styleButton(startBattleButton);
        actionButtonsPanel.add(resetDefaultsButton);
        actionButtonsPanel.add(copyAttackerToDefenderButton);
        actionButtonsPanel.add(randomizeArmiesButton);
        actionButtonsPanel.add(battleRushButton);
        actionButtonsPanel.add(startBattleButton);

        JPanel closeButtonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        closeButtonPanel.setOpaque(false);
        AssetStyles.styleButton(closeButton);
        closeButton.setToolTipText(LanguageStrings.get(LanguageStrings.UI_BACK_TO_MENU));
        closeButton.addActionListener(e -> requestClose());
        closeButtonPanel.add(closeButton);

        southPanel.add(actionButtonsPanel, BorderLayout.CENTER);
        southPanel.add(closeButtonPanel, BorderLayout.EAST);

        resetDefaultsButton.addActionListener(e -> onResetDefaults());
        copyAttackerToDefenderButton.addActionListener(e -> copyAttackerToDefender());
        randomizeArmiesButton.addActionListener(e -> onRandomize());
        battleRushButton.addActionListener(e -> launchBattleRush());
        startBattleButton.addActionListener(e -> launchBattle());
        modeTabs.addChangeListener(e -> syncButtonsForActiveTab());
        modeCombo.addActionListener(e -> updateWarPreview());
        riverCheckBox.addActionListener(e -> updateWarPreview());
        attackerBiomeCombo.addActionListener(e -> updateWarPreview());
        defenderBiomeCombo.addActionListener(e -> updateWarPreview());
        warTimeCombo.addActionListener(e -> updateWarPreview());
        warWeatherCombo.addActionListener(e -> updateWarPreview());
        warDisasterCombo.addActionListener(e -> updateWarPreview());
        attackerPanel.setOnConfigChanged(this::updateWarPreview);
        defenderPanel.setOnConfigChanged(this::updateWarPreview);
        critterBiomeCombo.addActionListener(e -> updateCritterPreview());
        critterTimeCombo.addActionListener(e -> updateCritterPreview());
        critterWeatherCombo.addActionListener(e -> updateCritterPreview());
        critterDisasterCombo.addActionListener(e -> updateCritterPreview());
        critterArmyPanel.setOnConfigChanged(this::updateCritterPreview);
        critterPickerPanel.setOnSelectionChanged(this::updateCritterPreview);
        syncButtonsForActiveTab();
        updateWarPreview();
        updateCritterPreview();

        UiDialogUtils.prepareDialog(this, owner);
    }

    JButton getCloseButton() {
        return closeButton;
    }

    JButton getCopyAttackerToDefenderButton() {
        return copyAttackerToDefenderButton;
    }

    int getSelectedTabIndex() {
        return modeTabs.getSelectedIndex();
    }

    void selectTab(int index) {
        modeTabs.setSelectedIndex(index);
        syncButtonsForActiveTab();
    }

    private boolean isCritterTabSelected() {
        return modeTabs.getSelectedIndex() == TAB_ARMY_VS_CRITTER;
    }

    private void syncButtonsForActiveTab() {
        copyAttackerToDefenderButton.setVisible(!isCritterTabSelected());
        southPanel.revalidate();
        southPanel.repaint();
    }

    @Override
    protected boolean shouldDelegateEscapeToGamePanel() {
        return false;
    }

    @Override
    public void showDialog() {
        refreshDialog();
        disableFocusTraversal(this);
        if (mainFrame != null) {
            mainFrame.applyGameCursors(this);
        }
        setVisible(true);
    }

    @Override
    protected void refreshDialog() {
        riverCheckBox.setText(LanguageStrings.get(LanguageStrings.BATTLE_SIM_RIVER));
        resetDefaultsButton.setText(LanguageStrings.get(LanguageStrings.BATTLE_SIM_RESET_DEFAULTS));
        copyAttackerToDefenderButton.setText(LanguageStrings.get(LanguageStrings.BATTLE_SIM_COPY_ATK_TO_DEF));
        randomizeArmiesButton.setText(LanguageStrings.get(LanguageStrings.BATTLE_SIM_RANDOMIZE));
        battleRushButton.setText(LanguageStrings.get(LanguageStrings.BATTLE_SIM_RUSH));
        startBattleButton.setText(LanguageStrings.get(LanguageStrings.BATTLE_SIM_START));
        closeButton.setText(LanguageStrings.get(LanguageStrings.UI_CLOSE));
        closeButton.setToolTipText(LanguageStrings.get(LanguageStrings.UI_BACK_TO_MENU));
        attackerPanel.setTitle(LanguageStrings.get(LanguageStrings.BATTLE_SIM_ATTACKER));
        defenderPanel.setTitle(LanguageStrings.get(LanguageStrings.BATTLE_SIM_DEFENDER));
        attackerPanel.refreshTranslations();
        defenderPanel.refreshTranslations();
        critterArmyPanel.setTitle(LanguageStrings.get(LanguageStrings.BATTLE_SIM_ARMY));
        critterArmyPanel.refreshTranslations();
        critterPickerPanel.setTitle(LanguageStrings.get(LanguageStrings.BATTLE_SIM_CRITTER));
        critterPickerPanel.refreshTranslations();
        if (modeTabs.getTabCount() > TAB_ARMY_VS_CRITTER) {
            modeTabs.setTitleAt(TAB_ARMY_VS_ARMY, LanguageStrings.get(LanguageStrings.BATTLE_SIM_TAB_ARMY_VS_ARMY));
            modeTabs.setTitleAt(TAB_ARMY_VS_CRITTER, LanguageStrings.get(LanguageStrings.BATTLE_SIM_TAB_ARMY_VS_CRITTER));
        }
        syncButtonsForActiveTab();
        updateWarPreview();
        updateCritterPreview();
    }

    private void onResetDefaults() {
        if (isCritterTabSelected()) {
            resetCritterToDefaults();
        } else {
            resetToDefaults();
        }
    }

    private void onRandomize() {
        if (isCritterTabSelected()) {
            randomizeCritterBattle();
        } else {
            randomizeArmies();
        }
    }

    void randomizeArmies() {
        BattleMode[] modes = BattleMode.values();
        modeCombo.setSelectedItem(modes[GameRandom.nextInt(modes.length)]);
        riverCheckBox.setSelected(GameRandom.nextBoolean());
        Biome atkBiome = SIMULATOR_BIOMES[GameRandom.nextInt(SIMULATOR_BIOMES.length)];
        Biome defBiome = SIMULATOR_BIOMES[GameRandom.nextInt(SIMULATOR_BIOMES.length)];
        attackerBiomeCombo.setSelectedItem(atkBiome);
        defenderBiomeCombo.setSelectedItem(defBiome);
        warTimeCombo.setSelectedItem(pickRandomSimTimeOfDay());
        warWeatherCombo.setSelectedItem(pickRandomValidSimWeather(MenuChaoticKind.BATTLE, atkBiome, defBiome));
        warDisasterCombo.setSelectedItem(pickRandomValidSimDisaster(MenuChaoticKind.BATTLE, atkBiome, defBiome));
        List<AntSpecies> allSpecies = GameConstants.getSpecies();
        attackerPanel.randomize(allSpecies);
        defenderPanel.randomize(allSpecies);
        DiceRollResource.triggerRollAnimation(randomizeArmiesButton, 16);
    }

    void randomizeCritterBattle() {
        Biome biome = SIMULATOR_BIOMES[GameRandom.nextInt(SIMULATOR_BIOMES.length)];
        critterBiomeCombo.setSelectedItem(biome);
        critterArmyPanel.randomize(GameConstants.getSpecies());
        critterPickerPanel.randomize();
        Species critter = critterPickerPanel.getSelectedCritter();
        MenuChaoticKind kind = critter != null && critter.hasBugRole(BugRole.INVASION)
                ? MenuChaoticKind.INVASION
                : MenuChaoticKind.HUNT;
        critterTimeCombo.setSelectedItem(pickRandomSimTimeOfDay());
        critterWeatherCombo.setSelectedItem(pickRandomValidSimWeather(kind, biome, null));
        critterDisasterCombo.setSelectedItem(pickRandomValidSimDisaster(kind, biome, null));
        DiceRollResource.triggerRollAnimation(randomizeArmiesButton, 16);
    }

    void resetToDefaults() {
        modeCombo.setSelectedItem(BattleMode.FULL_STAGE);
        riverCheckBox.setSelected(false);
        attackerBiomeCombo.setSelectedItem(GameConstants.BIOME_PLAINS);
        defenderBiomeCombo.setSelectedItem(GameConstants.BIOME_PLAINS);
        warTimeCombo.setSelectedItem(GameConstants.TIME_DAY);
        warWeatherCombo.setSelectedItem(GameConstants.WEATHER_CLEAR);
        warDisasterCombo.setSelectedItem(null);
        attackerPanel.resetToDefaults();
        defenderPanel.resetToDefaults();
    }

    void resetCritterToDefaults() {
        critterBiomeCombo.setSelectedItem(GameConstants.BIOME_PLAINS);
        critterTimeCombo.setSelectedItem(GameConstants.TIME_DAY);
        critterWeatherCombo.setSelectedItem(GameConstants.WEATHER_CLEAR);
        critterDisasterCombo.setSelectedItem(null);
        critterArmyPanel.resetToDefaults();
        critterPickerPanel.resetToDefaults();
    }

    void copyAttackerToDefender() {
        Biome atkBiome = (Biome) attackerBiomeCombo.getSelectedItem();
        defenderBiomeCombo.setSelectedItem(atkBiome);
        defenderPanel.applyConfig(attackerPanel.readSideConfig(atkBiome));
    }

    private void buildLayout() {
        AssetStyles.styleTabbedPane(modeTabs);
        modeTabs.addTab(
                LanguageStrings.get(LanguageStrings.BATTLE_SIM_TAB_ARMY_VS_ARMY),
                buildArmyVsArmyTab());
        modeTabs.addTab(
                LanguageStrings.get(LanguageStrings.BATTLE_SIM_TAB_ARMY_VS_CRITTER),
                buildArmyVsCritterTab());
        add(modeTabs, BorderLayout.CENTER);
    }

    private JPanel buildArmyVsArmyTab() {
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBackground(AssetStyles.UI_BG_PRIMARY);
        root.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        JPanel conditionsPanel = new JPanel();
        conditionsPanel.setLayout(new BoxLayout(conditionsPanel, BoxLayout.Y_AXIS));
        conditionsPanel.setBackground(AssetStyles.UI_BG_SECONDARY);
        conditionsPanel.setBorder(BorderFactory.createCompoundBorder(
                AssetStyles.INTERNAL_BORDER,
                BorderFactory.createEmptyBorder(4, 10, 4, 10)));

        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 2));
        row1.setOpaque(false);

        JLabel modeLabel = new JLabel(LanguageStrings.get(LanguageStrings.BATTLE_SIM_MODE) + ":");
        modeLabel.setFont(AssetStyles.FONT_BOLD);
        modeLabel.setForeground(AssetStyles.FONT_COLOR_HEADER);
        AssetStyles.styleComboBox(modeCombo);
        modeCombo.setSelectedItem(BattleMode.FULL_STAGE);

        AssetStyles.styleCheckBox(riverCheckBox);

        JLabel atkBiomeLabel = new JLabel(LanguageStrings.get(LanguageStrings.BATTLE_SIM_ATTACKER)
                + " " + LanguageStrings.get(LanguageStrings.BATTLE_SIM_BIOME) + ":");
        atkBiomeLabel.setFont(AssetStyles.FONT_BOLD);
        atkBiomeLabel.setForeground(AssetStyles.FONT_COLOR);
        configureBiomeCombo(attackerBiomeCombo);

        JLabel defBiomeLabel = new JLabel(LanguageStrings.get(LanguageStrings.BATTLE_SIM_DEFENDER)
                + " " + LanguageStrings.get(LanguageStrings.BATTLE_SIM_BIOME) + ":");
        defBiomeLabel.setFont(AssetStyles.FONT_BOLD);
        defBiomeLabel.setForeground(AssetStyles.FONT_COLOR);
        configureBiomeCombo(defenderBiomeCombo);

        row1.add(modeLabel);
        row1.add(modeCombo);
        row1.add(riverCheckBox);
        row1.add(atkBiomeLabel);
        row1.add(attackerBiomeCombo);
        row1.add(defBiomeLabel);
        row1.add(defenderBiomeCombo);

        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 2));
        row2.setOpaque(false);

        JLabel warTimeLabel = new JLabel(LanguageStrings.get(LanguageStrings.HELP_TIME_DAY) + ":");
        warTimeLabel.setFont(AssetStyles.FONT_BOLD);
        warTimeLabel.setForeground(AssetStyles.FONT_COLOR);
        configureConstantCombo(warTimeCombo, GameConstants.TIME_DAY, null);

        JLabel warWeatherLabel = new JLabel(LanguageStrings.get(LanguageStrings.CHEAT_WEATHER_LABEL));
        warWeatherLabel.setFont(AssetStyles.FONT_BOLD);
        warWeatherLabel.setForeground(AssetStyles.FONT_COLOR);
        configureConstantCombo(warWeatherCombo, GameConstants.WEATHER_CLEAR, null);

        JLabel warDisasterLabel = new JLabel(LanguageStrings.get(LanguageStrings.CHEAT_DISASTER_LABEL));
        warDisasterLabel.setFont(AssetStyles.FONT_BOLD);
        warDisasterLabel.setForeground(AssetStyles.FONT_COLOR);
        configureConstantCombo(warDisasterCombo, null, LanguageStrings.get(LanguageStrings.CHEAT_DISASTER_NONE));

        warWinChanceLabel.setFont(AssetStyles.FONT_BOLD);
        warWinChanceLabel.setForeground(AssetStyles.FONT_COLOR_HIGHLIGHT);

        row2.add(warTimeLabel);
        row2.add(warTimeCombo);
        row2.add(warWeatherLabel);
        row2.add(warWeatherCombo);
        row2.add(warDisasterLabel);
        row2.add(warDisasterCombo);
        row2.add(Box.createHorizontalStrut(6));
        row2.add(warWinChanceLabel);

        conditionsPanel.add(row1);
        conditionsPanel.add(row2);

        JPanel sidesPanel = new JPanel(new GridLayout(1, 2, 12, 0));
        sidesPanel.setOpaque(false);
        sidesPanel.add(attackerPanel);
        sidesPanel.add(defenderPanel);

        root.add(conditionsPanel, BorderLayout.NORTH);
        root.add(sidesPanel, BorderLayout.CENTER);
        return root;
    }

    private JPanel buildArmyVsCritterTab() {
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBackground(AssetStyles.UI_BG_PRIMARY);
        root.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        JPanel conditionsPanel = new JPanel();
        conditionsPanel.setLayout(new BoxLayout(conditionsPanel, BoxLayout.Y_AXIS));
        conditionsPanel.setBackground(AssetStyles.UI_BG_SECONDARY);
        conditionsPanel.setBorder(BorderFactory.createCompoundBorder(
                AssetStyles.INTERNAL_BORDER,
                BorderFactory.createEmptyBorder(4, 10, 4, 10)));

        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 2));
        row1.setOpaque(false);

        JLabel biomeLabel = new JLabel(LanguageStrings.get(LanguageStrings.BATTLE_SIM_BIOME) + ":");
        biomeLabel.setFont(AssetStyles.FONT_BOLD);
        biomeLabel.setForeground(AssetStyles.FONT_COLOR_HEADER);
        configureBiomeCombo(critterBiomeCombo);

        critterPartyLimitLabel.setFont(AssetStyles.FONT_BOLD);
        critterPartyLimitLabel.setForeground(AssetStyles.FONT_COLOR);
        critterWinChanceLabel.setFont(AssetStyles.FONT_BOLD);
        critterWinChanceLabel.setForeground(AssetStyles.FONT_COLOR_HIGHLIGHT);

        row1.add(biomeLabel);
        row1.add(critterBiomeCombo);
        row1.add(Box.createHorizontalStrut(8));
        row1.add(critterPartyLimitLabel);
        row1.add(Box.createHorizontalStrut(8));
        row1.add(critterWinChanceLabel);

        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 2));
        row2.setOpaque(false);

        JLabel critterTimeLabel = new JLabel(LanguageStrings.get(LanguageStrings.HELP_TIME_DAY) + ":");
        critterTimeLabel.setFont(AssetStyles.FONT_BOLD);
        critterTimeLabel.setForeground(AssetStyles.FONT_COLOR);
        configureConstantCombo(critterTimeCombo, GameConstants.TIME_DAY, null);

        JLabel critterWeatherLabel = new JLabel(LanguageStrings.get(LanguageStrings.CHEAT_WEATHER_LABEL));
        critterWeatherLabel.setFont(AssetStyles.FONT_BOLD);
        critterWeatherLabel.setForeground(AssetStyles.FONT_COLOR);
        configureConstantCombo(critterWeatherCombo, GameConstants.WEATHER_CLEAR, null);

        JLabel critterDisasterLabel = new JLabel(LanguageStrings.get(LanguageStrings.CHEAT_DISASTER_LABEL));
        critterDisasterLabel.setFont(AssetStyles.FONT_BOLD);
        critterDisasterLabel.setForeground(AssetStyles.FONT_COLOR);
        configureConstantCombo(critterDisasterCombo, null, LanguageStrings.get(LanguageStrings.CHEAT_DISASTER_NONE));

        row2.add(critterTimeLabel);
        row2.add(critterTimeCombo);
        row2.add(critterWeatherLabel);
        row2.add(critterWeatherCombo);
        row2.add(critterDisasterLabel);
        row2.add(critterDisasterCombo);

        conditionsPanel.add(row1);
        conditionsPanel.add(row2);

        JPanel sidesPanel = new JPanel(new GridLayout(1, 2, 12, 0));
        sidesPanel.setOpaque(false);
        sidesPanel.add(critterArmyPanel);
        sidesPanel.add(critterPickerPanel);

        root.add(conditionsPanel, BorderLayout.NORTH);
        root.add(sidesPanel, BorderLayout.CENTER);
        return root;
    }

    private void launchBattle() {
        if (isCritterTabSelected()) {
            runSingleCritterBattle(true, null, true);
        } else {
            runSingleBattle(true, null, true);
        }
    }

    private void launchBattleRush() {
        if (isCritterTabSelected()) {
            runBattleRush(engine, this::isDialogAlive, startingSpeed -> {
                randomizeCritterBattle();
                return runSingleCritterBattle(false, startingSpeed, false);
            });
        } else {
            runBattleRush(engine, this::isDialogAlive, startingSpeed -> {
                randomizeArmies();
                return runSingleBattle(false, startingSpeed, false);
            });
        }
    }

    static void runBattleRush(
            Engine engine,
            BooleanSupplier keepGoing,
            Function<GameSpeed, BattleRunResult> battleRunner) {
        GameSpeed initialSpeed = engine != null ? engine.getSpeed() : null;
        GameSpeed currentSpeed = initialSpeed;
        try {
            while (keepGoing != null && keepGoing.getAsBoolean()) {
                BattleRunResult result = battleRunner.apply(currentSpeed);
                if (result != null && result.endingSpeed() != null) {
                    currentSpeed = result.endingSpeed();
                }
                if (result == null || !result.completed()) {
                    break;
                }
            }
        } finally {
            if (engine != null && initialSpeed != null) {
                engine.setSpeed(initialSpeed);
            }
        }
    }

    private BattleRunResult runSingleBattle(
            boolean showOutcomeFanfare,
            GameSpeed startingSpeed,
            boolean restoreSpeedAfterBattle) {
        SimulationConfig config = buildConfigFromUi();
        BuiltSimulation sim = buildSimulation(config);

        World previousWorld = engine != null ? engine.getWorld() : null;
        boolean previousPaused = engine == null || engine.isPaused();
        GameSpeed previousSpeed = engine != null ? engine.getSpeed() : GameConstants.SPEED_NORMAL;
        GameSpeed endingSpeed = startingSpeed != null ? startingSpeed : previousSpeed;

        if (engine != null) {
            engine.getGlobalStatsService().recordSimulatorBattleRun();
            engine.flushGlobalStats();
            engine.pauseEngine();
            engine.getSema().acquireUninterruptibly();
            try {
                engine.setWorld(sim.world());
                if (startingSpeed != null) {
                    engine.setSpeed(startingSpeed);
                }
            } finally {
                engine.getSema().release();
            }
        }

        WarBattleDialog battleDialog = new WarBattleDialog(this, sim.war(), engine);
        Runnable simTickListener = () -> {
            pinSimAtmosphere(
                    sim.world(),
                    sim.world().getHexOfColony(sim.defenderColony()),
                    sim.world().getHexOfColony(sim.attackerColony()),
                    config.timeOfDay(),
                    config.weather(),
                    config.disaster());
            WarBattleState activeState = WarCreatureCombatService.getState(sim.war());
            if (activeState != null) {
                Weather effectiveW = config.weather() != null ? config.weather() : GameConstants.WEATHER_CLEAR;
                activeState.setAtmosphere(effectiveW, config.disaster());
            }
            if (config.mode() == BattleMode.BORDER
                    && sim.war().isActive()
                    && sim.war().getStagePhase() != GameConstants.WAR_STAGE_ACTIVE_CLASH) {
                int winnerId = sim.war().getStageAttackerDynastyId();
                WarCreatureCombatService.clear(sim.war());
                sim.world().getWarService().concludeWar(sim.war(), winnerId, LanguageStrings.WAR_CONCLUSION_DEFEAT);
            }
            SwingUtilities.invokeLater(() -> {
                if (battleDialog.isDialogAlive()) {
                    battleDialog.liveUpdate();
                }
            });
        };

        if (engine != null) {
            engine.addTickListener(simTickListener);
            if (engine.getState() == Thread.State.NEW) {
                engine.start();
            }
            engine.resumeEngine();
        }

        boolean battleCompleted = false;
        try {
            battleDialog.showDialog();
            battleCompleted = !sim.war().isActive();
        } finally {
            if (battleDialog.isDialogAlive()) {
                battleDialog.dispose();
            }
            if (engine != null) {
                engine.pauseEngine();
                endingSpeed = engine.getSpeed();
                engine.removeTickListener(simTickListener);
                engine.getSema().acquireUninterruptibly();
                try {
                    WarCreatureCombatService.clear(sim.war());
                    engine.setWorld(previousWorld);
                } finally {
                    engine.getSema().release();
                }
                if (restoreSpeedAfterBattle && previousSpeed != null) {
                    engine.setSpeed(previousSpeed);
                }
                if (!previousPaused && previousWorld != null) {
                    engine.resumeEngine();
                }
            } else {
                WarCreatureCombatService.clear(sim.war());
            }
        }
        if (battleCompleted && showOutcomeFanfare) {
            showBattleOutcomeFanfare(sim);
        }
        return new BattleRunResult(battleCompleted, endingSpeed);
    }

    private void showBattleOutcomeFanfare(BuiltSimulation sim) {
        if (sim == null || sim.war() == null) {
            return;
        }
        SfxService.play(SoundEffects.ASSIMILATION);
        int winnerId = sim.war().getWinnerDynastyId();
        String headline;
        ImageIcon winnerIcon = null;
        if (winnerId == sim.attacker().getId()) {
            String sideLabel = LanguageStrings.get(LanguageStrings.BATTLE_SIM_ATTACKER)
                    + " (" + sim.attacker().getSpecies().getName() + ")";
            headline = LanguageStrings.format(LanguageStrings.BATTLE_SIM_VICTORY_FMT, sideLabel);
            winnerIcon = sim.attacker().getSpecies().getIcon();
        } else if (winnerId == sim.defender().getId()) {
            String sideLabel = LanguageStrings.get(LanguageStrings.BATTLE_SIM_DEFENDER)
                    + " (" + sim.defender().getSpecies().getName() + ")";
            headline = LanguageStrings.format(LanguageStrings.BATTLE_SIM_VICTORY_FMT, sideLabel);
            winnerIcon = sim.defender().getSpecies().getIcon();
        } else {
            headline = LanguageStrings.get(LanguageStrings.BATTLE_SIM_DRAW);
        }

        JLabel messageLabel = new JLabel(headline);
        messageLabel.setFont(AssetStyles.FONT_BOLD);
        messageLabel.setForeground(AssetStyles.FONT_COLOR_HEADER);
        UiOptionPane.showOptionDialog(
                this,
                messageLabel,
                LanguageStrings.get(LanguageStrings.BATTLE_SIM_VICTORY_TITLE),
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.INFORMATION_MESSAGE,
                winnerIcon,
                new Object[] { LanguageStrings.get(LanguageStrings.UI_OK) },
                LanguageStrings.get(LanguageStrings.UI_OK));
    }

    private BattleRunResult runSingleCritterBattle(
            boolean showOutcomeFanfare,
            GameSpeed startingSpeed,
            boolean restoreSpeedAfterBattle) {
        CritterSimulationConfig config = buildCritterConfigFromUi();
        BuiltCritterSimulation sim = buildCritterSimulation(config);

        World previousWorld = engine != null ? engine.getWorld() : null;
        boolean previousPaused = engine == null || engine.isPaused();
        GameSpeed previousSpeed = engine != null ? engine.getSpeed() : GameConstants.SPEED_NORMAL;
        GameSpeed endingSpeed = startingSpeed != null ? startingSpeed : previousSpeed;

        if (engine != null) {
            engine.getGlobalStatsService().recordSimulatorBattleRun();
            engine.flushGlobalStats();
            engine.pauseEngine();
            engine.getSema().acquireUninterruptibly();
            try {
                engine.setWorld(sim.world());
                if (startingSpeed != null) {
                    engine.setSpeed(startingSpeed);
                }
            } finally {
                engine.getSema().release();
            }
        }

        HuntBattleDialog battleDialog = new HuntBattleDialog(
                this,
                sim.colony(),
                engine,
                sim.battleId(),
                sim.battleKind(),
                Dialog.ModalityType.DOCUMENT_MODAL);
        Runnable hourTickListener = () -> {
            pinSimAtmosphere(
                    sim.world(),
                    sim.world().getHexOfColony(sim.colony()),
                    null,
                    config.timeOfDay(),
                    config.weather(),
                    config.disaster());
            TickOutcome outcome = sim.tickHour();
            if (outcome != TickOutcome.CONTINUE) {
                SwingUtilities.invokeLater(() -> {
                    if (battleDialog.isDialogAlive()) {
                        battleDialog.liveUpdate();
                    }
                });
            }
        };
        Runnable minuteTickListener = () -> SwingUtilities.invokeLater(() -> {
            if (battleDialog.isDialogAlive()) {
                battleDialog.liveUpdate();
            }
        });

        if (engine != null) {
            engine.addHourTickListener(hourTickListener);
            engine.addTickListener(minuteTickListener);
            if (engine.getState() == Thread.State.NEW) {
                engine.start();
            }
            engine.resumeEngine();
        }

        boolean battleCompleted = false;
        try {
            battleDialog.showDialog();
            battleCompleted = sim.isFinished();
        } finally {
            if (battleDialog.isDialogAlive()) {
                battleDialog.dispose();
            }
            if (engine != null) {
                engine.pauseEngine();
                endingSpeed = engine.getSpeed();
                engine.removeHourTickListener(hourTickListener);
                engine.removeTickListener(minuteTickListener);
                engine.getSema().acquireUninterruptibly();
                try {
                    sim.clear();
                    engine.setWorld(previousWorld);
                } finally {
                    engine.getSema().release();
                }
                if (restoreSpeedAfterBattle && previousSpeed != null) {
                    engine.setSpeed(previousSpeed);
                }
                if (!previousPaused && previousWorld != null) {
                    engine.resumeEngine();
                }
            } else {
                sim.clear();
            }
        }
        if (battleCompleted && showOutcomeFanfare) {
            showCritterBattleOutcomeFanfare(sim);
        }
        return new BattleRunResult(battleCompleted, endingSpeed);
    }

    private void showCritterBattleOutcomeFanfare(BuiltCritterSimulation sim) {
        if (sim == null) {
            return;
        }
        SfxService.play(SoundEffects.ASSIMILATION);
        TickOutcome outcome = sim.getFinalOutcome();
        String headline;
        ImageIcon winnerIcon = null;
        if (outcome == TickOutcome.HUNTERS_WIN) {
            String sideLabel = LanguageStrings.get(LanguageStrings.BATTLE_SIM_ARMY)
                    + " (" + sim.dynasty().getSpecies().getName() + ")";
            headline = LanguageStrings.format(LanguageStrings.BATTLE_SIM_VICTORY_FMT, sideLabel);
            winnerIcon = sim.dynasty().getSpecies().getIcon();
        } else if (outcome == TickOutcome.BUG_WINS) {
            String sideLabel = LanguageStrings.get(LanguageStrings.BATTLE_SIM_CRITTER)
                    + " (" + sim.critter().getName() + ")";
            headline = LanguageStrings.format(LanguageStrings.BATTLE_SIM_VICTORY_FMT, sideLabel);
            winnerIcon = sim.critter().getIcon();
        } else {
            headline = LanguageStrings.get(LanguageStrings.BATTLE_SIM_DRAW);
        }

        JLabel messageLabel = new JLabel(headline);
        messageLabel.setFont(AssetStyles.FONT_BOLD);
        messageLabel.setForeground(AssetStyles.FONT_COLOR_HEADER);
        UiOptionPane.showOptionDialog(
                this,
                messageLabel,
                LanguageStrings.get(LanguageStrings.BATTLE_SIM_VICTORY_TITLE),
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.INFORMATION_MESSAGE,
                winnerIcon,
                new Object[] { LanguageStrings.get(LanguageStrings.UI_OK) },
                LanguageStrings.get(LanguageStrings.UI_OK));
    }

    JLabel getWarWinChanceLabel() {
        return warWinChanceLabel;
    }

    JLabel getCritterWinChanceLabel() {
        return critterWinChanceLabel;
    }

    JLabel getCritterPartyLimitLabel() {
        return critterPartyLimitLabel;
    }

    void applyAttackerRankPreset(RankPreset preset) {
        attackerPanel.applyRankPreset(preset);
    }

    void applyDefenderRankPreset(RankPreset preset) {
        defenderPanel.applyRankPreset(preset);
    }

    void applyCritterArmyRankPreset(RankPreset preset) {
        critterArmyPanel.applyRankPreset(preset);
    }

    Map<RankPreset, JButton> getAttackerRankPresetButtons() {
        return Map.copyOf(attackerPanel.rankPresetButtons);
    }

    private void updateWarPreview() {
        float winChance = estimateArmyWinChance(buildConfigFromUi());
        warWinChanceLabel.setText(LanguageStrings.format(
                LanguageStrings.BATTLE_SIM_ATTACKER_WIN_CHANCE_FMT, Math.round(winChance * 100f)));
    }

    private void updateCritterPreview() {
        CritterSimulationConfig cfg = buildCritterConfigFromUi();
        int totalUnits = countConfiguredUnits(cfg.army());
        int partyCap = computeCritterPartyCap(cfg.army());
        critterPartyLimitLabel.setText(LanguageStrings.format(
                LanguageStrings.HUNT_PARTY_LIMIT_FMT,
                AssetStyles.formatNumber(totalUnits),
                AssetStyles.formatNumber(partyCap)));
        critterPartyLimitLabel.setForeground(
                totalUnits > partyCap ? AssetStyles.FONT_COLOR_WARNING : AssetStyles.FONT_COLOR);
        float winChance = estimateCritterWinChance(cfg);
        critterWinChanceLabel.setText(LanguageStrings.format(
                LanguageStrings.HUNT_WIN_CHANCE_FMT, Math.round(winChance * 100f)));
    }

    public static SideConfig buildPresetConfig(RankPreset preset, AntSpecies species, Biome biome) {
        AntSpecies resolvedSpecies = species != null ? species : GameConstants.SPECIES_OMNI;
        Map<AntRole, Integer> counts = new LinkedHashMap<>();
        Set<Upgrade> upgrades = new LinkedHashSet<>(resolvedSpecies.getBaseUpgrades());
        AntMod headMod = GameConstants.MOD_HEAD_NONE;
        AntMod abdomenMod = GameConstants.MOD_ABDOMEN_NONE;

        for (AntMod mod : GameConstants.getModsForSlot(AntModSlot.HEAD)) {
            if (!mod.isNone() && mod.getRequiredUpgrade() != null
                    && resolvedSpecies.getBaseUpgrades().contains(mod.getRequiredUpgrade())) {
                headMod = mod;
                break;
            }
        }
        for (AntMod mod : GameConstants.getModsForSlot(AntModSlot.ABDOMEN)) {
            if (!mod.isNone() && mod.getRequiredUpgrade() != null
                    && resolvedSpecies.getBaseUpgrades().contains(mod.getRequiredUpgrade())) {
                abdomenMod = mod;
                break;
            }
        }

        RankPreset resolved = preset != null ? preset : RankPreset.DUCHY;
        switch (resolved) {
            case COLONY:
                counts.put(GameConstants.ROLE_WARRIOR, 15);
                break;
            case COUNTY:
                counts.put(GameConstants.ROLE_WARRIOR, 50);
                break;
            case DUCHY:
                counts.put(GameConstants.ROLE_WARRIOR, 80);
                counts.put(GameConstants.ROLE_BRUTE, 20);
                break;
            case KINGDOM:
                counts.put(GameConstants.ROLE_WARRIOR, 70);
                counts.put(GameConstants.ROLE_BRUTE, 30);
                upgrades.add(GameUnlocks.STAT_HEALTH_1);
                upgrades.add(GameUnlocks.STAT_ATTACK_1);
                upgrades.add(GameUnlocks.STAT_DEFENSE_1);
                break;
            case EMPIRE:
                counts.put(GameConstants.ROLE_WARRIOR, 140);
                counts.put(GameConstants.ROLE_BRUTE, 80);
                counts.put(GameConstants.ROLE_ARTILLERY, 29);
                counts.put(GameConstants.ROLE_COMMANDER, 1);
                addEmpireBaseUpgrades(upgrades);
                break;
            case SUPER:
                counts.put(GameConstants.ROLE_WARRIOR, 220);
                counts.put(GameConstants.ROLE_BRUTE, 110);
                counts.put(GameConstants.ROLE_DEFENDER, 50);
                counts.put(GameConstants.ROLE_ARTILLERY, 60);
                counts.put(GameConstants.ROLE_AIR_SUPPORT, 15);
                counts.put(GameConstants.ROLE_CAPTAIN, 4);
                counts.put(GameConstants.ROLE_COMMANDER, 1);
                addEmpireBaseUpgrades(upgrades);
                upgrades.add(GameUnlocks.ASSIMILATED_FIREVENOM);
                upgrades.add(GameUnlocks.ASSIMILATED_FASTBITE);
                break;
            case ULTRA:
                counts.put(GameConstants.ROLE_WARRIOR, 320);
                counts.put(GameConstants.ROLE_BRUTE, 160);
                counts.put(GameConstants.ROLE_DEFENDER, 80);
                counts.put(GameConstants.ROLE_ARTILLERY, 100);
                counts.put(GameConstants.ROLE_BOMBER, 40);
                counts.put(GameConstants.ROLE_AIR_SUPPORT, 35);
                counts.put(GameConstants.ROLE_CAPTAIN, 6);
                counts.put(GameConstants.ROLE_COMMANDER, 1);
                addEmpireBaseUpgrades(upgrades);
                upgrades.add(GameUnlocks.ASSIMILATED_FIREVENOM);
                upgrades.add(GameUnlocks.ASSIMILATED_FASTBITE);
                upgrades.add(GameUnlocks.ASSIMILATED_DEADLYVENOM);
                upgrades.add(GameUnlocks.ASSIMILATED_JUMPING);
                upgrades.add(GameUnlocks.ASSIMILATED_ACIDSPIT);
                break;
            case HYPER:
                counts.put(GameConstants.ROLE_WARRIOR, 450);
                counts.put(GameConstants.ROLE_BRUTE, 240);
                counts.put(GameConstants.ROLE_DEFENDER, 120);
                counts.put(GameConstants.ROLE_ARTILLERY, 150);
                counts.put(GameConstants.ROLE_BOMBER, 60);
                counts.put(GameConstants.ROLE_AIR_SUPPORT, 60);
                counts.put(GameConstants.ROLE_AIR_BOMBER, 20);
                counts.put(GameConstants.ROLE_CAPTAIN, 8);
                counts.put(GameConstants.ROLE_COMMANDER, 1);
                addEmpireBaseUpgrades(upgrades);
                upgrades.add(GameUnlocks.ASSIMILATED_FIREVENOM);
                upgrades.add(GameUnlocks.ASSIMILATED_FASTBITE);
                upgrades.add(GameUnlocks.ASSIMILATED_DEADLYVENOM);
                upgrades.add(GameUnlocks.ASSIMILATED_JUMPING);
                upgrades.add(GameUnlocks.ASSIMILATED_ACIDSPIT);
                upgrades.add(GameUnlocks.SYNERGY_SUPER_VENOM);
                upgrades.add(GameUnlocks.ASSIMILATED_SWARMING);
                upgrades.add(GameUnlocks.ASSIMILATED_SELFDESTRUCT);
                break;
            case MEGA:
                counts.put(GameConstants.ROLE_WARRIOR, 650);
                counts.put(GameConstants.ROLE_BRUTE, 340);
                counts.put(GameConstants.ROLE_DEFENDER, 180);
                counts.put(GameConstants.ROLE_ARTILLERY, 220);
                counts.put(GameConstants.ROLE_SIEGE, 100);
                counts.put(GameConstants.ROLE_BOMBER, 80);
                counts.put(GameConstants.ROLE_AIR_SUPPORT, 90);
                counts.put(GameConstants.ROLE_AIR_BOMBER, 40);
                counts.put(GameConstants.ROLE_CAPTAIN, 12);
                counts.put(GameConstants.ROLE_COMMANDER, 1);
                addEmpireBaseUpgrades(upgrades);
                upgrades.add(GameUnlocks.ASSIMILATED_FIREVENOM);
                upgrades.add(GameUnlocks.ASSIMILATED_FASTBITE);
                upgrades.add(GameUnlocks.ASSIMILATED_DEADLYVENOM);
                upgrades.add(GameUnlocks.ASSIMILATED_JUMPING);
                upgrades.add(GameUnlocks.ASSIMILATED_ACIDSPIT);
                upgrades.add(GameUnlocks.SYNERGY_SUPER_VENOM);
                upgrades.add(GameUnlocks.ASSIMILATED_SWARMING);
                upgrades.add(GameUnlocks.ASSIMILATED_SELFDESTRUCT);
                upgrades.add(GameUnlocks.SYNERGY_CORROSIVE_BOMBS);
                upgrades.add(GameUnlocks.ASSIMILATED_HEATRESIST);
                upgrades.add(GameUnlocks.STAT_RAFTING_1);
                break;
            case ULTIMATE:
                counts.put(GameConstants.ROLE_WARRIOR, 900);
                counts.put(GameConstants.ROLE_BRUTE, 480);
                counts.put(GameConstants.ROLE_DEFENDER, 250);
                counts.put(GameConstants.ROLE_ARTILLERY, 300);
                counts.put(GameConstants.ROLE_SIEGE, 160);
                counts.put(GameConstants.ROLE_BOMBER, 120);
                counts.put(GameConstants.ROLE_AIR_SUPPORT, 130);
                counts.put(GameConstants.ROLE_AIR_BOMBER, 60);
                counts.put(GameConstants.ROLE_CAPTAIN, 16);
                counts.put(GameConstants.ROLE_COMMANDER, 1);
                upgrades.addAll(COMBAT_UPGRADES);
                break;
            case SUPREME:
                counts.put(GameConstants.ROLE_WARRIOR, 1300);
                counts.put(GameConstants.ROLE_BRUTE, 700);
                counts.put(GameConstants.ROLE_DEFENDER, 350);
                counts.put(GameConstants.ROLE_ARTILLERY, 420);
                counts.put(GameConstants.ROLE_SIEGE, 240);
                counts.put(GameConstants.ROLE_BOMBER, 180);
                counts.put(GameConstants.ROLE_AIR_SUPPORT, 180);
                counts.put(GameConstants.ROLE_AIR_BOMBER, 90);
                counts.put(GameConstants.ROLE_CAPTAIN, 24);
                counts.put(GameConstants.ROLE_COMMANDER, 1);
                upgrades.addAll(COMBAT_UPGRADES);
                break;
            case GIGA:
                counts.put(GameConstants.ROLE_WARRIOR, 1800);
                counts.put(GameConstants.ROLE_BRUTE, 1000);
                counts.put(GameConstants.ROLE_DEFENDER, 500);
                counts.put(GameConstants.ROLE_ARTILLERY, 600);
                counts.put(GameConstants.ROLE_SIEGE, 350);
                counts.put(GameConstants.ROLE_BOMBER, 250);
                counts.put(GameConstants.ROLE_AIR_SUPPORT, 250);
                counts.put(GameConstants.ROLE_AIR_BOMBER, 130);
                counts.put(GameConstants.ROLE_CAPTAIN, 35);
                counts.put(GameConstants.ROLE_COMMANDER, 1);
                upgrades.addAll(COMBAT_UPGRADES);
                break;
        }
        if (resolved.ordinal() >= RankPreset.EMPIRE.ordinal()) {
            if (headMod.isNone()) {
                headMod = GameConstants.MOD_HEAD_TRAPJAW;
            }
            if (abdomenMod.isNone()) {
                abdomenMod = GameConstants.MOD_ABDOMEN_STINGER;
            }
        }
        return new SideConfig(resolvedSpecies, biome, counts, upgrades, headMod, abdomenMod);
    }

    private static void addEmpireBaseUpgrades(Set<Upgrade> upgrades) {
        upgrades.add(GameUnlocks.STAT_HEALTH_1);
        upgrades.add(GameUnlocks.STAT_HEALTH_2);
        upgrades.add(GameUnlocks.STAT_ATTACK_1);
        upgrades.add(GameUnlocks.STAT_ATTACK_2);
        upgrades.add(GameUnlocks.STAT_DEFENSE_1);
        upgrades.add(GameUnlocks.STAT_DEFENSE_2);
        upgrades.add(GameUnlocks.STAT_ATTACK_SPEED_1);
    }

    static int countConfiguredUnits(SideConfig army) {
        if (army == null || army.unitCounts() == null) {
            return 0;
        }
        int total = 0;
        for (Integer count : army.unitCounts().values()) {
            if (count != null && count > 0) {
                total += count;
            }
        }
        return total;
    }

    static int computeCritterPartyCap(SideConfig army) {
        int cap = GameNumbers.COMBAT_CAPACITY_BASE;
        if (army != null) {
            if (army.unitCounts() != null && army.unitCounts().getOrDefault(GameConstants.ROLE_COMMANDER, 0) > 0) {
                cap = GameNumbers.COMBAT_CAPACITY_WITH_COMMANDER;
            }
            boolean hasSwarming = (army.upgrades() != null && army.upgrades().contains(GameUnlocks.ASSIMILATED_SWARMING))
                    || (army.species() != null && army.species().getBaseUpgrades().contains(GameUnlocks.ASSIMILATED_SWARMING));
            if (hasSwarming) {
                cap = Math.round(cap * GameNumbers.ASSIMILATED_SWARMING_COMBAT_CAPACITY_MULT);
            }
        }
        return Math.max(1, cap / GameNumbers.HUNT_MAX_PARTY_FROM_CAPACITY_DIVISOR);
    }

    public static float estimateCritterWinChance(CritterSimulationConfig config) {
        if (config == null) {
            return 0f;
        }
        SideConfig armyCfg = config.army();
        if (countConfiguredUnits(armyCfg) <= 0) {
            return 0f;
        }
        Species critter = config.critter() != null ? config.critter() : GameConstants.TYPE_COCKROACH;
        AntSpecies armySpecies = armyCfg != null && armyCfg.species() != null
                ? armyCfg.species()
                : GameConstants.SPECIES_OMNI;

        Dynasty dynasty = new Dynasty(1, LanguageStrings.get(LanguageStrings.BATTLE_SIM_ARMY), true, armySpecies);
        Colony colony = new Colony(1, LanguageStrings.get(LanguageStrings.BATTLE_SIM_ARMY), false);
        dynasty.addColony(colony);
        dynasty.setCapital(colony);
        colony.setDynasty(dynasty);
        populateSide(dynasty, colony, armyCfg, false, false);

        List<Ant> party = new ArrayList<>();
        collectLivingAnts(colony.getWorkers(), party);
        collectLivingAnts(colony.getSoldiers(), party);
        collectLivingAnts(colony.getMajors(), party);
        collectLivingAnts(colony.getPrincesses(), party);
        collectLivingAnts(colony.getQueens(), party);
        return HuntCreatureCombatService.estimateWinChance(critter, party, colony);
    }

    public static float estimateArmyWinChance(SimulationConfig config) {
        if (config == null) {
            return 0.5f;
        }
        BattleMode mode = config.mode() != null ? config.mode() : BattleMode.FULL_STAGE;
        float atkPower = estimateSideWarPower(config.attacker(), mode == BattleMode.HEX, false);
        float defPower = estimateSideWarPower(config.defender(), mode == BattleMode.HEX, true);
        if (config.riverCrossing()) {
            atkPower *= 0.8f;
        }
        if (atkPower <= 0f && defPower <= 0f) {
            return 0.5f;
        }
        if (atkPower <= 0f) {
            return 0.05f;
        }
        if (defPower <= 0f) {
            return 0.95f;
        }
        if (atkPower >= defPower) {
            return GameNumbers.warBattleWinChance(atkPower / defPower);
        }
        return 1f - GameNumbers.warBattleWinChance(defPower / atkPower);
    }

    private static float estimateSideWarPower(SideConfig cfg, boolean hexAssault, boolean isDefender) {
        if (cfg == null || cfg.unitCounts() == null) {
            return 0f;
        }
        Set<Upgrade> upgrades = cfg.upgrades() != null ? cfg.upgrades() : Set.of();
        float hpMult = 1f
                + (upgrades.contains(GameUnlocks.STAT_HEALTH_1) ? GameNumbers.STAT_HEALTH_1_BONUS : 0f)
                + (upgrades.contains(GameUnlocks.STAT_HEALTH_2) ? GameNumbers.STAT_HEALTH_2_BONUS : 0f);
        float atkMult = 1f
                + (upgrades.contains(GameUnlocks.STAT_ATTACK_1) ? GameNumbers.STAT_ATTACK_1_BONUS : 0f)
                + (upgrades.contains(GameUnlocks.STAT_ATTACK_2) ? GameNumbers.STAT_ATTACK_2_BONUS : 0f);
        int baseSpd = GameNumbers.MILITARY_BASELINE_ATTACK_SPEED
                + (upgrades.contains(GameUnlocks.STAT_ATTACK_SPEED_1) ? GameNumbers.STAT_ATTACK_SPEED_1_FLAT : 0);
        int baseDef = (upgrades.contains(GameUnlocks.STAT_DEFENSE_1) ? GameNumbers.STAT_DEFENSE_FLAT_BONUS : 0)
                + (upgrades.contains(GameUnlocks.STAT_DEFENSE_2) ? GameNumbers.STAT_DEFENSE_FLAT_BONUS : 0);

        float skillMult = 1f;
        if (cfg.headMod() == GameConstants.MOD_HEAD_TRAPJAW || upgrades.contains(GameUnlocks.ASSIMILATED_TRAPJAW)) {
            skillMult += 0.25f;
        }
        if (cfg.abdomenMod() == GameConstants.MOD_ABDOMEN_STINGER || upgrades.contains(GameUnlocks.ASSIMILATED_STINGING)) {
            skillMult += 0.20f;
        }
        if (upgrades.contains(GameUnlocks.ASSIMILATED_FIREVENOM) || upgrades.contains(GameUnlocks.ASSIMILATED_DEADLYVENOM)) {
            skillMult += 0.15f;
        }
        if (upgrades.contains(GameUnlocks.SYNERGY_SUPER_VENOM)) {
            skillMult += 0.20f;
        }

        double total = 0.0;
        for (UnitSpec spec : UNIT_SPECS) {
            int count = Math.min(spec.maxCount(), Math.max(0, cfg.unitCounts().getOrDefault(spec.role(), 0)));
            if (count <= 0) {
                continue;
            }
            if (!hexAssault && !GameConstants.isBorderBattleRole(spec.role())) {
                continue;
            }
            AntClass ac = spec.antClass();
            float hp = GameNumbers.MILITARY_BASELINE_HEALTH * hpMult * ac.getHealtMult();
            float atk = GameNumbers.MILITARY_BASELINE_ATTACK * atkMult * ac.getAttackMult();
            float spd = Math.max(0.5f, baseSpd * ac.getAttackSpeedMult());
            float defPct = GameNumbers.clampDefensePercent(ac.getDefenseMult() + baseDef);
            float ehpFactor = 1f / Math.max(0.15f, 1f - defPct / 100f);
            double unitPower = hp * ehpFactor * atk * spd * skillMult;
            if (hexAssault) {
                if (isDefender) {
                    unitPower *= (spec.role() == GameConstants.ROLE_DEFENDER
                            ? GameNumbers.WAR_HEX_DEFENDER_ROLE_STAT_MULT
                            : GameNumbers.WAR_HEX_DEFENDING_STAT_MULT);
                } else {
                    unitPower *= (spec.role() == GameConstants.ROLE_SIEGE
                            ? GameNumbers.WAR_HEX_SIEGE_ATTACKER_STAT_MULT
                            : GameNumbers.WAR_HEX_ATTACKER_STAT_MULT);
                }
            }
            total += count * unitPower;
        }
        return (float) total;
    }

    SimulationConfig buildConfigFromUi() {
        BattleMode mode = (BattleMode) modeCombo.getSelectedItem();
        if (mode == null) {
            mode = BattleMode.FULL_STAGE;
        }
        SideConfig atk = attackerPanel.readSideConfig((Biome) attackerBiomeCombo.getSelectedItem());
        SideConfig def = defenderPanel.readSideConfig((Biome) defenderBiomeCombo.getSelectedItem());
        return new SimulationConfig(
                mode,
                riverCheckBox.isSelected(),
                atk,
                def,
                (TimeOfDay) warTimeCombo.getSelectedItem(),
                (Weather) warWeatherCombo.getSelectedItem(),
                (DisasterType) warDisasterCombo.getSelectedItem());
    }

    CritterSimulationConfig buildCritterConfigFromUi() {
        Biome biome = (Biome) critterBiomeCombo.getSelectedItem();
        SideConfig army = critterArmyPanel.readSideConfig(biome);
        Species critter = critterPickerPanel.getSelectedCritter();
        return new CritterSimulationConfig(
                biome,
                army,
                critter,
                (TimeOfDay) critterTimeCombo.getSelectedItem(),
                (Weather) critterWeatherCombo.getSelectedItem(),
                (DisasterType) critterDisasterCombo.getSelectedItem());
    }

    public static BuiltCritterSimulation buildCritterSimulation(CritterSimulationConfig config) {
        World simWorld = new World();
        simWorld.initializeBlankGrid(4, 4, false, 1.0);
        simWorld.setSpectatorMode(true);
        simWorld.setSimulationOnly(true);

        Hex hex = simWorld.getHexAt(0, 0);
        if (hex == null) {
            hex = new Hex();
            hex.setQ(0);
            hex.setR(0);
            simWorld.getHexes().add(hex);
        }
        Biome biome = config != null && config.biome() != null ? config.biome() : GameConstants.BIOME_PLAINS;
        configureSimHex(hex, biome);

        SideConfig armyCfg = config != null ? config.army() : null;
        AntSpecies armySpecies = armyCfg != null && armyCfg.species() != null
                ? armyCfg.species()
                : GameConstants.SPECIES_OMNI;
        Dynasty armyDynasty = new Dynasty(
                simWorld.allocateDynastyId(),
                LanguageStrings.get(LanguageStrings.BATTLE_SIM_ARMY) + " " + armySpecies.getName(),
                true,
                armySpecies);
        Colony armyColony = new Colony(
                simWorld.getNextColonyId(),
                LanguageStrings.get(LanguageStrings.BATTLE_SIM_ARMY),
                false);
        attachSimColony(armyDynasty, armyColony, hex);
        simWorld.getDynastys().add(armyDynasty);
        simWorld.markColonizedHexIndexDirty();

        populateSide(armyDynasty, armyColony, armyCfg, false, false);

        List<Ant> party = new ArrayList<>();
        collectLivingAnts(armyColony.getWorkers(), party);
        collectLivingAnts(armyColony.getSoldiers(), party);
        collectLivingAnts(armyColony.getMajors(), party);
        collectLivingAnts(armyColony.getPrincesses(), party);
        collectLivingAnts(armyColony.getQueens(), party);

        Species critter = config != null && config.critter() != null
                ? config.critter()
                : GameConstants.TYPE_COCKROACH;
        HuntBattleViewPanel.BattleKind kind = critter.hasBugRole(BugRole.INVASION)
                ? HuntBattleViewPanel.BattleKind.INVASION
                : HuntBattleViewPanel.BattleKind.HUNT;
        int battleId = 1;
        if (kind == HuntBattleViewPanel.BattleKind.INVASION) {
            InvasionAlert alert = new InvasionAlert(
                    battleId, critter.getId(), InvasionAlert.Scope.COLONY, armyColony.getId(), 999999);
            alert.setDefenseDispatched(true);
            HuntCreatureCombatService.startInvasionBattle(armyColony, alert, party);
        } else {
            KnownHuntTarget target = new KnownHuntTarget(
                    battleId, critter.getId(), 0, 0, 1, 999999);
            HuntCreatureCombatService.startBattle(armyColony, target, party);
        }

        simWorld.changeActiveHex(hex);
        applySimAtmosphere(
                simWorld,
                hex,
                null,
                config != null ? config.timeOfDay() : null,
                config != null ? config.weather() : null,
                config != null ? config.disaster() : null);
        BuiltCritterSimulation built = new BuiltCritterSimulation(
                simWorld, armyDynasty, armyColony, critter, battleId, kind);
        HuntCreatureCombatService.syncAtmosphere(built.getBattleState(), simWorld, hex);
        return built;
    }

    private static void collectLivingAnts(List<Ant> source, List<Ant> dest) {
        if (source == null) {
            return;
        }
        for (Ant ant : source) {
            if (ant != null && ant.isAlive()) {
                dest.add(ant);
            }
        }
    }

    public static BuiltSimulation buildSimulation(SimulationConfig config) {
        BattleMode mode = config.mode() != null ? config.mode() : BattleMode.FULL_STAGE;
        SideConfig atkCfg = config.attacker();
        SideConfig defCfg = config.defender();

        World simWorld = new World();
        simWorld.initializeBlankGrid(4, 4, false, 1.0);
        simWorld.setSpectatorMode(true);
        simWorld.setSimulationOnly(true);

        Hex attackerHex = simWorld.getHexAt(0, 0);
        Hex defenderHex = simWorld.getHexAt(1, 0);
        if (attackerHex == null || defenderHex == null) {
            attackerHex = new Hex();
            attackerHex.setQ(0);
            attackerHex.setR(0);
            defenderHex = new Hex();
            defenderHex.setQ(1);
            defenderHex.setR(0);
            attackerHex.setNorthEast(defenderHex);
            defenderHex.setSouthWest(attackerHex);
            simWorld.getHexes().add(attackerHex);
            simWorld.getHexes().add(defenderHex);
        }

        Biome atkBiome = atkCfg != null && atkCfg.biome() != null ? atkCfg.biome() : GameConstants.BIOME_PLAINS;
        Biome defBiome = defCfg != null && defCfg.biome() != null ? defCfg.biome() : GameConstants.BIOME_PLAINS;
        configureSimHex(attackerHex, atkBiome);
        configureSimHex(defenderHex, defBiome);

        if (config.riverCrossing()) {
            int dirToDef = attackerHex.directionTo(defenderHex);
            if (dirToDef >= 0) {
                attackerHex.setRiverEdge(dirToDef, true);
            }
            int dirToAtk = defenderHex.directionTo(attackerHex);
            if (dirToAtk >= 0) {
                defenderHex.setRiverEdge(dirToAtk, true);
            }
        }

        AntSpecies atkSpecies = atkCfg != null && atkCfg.species() != null ? atkCfg.species() : GameConstants.SPECIES_OMNI;
        AntSpecies defSpecies = defCfg != null && defCfg.species() != null ? defCfg.species() : GameConstants.SPECIES_LEAFCUTTER;

        Dynasty attackerDynasty = new Dynasty(simWorld.allocateDynastyId(),
                LanguageStrings.get(LanguageStrings.BATTLE_SIM_ATTACKER) + " " + atkSpecies.getName(),
                true, atkSpecies);
        Dynasty defenderDynasty = new Dynasty(simWorld.allocateDynastyId(),
                LanguageStrings.get(LanguageStrings.BATTLE_SIM_DEFENDER) + " " + defSpecies.getName(),
                true, defSpecies);

        Colony attackerColony = new Colony(simWorld.getNextColonyId(),
                LanguageStrings.get(LanguageStrings.BATTLE_SIM_ATTACKER), false);
        Colony defenderColony = new Colony(simWorld.getNextColonyId(),
                LanguageStrings.get(LanguageStrings.BATTLE_SIM_DEFENDER), false);

        attachSimColony(attackerDynasty, attackerColony, attackerHex);
        attachSimColony(defenderDynasty, defenderColony, defenderHex);
        simWorld.getDynastys().add(attackerDynasty);
        simWorld.getDynastys().add(defenderDynasty);
        simWorld.markColonizedHexIndexDirty();

        boolean needsAttackerQueen = mode == BattleMode.FULL_STAGE;
        boolean needsDefenderQueen = mode == BattleMode.HEX || mode == BattleMode.FULL_STAGE;
        boolean requireBorderForce = mode != BattleMode.HEX;

        populateSide(attackerDynasty, attackerColony, atkCfg, needsAttackerQueen, requireBorderForce);
        populateSide(defenderDynasty, defenderColony, defCfg, needsDefenderQueen, requireBorderForce);

        War war = simWorld.getWarService().beginWar(attackerDynasty, defenderDynasty);
        if (war != null) {
            war.setTotalStages(1);
            if (mode == BattleMode.HEX) {
                war.setAggressorStagesCaptured(0);
                war.setDefenderStagesCaptured(0);
                war.setStageProgress(0f);
                war.setStagePhase(GameConstants.WAR_STAGE_RESERVE_ASSAULT);
                war.setRedeployHoursRemaining(0);
                war.setStageAttackerDynastyId(attackerDynasty.getId());
                war.setContestedColonyId(defenderColony.getId());
                war.setDeployedActiveDefender(0);
                WarCreatureCombatService.clear(war);
                WarBattleState hexState = WarCreatureCombatService.startHexBattle(
                        war, attackerDynasty, defenderColony, Math.max(1, simWorld.getDay()));
                if (hexState != null) {
                    hexState.setRiverBattle(config.riverCrossing());
                }
            } else {
                WarBattleState battleState = WarCreatureCombatService.getState(war);
                if (battleState != null) {
                    battleState.setRiverBattle(config.riverCrossing());
                }
            }
        }

        simWorld.changeActiveHex(defenderHex);
        applySimAtmosphere(
                simWorld,
                defenderHex,
                attackerHex,
                config.timeOfDay(),
                config.weather(),
                config.disaster());
        if (war != null) {
            WarBattleState currentState = WarCreatureCombatService.getState(war);
            if (currentState != null) {
                Weather effectiveWeather = config.weather() != null ? config.weather() : GameConstants.WEATHER_CLEAR;
                currentState.setAtmosphere(effectiveWeather, config.disaster());
            }
        }
        return new BuiltSimulation(simWorld, attackerDynasty, defenderDynasty, attackerColony, defenderColony, war);
    }

    private static void configureSimHex(Hex hex, Biome biome) {
        hex.setBiome(biome);
        hex.setElevation(1);
        hex.setContinentId(1);
        hex.setIsland(false);
    }

    private static void applySimAtmosphere(
            World simWorld,
            Hex primaryHex,
            Hex secondaryHex,
            TimeOfDay timeOfDay,
            Weather weather,
            DisasterType disaster) {
        if (simWorld == null || primaryHex == null) {
            return;
        }
        TimeOfDay tod = timeOfDay != null ? timeOfDay : GameConstants.TIME_DAY;
        int localHour = resolveLocalHourForTimeOfDay(tod);
        simWorld.setHour(Math.floorMod(localHour - primaryHex.getTimeOffset(), 24));
        simWorld.setTimeOfDay(tod);

        Weather effectiveWeather = weather != null ? weather : GameConstants.WEATHER_CLEAR;
        simWorld.setWeather(effectiveWeather);
        primaryHex.setLocalWeather(effectiveWeather);
        if (secondaryHex != null) {
            secondaryHex.setLocalWeather(effectiveWeather);
        }

        if (disaster != null) {
            primaryHex.recordDisaster(disaster);
        } else {
            primaryHex.clearDisaster();
        }
    }

    private static void pinSimAtmosphere(
            World simWorld,
            Hex primaryHex,
            Hex secondaryHex,
            TimeOfDay timeOfDay,
            Weather weather,
            DisasterType disaster) {
        if (simWorld == null || primaryHex == null) {
            return;
        }
        TimeOfDay tod = timeOfDay != null ? timeOfDay : GameConstants.TIME_DAY;
        if (simWorld.getTimeOfDay(primaryHex) != tod) {
            int localHour = resolveLocalHourForTimeOfDay(tod);
            simWorld.setHour(Math.floorMod(localHour - primaryHex.getTimeOffset(), 24));
            simWorld.setTimeOfDay(tod);
        }

        Weather effectiveWeather = weather != null ? weather : GameConstants.WEATHER_CLEAR;
        if (simWorld.getWeather() != effectiveWeather) {
            simWorld.setWeather(effectiveWeather);
        }
        if (primaryHex.getLocalWeather() != effectiveWeather) {
            primaryHex.setLocalWeather(effectiveWeather);
        }
        if (secondaryHex != null && secondaryHex.getLocalWeather() != effectiveWeather) {
            secondaryHex.setLocalWeather(effectiveWeather);
        }

        if (disaster != null) {
            if (primaryHex.getDisasterType() != disaster
                    || primaryHex.getDisasterAgeHours() >= GameNumbers.DISASTER_GAME_AREA_EFFECT_HOURS - 2) {
                primaryHex.recordDisaster(disaster);
            }
        } else if (primaryHex.getDisasterType() != null) {
            primaryHex.clearDisaster();
        }
    }

    private static int resolveLocalHourForTimeOfDay(TimeOfDay tod) {
        if (tod == GameConstants.TIME_DAWN) {
            return 6;
        }
        if (tod == GameConstants.TIME_DUSK) {
            return 19;
        }
        if (tod == GameConstants.TIME_NIGHT) {
            return 23;
        }
        return 12;
    }

    private static DisasterType[] buildSimDisasterItems() {
        List<DisasterType> list = GameConstants.getDisasterTypes();
        DisasterType[] arr = new DisasterType[list.size() + 1];
        arr[0] = null;
        for (int i = 0; i < list.size(); i++) {
            arr[i + 1] = list.get(i);
        }
        return arr;
    }

    private static <T extends Constant> void configureConstantCombo(
            JComboBox<T> combo,
            T defaultSelection,
            String nullText) {
        AssetStyles.styleComboBox(combo);
        combo.setSelectedItem(defaultSelection);
        combo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                    boolean isSelected, boolean cellHasFocus) {
                JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Constant item) {
                    label.setText(item.getName());
                    label.setIcon(item.getIcon());
                    label.setIconTextGap(6);
                } else {
                    label.setText(nullText != null ? nullText : "");
                    label.setIcon(null);
                }
                return label;
            }
        });
    }

    private static TimeOfDay pickRandomSimTimeOfDay() {
        List<TimeOfDay> times = GameConstants.getTimesOfDay();
        if (times.isEmpty()) {
            return GameConstants.TIME_DAY;
        }
        return times.get(GameRandom.nextInt(times.size()));
    }

    private static Weather pickRandomValidSimWeather(MenuChaoticKind kind, Biome primary, Biome secondary) {
        List<Weather> valid = new ArrayList<>();
        for (Weather w : GameConstants.getWeathers()) {
            if (w != null && MenuChaoticCatalog.isWeatherValidForScene(kind, null, primary, secondary, w)) {
                valid.add(w);
            }
        }
        if (valid.isEmpty()) {
            return GameConstants.WEATHER_CLEAR;
        }
        return valid.get(GameRandom.nextInt(valid.size()));
    }

    private static DisasterType pickRandomValidSimDisaster(MenuChaoticKind kind, Biome primary, Biome secondary) {
        if (GameRandom.nextInt(100) >= 40) {
            return null;
        }
        List<DisasterType> valid = new ArrayList<>();
        for (DisasterType d : GameConstants.getDisasterTypes()) {
            if (d != null && MenuChaoticCatalog.isDisasterValidForScene(kind, null, primary, secondary, d)) {
                valid.add(d);
            }
        }
        if (valid.isEmpty()) {
            return null;
        }
        return valid.get(GameRandom.nextInt(valid.size()));
    }

    private static void attachSimColony(Dynasty dynasty, Colony colony, Hex hex) {
        colony.setAutomationEnabled(false);
        colony.setAutoBuildEnabled(false);
        colony.setAge(10);
        colony.setPlants(1_000_000);
        colony.setMushrooms(1_000_000);
        colony.setProtein(1_000_000);
        colony.setWater(1_000_000);
        dynasty.addColony(colony);
        dynasty.setCapital(colony);
        colony.setDynasty(dynasty);
        hex.setColony(colony);
    }

    private static void populateSide(Dynasty dynasty, Colony colony, SideConfig cfg,
            boolean ensureQueen, boolean requireBorderForce) {
        dynasty.unlockUpgrade(GameUnlocks.TYPE_EGG);
        dynasty.unlockUpgrade(GameUnlocks.TYPE_WORKER);
        dynasty.unlockUpgrade(GameUnlocks.TYPE_SOLDIER);
        dynasty.unlockUpgrade(GameUnlocks.TYPE_MAJOR);
        dynasty.unlockUpgrade(GameUnlocks.TYPE_PRINCESS);
        dynasty.unlockUpgrade(GameUnlocks.TYPE_QUEEN);
        dynasty.unlockUpgrade(GameUnlocks.STAT_SKELETON);
        dynasty.unlockUpgrade(GameUnlocks.STAT_ACID);
        dynasty.unlockUpgrade(GameUnlocks.STAT_LONGEVITY);
        dynasty.unlockUpgrade(GameUnlocks.ABILITY_SYNERGY);
        dynasty.unlockUpgrade(GameUnlocks.ABILITY_ASSIMILATION);

        Set<Upgrade> upgrades = cfg != null && cfg.upgrades() != null
                ? new LinkedHashSet<>(cfg.upgrades())
                : new LinkedHashSet<>();
        if (upgrades.contains(GameUnlocks.SYNERGY_SUPER_VENOM)) {
            upgrades.add(GameUnlocks.ASSIMILATED_FIREVENOM);
            upgrades.add(GameUnlocks.ASSIMILATED_DEADLYVENOM);
        }
        if (upgrades.contains(GameUnlocks.SYNERGY_CORROSIVE_BOMBS)) {
            upgrades.add(GameUnlocks.ASSIMILATED_SELFDESTRUCT);
            upgrades.add(GameUnlocks.ASSIMILATED_ACIDSPIT);
        }
        for (Upgrade upgrade : upgrades) {
            dynasty.unlockUpgrade(upgrade);
        }

        AntMod headMod = cfg != null && cfg.headMod() != null ? cfg.headMod() : GameConstants.MOD_HEAD_NONE;
        AntMod abdomenMod = cfg != null && cfg.abdomenMod() != null ? cfg.abdomenMod() : GameConstants.MOD_ABDOMEN_NONE;
        if (headMod.getRequiredUpgrade() != null) {
            dynasty.unlockUpgrade(headMod.getRequiredUpgrade());
        }
        if (abdomenMod.getRequiredUpgrade() != null) {
            dynasty.unlockUpgrade(abdomenMod.getRequiredUpgrade());
        }

        Map<AntRole, Integer> counts = cfg != null && cfg.unitCounts() != null
                ? new LinkedHashMap<>(cfg.unitCounts())
                : new LinkedHashMap<>();

        int totalUnits = 0;
        int borderUnits = 0;
        for (UnitSpec spec : UNIT_SPECS) {
            int count = Math.min(spec.maxCount(), Math.max(0, counts.getOrDefault(spec.role(), 0)));
            counts.put(spec.role(), count);
            totalUnits += count;
            if (count > 0 && GameConstants.isBorderBattleRole(spec.role())) {
                borderUnits += count;
            }
        }
        if (totalUnits == 0 || (requireBorderForce && borderUnits == 0)) {
            counts.merge(GameConstants.ROLE_WARRIOR, 1, Integer::sum);
        }
        if (counts.getOrDefault(GameConstants.ROLE_COMMANDER, 0) > 0
                && counts.getOrDefault(GameConstants.ROLE_LAYER, 0) < 1) {
            counts.put(GameConstants.ROLE_LAYER, 1);
        }
        if (ensureQueen && counts.getOrDefault(GameConstants.ROLE_LAYER, 0) <= 0
                && counts.getOrDefault(GameConstants.ROLE_COMMANDER, 0) <= 0) {
            counts.put(GameConstants.ROLE_LAYER, 1);
        }

        for (UnitSpec spec : UNIT_SPECS) {
            int count = Math.min(spec.maxCount(), Math.max(0, counts.getOrDefault(spec.role(), 0)));
            if (count <= 0) {
                continue;
            }
            if (spec.roleUpgrade() != null) {
                dynasty.unlockUpgrade(spec.roleUpgrade());
            }
            colony.getWarAssignedRoleCounts().put(spec.role(), count);
            if (!GameConstants.isWarEconomyExclusiveRole(spec.role())) {
                colony.getPeaceAssignedRoleCounts().put(spec.role(), count);
            }
            for (int i = 0; i < count; i++) {
                Ant ant = new Ant(colony, spec.antClass());
                ant.setRole(spec.role());
                applySimulationMods(ant, colony, spec.role(), upgrades, headMod, abdomenMod);
                colony.getAntsByClass(spec.antClass()).add(ant);
            }
        }

        ColonyMilitaryService.refreshColonyMilitaryPower(colony);
        ColonyMilitaryService.refreshDynastyMilitaryPower(dynasty);
    }

    private static void applySimulationMods(Ant ant, Colony colony, AntRole role, Set<Upgrade> upgrades,
            AntMod headMod, AntMod abdomenMod) {
        if (!AntModService.isEligibleClass(ant.getAntClass())) {
            return;
        }
        int head = headMod != null && !headMod.isNone() ? headMod.getDigit() : AntMod.DIGIT_NONE;
        int abdomen = abdomenMod != null && !abdomenMod.isNone() ? abdomenMod.getDigit() : AntMod.DIGIT_NONE;

        if (role == GameConstants.ROLE_DEFENDER) {
            head = GameConstants.MOD_HEAD_DOORHEAD.getDigit();
        } else if (head == AntMod.DIGIT_NONE) {
            if (upgrades.contains(GameUnlocks.ASSIMILATED_TRAPJAW)) {
                head = GameConstants.MOD_HEAD_TRAPJAW.getDigit();
            } else if (upgrades.contains(GameUnlocks.ASSIMILATED_FARSIGHT)) {
                head = GameConstants.MOD_HEAD_FARSIGHT.getDigit();
            } else if (upgrades.contains(GameUnlocks.ASSIMILATED_FARMING)) {
                head = GameConstants.MOD_HEAD_LEAFCUTTER.getDigit();
            }
        }

        if (role == GameConstants.ROLE_POTTER) {
            abdomen = GameConstants.MOD_ABDOMEN_HONEYPOT.getDigit();
        } else if (abdomen == AntMod.DIGIT_NONE && upgrades.contains(GameUnlocks.ASSIMILATED_STINGING)) {
            abdomen = GameConstants.MOD_ABDOMEN_STINGER.getDigit();
        }

        if (head != AntMod.DIGIT_NONE || abdomen != AntMod.DIGIT_NONE) {
            ant.setModProfile(AntModProfile.of(head, AntMod.DIGIT_NONE, abdomen, AntMod.DIGIT_NONE));
        }
        AntModService.applyModStats(ant, colony);
        ant.setHealth(ant.getMaxHealth());
    }

    private static void configureBiomeCombo(JComboBox<Biome> combo) {
        AssetStyles.styleComboBox(combo);
        combo.setSelectedItem(GameConstants.BIOME_PLAINS);
        combo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                    boolean isSelected, boolean cellHasFocus) {
                JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Biome biome) {
                    label.setText(biome.getName());
                    label.setIcon(biome.getIcon());
                    label.setIconTextGap(6);
                }
                return label;
            }
        });
    }

    private static final class SideConfigPanel extends JPanel {
        private final AntSpecies defaultSpecies;
        private final JLabel titleLabel;
        private final JLabel presetLabel;
        private final JComboBox<AntSpecies> speciesCombo;
        private final JComboBox<AntMod> headModCombo = new JComboBox<>(
                GameConstants.getModsForSlot(AntModSlot.HEAD).toArray(new AntMod[0]));
        private final JComboBox<AntMod> abdomenModCombo = new JComboBox<>(
                GameConstants.getModsForSlot(AntModSlot.ABDOMEN).toArray(new AntMod[0]));
        private final Map<AntRole, JSpinner> unitSpinners = new LinkedHashMap<>();
        private final Map<Upgrade, JCheckBox> upgradeCheckBoxes = new LinkedHashMap<>();
        private final Map<RankPreset, JButton> rankPresetButtons = new LinkedHashMap<>();
        private final Set<Upgrade> lastAutoSpeciesTraits = new LinkedHashSet<>();
        private AntMod lastAutoHeadMod = GameConstants.MOD_HEAD_NONE;
        private AntMod lastAutoAbdomenMod = GameConstants.MOD_ABDOMEN_NONE;
        private boolean suppressSpeciesSync = false;
        private boolean suppressChangeCallback = false;
        private Runnable onConfigChanged;

        SideConfigPanel(String title, AntSpecies defaultSpecies) {
            super(new BorderLayout(8, 8));
            this.defaultSpecies = defaultSpecies;
            setBackground(AssetStyles.UI_BG_SECONDARY);
            setBorder(BorderFactory.createCompoundBorder(
                    AssetStyles.INTERNAL_BORDER,
                    BorderFactory.createEmptyBorder(8, 10, 8, 10)));

            JPanel topPanel = new JPanel(new BorderLayout(8, 6));
            topPanel.setOpaque(false);

            titleLabel = new JLabel(title, SwingConstants.CENTER);
            titleLabel.setFont(AssetStyles.FONT_BOLD.deriveFont(16f));
            titleLabel.setForeground(AssetStyles.FONT_COLOR_HEADER);
            topPanel.add(titleLabel, BorderLayout.NORTH);

            JPanel speciesRow = new JPanel(new BorderLayout(8, 0));
            speciesRow.setOpaque(false);
            JLabel speciesLabel = new JLabel(LanguageStrings.get(LanguageStrings.BATTLE_SIM_SPECIES) + ":");
            speciesLabel.setFont(AssetStyles.FONT_BOLD);
            speciesLabel.setForeground(AssetStyles.FONT_COLOR);

            List<AntSpecies> speciesList = GameConstants.getSpecies();
            speciesCombo = new JComboBox<>(speciesList.toArray(new AntSpecies[0]));
            AssetStyles.styleComboBox(speciesCombo);
            speciesCombo.setSelectedItem(defaultSpecies);
            speciesCombo.setRenderer(new DefaultListCellRenderer() {
                @Override
                public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                        boolean isSelected, boolean cellHasFocus) {
                    JLabel label = (JLabel) super.getListCellRendererComponent(
                            list, value, index, isSelected, cellHasFocus);
                    if (value instanceof AntSpecies sp) {
                        label.setText(sp.getName());
                        label.setIcon(sp.getIcon());
                        label.setIconTextGap(6);
                    }
                    return label;
                }
            });
            speciesCombo.addActionListener(e -> {
                syncSpeciesDefaults();
                fireConfigChanged();
            });

            speciesRow.add(speciesLabel, BorderLayout.WEST);
            speciesRow.add(speciesCombo, BorderLayout.CENTER);
            topPanel.add(speciesRow, BorderLayout.CENTER);

            JPanel presetRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 3, 2));
            presetRow.setOpaque(false);
            presetLabel = new JLabel(LanguageStrings.get(LanguageStrings.BATTLE_SIM_RANK_PRESET) + ":");
            presetLabel.setFont(AssetStyles.FONT_BOLD);
            presetLabel.setForeground(AssetStyles.FONT_COLOR);
            presetRow.add(presetLabel);
            Dimension iconBtnSize = new Dimension(26, 26);
            for (RankPreset preset : RankPreset.values()) {
                JButton btn = new JButton(preset.getIcon());
                btn.setText("");
                AssetStyles.styleCompactButton(btn);
                btn.setBorder(BorderFactory.createEmptyBorder(3, 3, 3, 3));
                btn.setPreferredSize(iconBtnSize);
                btn.setMinimumSize(AssetStyles.minControlHitSize());
                btn.setToolTipText(preset.getLabel());
                btn.addActionListener(e -> applyRankPreset(preset));
                rankPresetButtons.put(preset, btn);
                presetRow.add(btn);
            }
            topPanel.add(presetRow, BorderLayout.SOUTH);

            JPanel centerContent = new JPanel();
            centerContent.setOpaque(false);
            centerContent.setLayout(new BoxLayout(centerContent, BoxLayout.Y_AXIS));

            centerContent.add(buildUnitsSection());
            centerContent.add(Box.createVerticalStrut(10));
            centerContent.add(buildModificationsSection());
            centerContent.add(Box.createVerticalStrut(10));
            centerContent.add(buildUpgradesSection());

            JScrollPane scrollPane = new JScrollPane(centerContent);
            AssetStyles.styleScrollPane(scrollPane);
            scrollPane.setBorder(BorderFactory.createEmptyBorder());
            scrollPane.getVerticalScrollBar().setUnitIncrement(16);

            add(topPanel, BorderLayout.NORTH);
            add(scrollPane, BorderLayout.CENTER);

            syncSpeciesDefaults();
        }

        void setTitle(String title) {
            titleLabel.setText(title);
        }

        void setOnConfigChanged(Runnable onConfigChanged) {
            this.onConfigChanged = onConfigChanged;
        }

        void refreshTranslations() {
            presetLabel.setText(LanguageStrings.get(LanguageStrings.BATTLE_SIM_RANK_PRESET) + ":");
            for (Map.Entry<RankPreset, JButton> entry : rankPresetButtons.entrySet()) {
                entry.getValue().setText("");
                entry.getValue().setToolTipText(entry.getKey().getLabel());
            }
        }

        void applyRankPreset(RankPreset preset) {
            AntSpecies sp = (AntSpecies) speciesCombo.getSelectedItem();
            applyConfig(buildPresetConfig(preset, sp != null ? sp : defaultSpecies, null));
        }

        private void fireConfigChanged() {
            if (!suppressChangeCallback && onConfigChanged != null) {
                onConfigChanged.run();
            }
        }

        void resetToDefaults() {
            suppressSpeciesSync = true;
            suppressChangeCallback = true;
            try {
                lastAutoSpeciesTraits.clear();
                lastAutoHeadMod = GameConstants.MOD_HEAD_NONE;
                lastAutoAbdomenMod = GameConstants.MOD_ABDOMEN_NONE;
                speciesCombo.setSelectedItem(defaultSpecies);
                for (UnitSpec spec : UNIT_SPECS) {
                    JSpinner spinner = unitSpinners.get(spec.role());
                    if (spinner != null) {
                        spinner.setValue(spec.defaultCount());
                    }
                }
                headModCombo.setSelectedItem(GameConstants.MOD_HEAD_NONE);
                abdomenModCombo.setSelectedItem(GameConstants.MOD_ABDOMEN_NONE);
                setAllUpgrades(false);
            } finally {
                suppressSpeciesSync = false;
                suppressChangeCallback = false;
            }
            syncSpeciesDefaults();
            fireConfigChanged();
        }

        void randomize(List<AntSpecies> allSpecies) {
            AntSpecies chosenSpecies = (allSpecies != null && !allSpecies.isEmpty())
                    ? allSpecies.get(GameRandom.nextInt(allSpecies.size()))
                    : defaultSpecies;

            Map<AntRole, Integer> counts = new LinkedHashMap<>();
            int total = 0;
            for (UnitSpec spec : UNIT_SPECS) {
                int count;
                if (spec.maxCount() <= 5) {
                    count = GameRandom.nextInt(spec.maxCount() + 1);
                } else if (GameRandom.nextInt(100) < 45) {
                    count = 0;
                } else {
                    count = Math.min(spec.maxCount(), 4 + GameRandom.nextInt(157));
                }
                counts.put(spec.role(), count);
                total += count;
            }
            if (total == 0) {
                counts.put(GameConstants.ROLE_WARRIOR, 40 + GameRandom.nextInt(121));
            }

            Set<Upgrade> selectedUpgrades = new LinkedHashSet<>();
            for (Upgrade upgrade : COMBAT_UPGRADES) {
                if (GameRandom.nextInt(10) < 3) {
                    selectedUpgrades.add(upgrade);
                }
            }

            List<AntMod> headMods = GameConstants.getModsForSlot(AntModSlot.HEAD);
            AntMod headMod = headMods.isEmpty()
                    ? GameConstants.MOD_HEAD_NONE
                    : headMods.get(GameRandom.nextInt(headMods.size()));
            List<AntMod> abdomenMods = GameConstants.getModsForSlot(AntModSlot.ABDOMEN);
            AntMod abdomenMod = abdomenMods.isEmpty()
                    ? GameConstants.MOD_ABDOMEN_NONE
                    : abdomenMods.get(GameRandom.nextInt(abdomenMods.size()));

            applyConfig(new SideConfig(chosenSpecies, null, counts, selectedUpgrades, headMod, abdomenMod));
        }

        void applyConfig(SideConfig config) {
            if (config == null) {
                return;
            }
            suppressSpeciesSync = true;
            suppressChangeCallback = true;
            try {
                lastAutoSpeciesTraits.clear();
                lastAutoHeadMod = GameConstants.MOD_HEAD_NONE;
                lastAutoAbdomenMod = GameConstants.MOD_ABDOMEN_NONE;
                if (config.species() != null) {
                    speciesCombo.setSelectedItem(config.species());
                }
                Map<AntRole, Integer> counts = config.unitCounts() != null ? config.unitCounts() : Map.of();
                for (UnitSpec spec : UNIT_SPECS) {
                    JSpinner spinner = unitSpinners.get(spec.role());
                    if (spinner != null) {
                        int val = Math.min(spec.maxCount(), Math.max(0, counts.getOrDefault(spec.role(), 0)));
                        spinner.setValue(val);
                    }
                }
                headModCombo.setSelectedItem(config.headMod() != null ? config.headMod() : GameConstants.MOD_HEAD_NONE);
                abdomenModCombo.setSelectedItem(config.abdomenMod() != null ? config.abdomenMod() : GameConstants.MOD_ABDOMEN_NONE);
                Set<Upgrade> selectedUpgrades = config.upgrades() != null ? config.upgrades() : Set.of();
                for (Map.Entry<Upgrade, JCheckBox> entry : upgradeCheckBoxes.entrySet()) {
                    entry.getValue().setSelected(selectedUpgrades.contains(entry.getKey()));
                }
            } finally {
                suppressSpeciesSync = false;
                suppressChangeCallback = false;
            }
            fireConfigChanged();
        }

        private JComponent buildUnitsSection() {
            JPanel section = new JPanel(new BorderLayout(4, 4));
            section.setOpaque(false);
            section.setBorder(AssetStyles.INTERNAL_BORDER);

            JPanel header = new JPanel(new BorderLayout());
            header.setOpaque(false);
            header.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
            JLabel heading = new JLabel(LanguageStrings.get(LanguageStrings.BATTLE_SIM_UNITS));
            heading.setFont(AssetStyles.FONT_BOLD);
            heading.setForeground(AssetStyles.FONT_COLOR_HEADER);
            JButton clearUnitsBtn = new JButton(LanguageStrings.get(LanguageStrings.BATTLE_SIM_CLEAR_ALL));
            AssetStyles.styleCompactButton(clearUnitsBtn);
            clearUnitsBtn.addActionListener(e -> {
                suppressChangeCallback = true;
                try {
                    for (JSpinner spinner : unitSpinners.values()) {
                        spinner.setValue(0);
                    }
                } finally {
                    suppressChangeCallback = false;
                }
                fireConfigChanged();
            });
            header.add(heading, BorderLayout.WEST);
            header.add(clearUnitsBtn, BorderLayout.EAST);

            JPanel rowsPanel = new JPanel(new GridBagLayout());
            rowsPanel.setOpaque(false);
            rowsPanel.setBorder(BorderFactory.createEmptyBorder(4, 6, 6, 6));
            GridBagConstraints gbc = new GridBagConstraints();
            gbc.insets = new Insets(2, 4, 2, 4);
            gbc.fill = GridBagConstraints.HORIZONTAL;
            gbc.weightx = 1.0;
            int row = 0;

            for (BattleLine line : GameConstants.getBattleLines()) {
                JLabel lineHeader = new JLabel(line.getName(), line.getIcon(), SwingConstants.LEFT);
                lineHeader.setFont(AssetStyles.FONT_BOLD);
                lineHeader.setForeground(AssetStyles.FONT_COLOR_HEADER);
                lineHeader.setIconTextGap(6);
                gbc.gridx = 0;
                gbc.gridy = row++;
                gbc.gridwidth = 2;
                rowsPanel.add(lineHeader, gbc);
                gbc.gridwidth = 1;

                for (UnitSpec spec : UNIT_SPECS) {
                    if (spec.battleLine() != line) {
                        continue;
                    }
                    JLabel unitLabel = new JLabel(spec.displayName(), spec.icon(), SwingConstants.LEFT);
                    unitLabel.setFont(AssetStyles.FONT_NORMAL);
                    unitLabel.setForeground(AssetStyles.FONT_COLOR);
                    unitLabel.setIconTextGap(6);

                    int step = spec.maxCount() <= 5 ? 1 : 5;
                    JSpinner spinner = new JSpinner(new SpinnerNumberModel(spec.defaultCount(), 0, spec.maxCount(), step));
                    AssetStyles.styleSpinner(spinner);
                    spinner.setPreferredSize(AssetStyles.preferredSpinnerSize(82));
                    spinner.addChangeListener(e -> fireConfigChanged());
                    unitSpinners.put(spec.role(), spinner);

                    gbc.gridx = 0;
                    gbc.gridy = row;
                    gbc.weightx = 1.0;
                    rowsPanel.add(unitLabel, gbc);

                    gbc.gridx = 1;
                    gbc.weightx = 0.0;
                    rowsPanel.add(spinner, gbc);
                    row++;
                }
            }

            section.add(header, BorderLayout.NORTH);
            section.add(rowsPanel, BorderLayout.CENTER);
            return section;
        }

        private JComponent buildModificationsSection() {
            JPanel section = new JPanel(new BorderLayout(4, 4));
            section.setOpaque(false);
            section.setBorder(AssetStyles.INTERNAL_BORDER);

            JPanel header = new JPanel(new BorderLayout());
            header.setOpaque(false);
            header.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
            JLabel heading = new JLabel(LanguageStrings.get(LanguageStrings.BATTLE_SIM_MODIFICATIONS));
            heading.setFont(AssetStyles.FONT_BOLD);
            heading.setForeground(AssetStyles.FONT_COLOR_HEADER);
            header.add(heading, BorderLayout.WEST);

            JPanel body = new JPanel(new GridBagLayout());
            body.setOpaque(false);
            body.setBorder(BorderFactory.createEmptyBorder(4, 6, 6, 6));
            GridBagConstraints gbc = new GridBagConstraints();
            gbc.insets = new Insets(2, 4, 2, 4);
            gbc.fill = GridBagConstraints.HORIZONTAL;

            configureModCombo(headModCombo, GameConstants.MOD_HEAD_NONE);
            configureModCombo(abdomenModCombo, GameConstants.MOD_ABDOMEN_NONE);
            headModCombo.addActionListener(e -> fireConfigChanged());
            abdomenModCombo.addActionListener(e -> fireConfigChanged());

            JLabel headLabel = new JLabel(LanguageStrings.get(LanguageStrings.HATCH_SUBTYPE_HEAD_SECTION) + ":");
            headLabel.setFont(AssetStyles.FONT_NORMAL);
            headLabel.setForeground(AssetStyles.FONT_COLOR);
            JLabel abdomenLabel = new JLabel(LanguageStrings.get(LanguageStrings.HATCH_SUBTYPE_ABDOMEN_SECTION) + ":");
            abdomenLabel.setFont(AssetStyles.FONT_NORMAL);
            abdomenLabel.setForeground(AssetStyles.FONT_COLOR);

            gbc.gridx = 0;
            gbc.gridy = 0;
            gbc.weightx = 0.0;
            body.add(headLabel, gbc);
            gbc.gridx = 1;
            gbc.weightx = 1.0;
            body.add(headModCombo, gbc);

            gbc.gridx = 0;
            gbc.gridy = 1;
            gbc.weightx = 0.0;
            body.add(abdomenLabel, gbc);
            gbc.gridx = 1;
            gbc.weightx = 1.0;
            body.add(abdomenModCombo, gbc);

            section.add(header, BorderLayout.NORTH);
            section.add(body, BorderLayout.CENTER);
            return section;
        }

        private static void configureModCombo(JComboBox<AntMod> combo, AntMod defaultMod) {
            AssetStyles.styleComboBox(combo);
            combo.setSelectedItem(defaultMod);
            combo.setRenderer(new DefaultListCellRenderer() {
                @Override
                public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                        boolean isSelected, boolean cellHasFocus) {
                    JLabel label = (JLabel) super.getListCellRendererComponent(
                            list, value, index, isSelected, cellHasFocus);
                    if (value instanceof AntMod mod) {
                        label.setText(mod.getName());
                        label.setIcon(mod.getIcon());
                        label.setIconTextGap(6);
                        label.setToolTipText(mod.getDesc());
                    }
                    return label;
                }
            });
        }

        private JComponent buildUpgradesSection() {
            JPanel section = new JPanel(new BorderLayout(4, 4));
            section.setOpaque(false);
            section.setBorder(AssetStyles.INTERNAL_BORDER);

            JPanel header = new JPanel(new BorderLayout());
            header.setOpaque(false);
            header.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
            JLabel heading = new JLabel(LanguageStrings.get(LanguageStrings.BATTLE_SIM_UPGRADES));
            heading.setFont(AssetStyles.FONT_BOLD);
            heading.setForeground(AssetStyles.FONT_COLOR_HEADER);

            JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
            actions.setOpaque(false);
            JButton selectAllBtn = new JButton(LanguageStrings.get(LanguageStrings.BATTLE_SIM_SELECT_ALL));
            AssetStyles.styleCompactButton(selectAllBtn);
            selectAllBtn.addActionListener(e -> {
                suppressChangeCallback = true;
                try {
                    setAllUpgrades(true);
                } finally {
                    suppressChangeCallback = false;
                }
                fireConfigChanged();
            });
            JButton clearAllBtn = new JButton(LanguageStrings.get(LanguageStrings.BATTLE_SIM_CLEAR_ALL));
            AssetStyles.styleCompactButton(clearAllBtn);
            clearAllBtn.addActionListener(e -> {
                suppressChangeCallback = true;
                try {
                    setAllUpgrades(false);
                } finally {
                    suppressChangeCallback = false;
                }
                fireConfigChanged();
            });
            actions.add(selectAllBtn);
            actions.add(clearAllBtn);

            header.add(heading, BorderLayout.WEST);
            header.add(actions, BorderLayout.EAST);

            JPanel grid = new JPanel(new GridLayout(0, 2, 4, 2));
            grid.setOpaque(false);
            grid.setBorder(BorderFactory.createEmptyBorder(4, 6, 6, 6));

            for (Upgrade upgrade : COMBAT_UPGRADES) {
                JCheckBox box = new JCheckBox();
                AssetStyles.styleCheckBox(box);
                box.setToolTipText(upgrade.getDescription());
                box.setSelected(false);
                box.addActionListener(e -> fireConfigChanged());
                upgradeCheckBoxes.put(upgrade, box);

                ImageIcon rawIcon = upgrade.getIcon();
                ImageIcon scaledIcon = null;
                if (rawIcon != null && rawIcon.getImage() != null) {
                    scaledIcon = new ImageIcon(rawIcon.getImage().getScaledInstance(16, 16, Image.SCALE_SMOOTH));
                }
                JLabel label = new JLabel(upgrade.getTitleName(), scaledIcon, SwingConstants.LEFT);
                label.setFont(AssetStyles.FONT_NORMAL);
                label.setForeground(AssetStyles.FONT_COLOR);
                label.setIconTextGap(6);
                label.setToolTipText(upgrade.getDescription());
                AssetStyles.markClickable(label);
                label.addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseClicked(MouseEvent e) {
                        if (box.isEnabled()) {
                            box.doClick();
                        }
                    }
                });

                JPanel row = new JPanel(new BorderLayout(4, 0));
                row.setOpaque(false);
                row.add(box, BorderLayout.WEST);
                row.add(label, BorderLayout.CENTER);
                grid.add(row);
            }

            section.add(header, BorderLayout.NORTH);
            section.add(grid, BorderLayout.CENTER);
            return section;
        }

        private void setAllUpgrades(boolean selected) {
            for (JCheckBox box : upgradeCheckBoxes.values()) {
                box.setSelected(selected);
            }
        }

        private void syncSpeciesDefaults() {
            if (suppressSpeciesSync) {
                return;
            }
            for (Upgrade prev : lastAutoSpeciesTraits) {
                JCheckBox box = upgradeCheckBoxes.get(prev);
                if (box != null) {
                    box.setSelected(false);
                }
            }
            lastAutoSpeciesTraits.clear();

            if (headModCombo.getSelectedItem() == lastAutoHeadMod) {
                headModCombo.setSelectedItem(GameConstants.MOD_HEAD_NONE);
            }
            if (abdomenModCombo.getSelectedItem() == lastAutoAbdomenMod) {
                abdomenModCombo.setSelectedItem(GameConstants.MOD_ABDOMEN_NONE);
            }
            lastAutoHeadMod = GameConstants.MOD_HEAD_NONE;
            lastAutoAbdomenMod = GameConstants.MOD_ABDOMEN_NONE;

            AntSpecies sp = (AntSpecies) speciesCombo.getSelectedItem();
            if (sp == null) {
                return;
            }
            for (Upgrade u : sp.getBaseUpgrades()) {
                JCheckBox box = upgradeCheckBoxes.get(u);
                if (box != null) {
                    box.setSelected(true);
                    lastAutoSpeciesTraits.add(u);
                }
            }
            for (AntMod mod : GameConstants.getModsForSlot(AntModSlot.HEAD)) {
                if (!mod.isNone() && mod.getRequiredUpgrade() != null
                        && sp.getBaseUpgrades().contains(mod.getRequiredUpgrade())) {
                    headModCombo.setSelectedItem(mod);
                    lastAutoHeadMod = mod;
                    break;
                }
            }
            for (AntMod mod : GameConstants.getModsForSlot(AntModSlot.ABDOMEN)) {
                if (!mod.isNone() && mod.getRequiredUpgrade() != null
                        && sp.getBaseUpgrades().contains(mod.getRequiredUpgrade())) {
                    abdomenModCombo.setSelectedItem(mod);
                    lastAutoAbdomenMod = mod;
                    break;
                }
            }
        }

        SideConfig readSideConfig(Biome biome) {
            AntSpecies species = (AntSpecies) speciesCombo.getSelectedItem();
            Map<AntRole, Integer> counts = new LinkedHashMap<>();
            for (Map.Entry<AntRole, JSpinner> entry : unitSpinners.entrySet()) {
                counts.put(entry.getKey(), ((Number) entry.getValue().getValue()).intValue());
            }
            Set<Upgrade> selectedUpgrades = new LinkedHashSet<>();
            for (Map.Entry<Upgrade, JCheckBox> entry : upgradeCheckBoxes.entrySet()) {
                if (entry.getValue().isSelected()) {
                    selectedUpgrades.add(entry.getKey());
                }
            }
            AntMod headMod = (AntMod) headModCombo.getSelectedItem();
            AntMod abdomenMod = (AntMod) abdomenModCombo.getSelectedItem();
            return new SideConfig(species, biome, counts, selectedUpgrades, headMod, abdomenMod);
        }
    }
}
