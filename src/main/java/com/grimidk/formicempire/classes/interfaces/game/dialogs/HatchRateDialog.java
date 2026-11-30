package com.grimidk.formicempire.classes.interfaces.game.dialogs;

import com.grimidk.formicempire.classes.constants.critter.ant.AntClass;
import com.grimidk.formicempire.classes.constants.critter.ant.AntMod;
import com.grimidk.formicempire.classes.constants.critter.ant.AntModSlot;
import com.grimidk.formicempire.classes.entities.dynasty.Colony;
import com.grimidk.formicempire.classes.entities.services.colony.AntModService;
import com.grimidk.formicempire.classes.interfaces.game.DialogTutorialCatalog;
import com.grimidk.formicempire.classes.interfaces.game.DialogTutorialCatalog.DialogTutorialPage;
import com.grimidk.formicempire.classes.interfaces.ui.AssetStyles;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameUnlocks;
import com.grimidk.formicempire.classes.infrasctructure.i18n.LanguageStrings;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class HatchRateDialog extends ZeroDialog {

    private final Colony colony;
    private final Map<AntClass, JSpinner> spinnerMap = new HashMap<>();
    private final Map<AntModSlot, Map<AntClass, Map<Integer, JSpinner>>> subtypeSpinnerMap =
            new EnumMap<>(AntModSlot.class);
    private final Map<AntModSlot, Map<AntClass, JLabel>> subtypeRowTotalLabels = new EnumMap<>(AntModSlot.class);
    private final JLabel totalLabel = new JLabel(LanguageStrings.format(LanguageStrings.HATCH_TOTAL, 100));
    private final JPanel centerPanel;
    private JPanel subtypePanel;

    private boolean isAdjusting = false;

    public HatchRateDialog(JFrame owner, Colony colony) {
        super(owner, LanguageStrings.DIALOG_HATCH_RATES_TITLE, AssetStyles.HATCH_DIALOG_SIZE);
        this.colony = colony;

        JPanel outer = new JPanel(new GridBagLayout());
        outer.setBackground(AssetStyles.BACKGROUND_COLOR);

        centerPanel = new JPanel();
        centerPanel.setLayout(new BoxLayout(centerPanel, BoxLayout.Y_AXIS));
        centerPanel.setBorder(BorderFactory.createCompoundBorder(
            AssetStyles.PANEL_BORDER,
            BorderFactory.createEmptyBorder(20, 20, 20, 20)
        ));
        centerPanel.setBackground(AssetStyles.BACKGROUND_SECONDARY);

        outer.add(centerPanel);
        add(outer, BorderLayout.CENTER);

        registerCloseKey(KeyEvent.VK_P);
    }

    @Override
    public void showDialog() {
        super.showDialog();
        finalizeHatchRates();
    }

    @Override
    protected List<DialogTutorialPage> buildTutorialPages() {
        return DialogTutorialCatalog.forHatchRates(
                colony,
                () -> centerPanel,
                () -> (subtypePanel != null && subtypePanel.getComponentCount() > 0) ? subtypePanel : centerPanel);
    }

    @Override
    protected void refreshDialog() {
        centerPanel.removeAll();
        spinnerMap.clear();
        subtypeSpinnerMap.clear();
        subtypeRowTotalLabels.clear();
        isAdjusting = false;

        totalLabel.setFont(AssetStyles.FONT_BOLD);
        totalLabel.setForeground(AssetStyles.FONT_COLOR);

        JLabel descLabel = new JLabel(LanguageStrings.get(LanguageStrings.HATCH_DESC));
        descLabel.setForeground(AssetStyles.FONT_COLOR);

        centerPanel.add(descLabel);
        centerPanel.add(totalLabel);
        centerPanel.add(AssetStyles.createInternalSeparator());

        List<AntClass> typesToRate = buildUnlockedHatchTypes();
        List<AntClass> subtypeTypes = buildUnlockedSubtypeRateTypes();

        JPanel ratesRow = new JPanel();
        ratesRow.setLayout(new BoxLayout(ratesRow, BoxLayout.X_AXIS));
        ratesRow.setOpaque(false);
        ratesRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel typePanel = new JPanel();
        typePanel.setLayout(new BoxLayout(typePanel, BoxLayout.Y_AXIS));
        typePanel.setOpaque(false);
        typePanel.setAlignmentY(Component.TOP_ALIGNMENT);

        for (AntClass type : typesToRate) {
            JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 4));
            row.setOpaque(false);

            String typeTip = typeTooltip(type);
            JLabel typeLabel = new JLabel(type.getIcon());
            typeLabel.setToolTipText(typeTip);
            row.add(typeLabel);

            float currentRate = colony.getHatchRate(type);
            SpinnerModel model = new SpinnerNumberModel((int) currentRate, 0, 100, 1);
            JSpinner spinner = new JSpinner(model);
            AssetStyles.styleSpinner(spinner);
            spinner.setPreferredSize(new Dimension(75, 45));
            spinner.setToolTipText(typeTip);

            spinner.addChangeListener(e -> handleSpinnerChange(type, spinner));

            disableSpinnerLetterInput(spinner);

            spinnerMap.put(type, spinner);
            row.add(spinner);
            typePanel.add(row);
        }

        ratesRow.add(typePanel);
        ratesRow.add(Box.createHorizontalStrut(24));

        subtypePanel = new JPanel(new GridBagLayout());
        subtypePanel.setOpaque(false);
        subtypePanel.setAlignmentY(Component.TOP_ALIGNMENT);
        buildSubtypeSections(subtypeTypes, subtypePanel);

        ratesRow.add(subtypePanel);

        centerPanel.add(ratesRow);

        updateHatchRateTotals();
        centerPanel.revalidate();
        centerPanel.repaint();
    }

    private List<AntClass> buildUnlockedHatchTypes() {
        List<AntClass> typesToRate = new ArrayList<>();
        if (colony.hasUpgrade(GameUnlocks.TYPE_WORKER)) {
            typesToRate.add(GameConstants.CLASS_WORKER);
        }
        if (colony.hasUpgrade(GameUnlocks.TYPE_SOLDIER)) {
            typesToRate.add(GameConstants.CLASS_SOLDIER);
        }
        if (colony.hasUpgrade(GameUnlocks.TYPE_MAJOR)) {
            typesToRate.add(GameConstants.CLASS_MAJOR);
        }
        if (colony.hasUpgrade(GameUnlocks.TYPE_PRINCESS)) {
            typesToRate.add(GameConstants.CLASS_DRONE);
            typesToRate.add(GameConstants.CLASS_PRINCESS);
        }
        return typesToRate;
    }

    private List<AntClass> buildUnlockedSubtypeRateTypes() {
        List<AntClass> types = new ArrayList<>();
        for (AntClass type : AntModService.getModRateClasses()) {
            if (type == GameConstants.CLASS_WORKER && colony.hasUpgrade(GameUnlocks.TYPE_WORKER)) {
                types.add(type);
            } else if (type == GameConstants.CLASS_SOLDIER && colony.hasUpgrade(GameUnlocks.TYPE_SOLDIER)) {
                types.add(type);
            } else if (type == GameConstants.CLASS_MAJOR && colony.hasUpgrade(GameUnlocks.TYPE_MAJOR)) {
                types.add(type);
            } else if (type == GameConstants.CLASS_PRINCESS && colony.hasUpgrade(GameUnlocks.TYPE_PRINCESS)) {
                types.add(type);
            }
        }
        return types;
    }

    private void buildSubtypeSections(List<AntClass> subtypeTypes, JPanel host) {
        if (subtypeTypes.isEmpty() || !colony.hasUpgrade(GameUnlocks.ABILITY_SUBTYPE_HATCH)) {
            return;
        }

        int qIndex = 0;
        GridBagConstraints qgc = new GridBagConstraints();
        qgc.anchor = GridBagConstraints.NORTHWEST;
        qgc.insets = new Insets(12, 12, 12, 12);
        qgc.weightx = 1.0;
        qgc.weighty = 1.0;

        for (AntModSlot slot : GameConstants.getConfigurableModSlots()) {
            List<AntMod> subtypes = AntModService.getAvailableMods(colony, slot);
            if (subtypes.size() <= 1) {
                continue;
            }

            JPanel quadrantPanel = new JPanel();
            quadrantPanel.setLayout(new BoxLayout(quadrantPanel, BoxLayout.Y_AXIS));
            quadrantPanel.setOpaque(false);

            JLabel sectionLabel = new JLabel(LanguageStrings.get(sectionLabelKey(slot)));
            sectionLabel.setFont(AssetStyles.FONT_BOLD);
            sectionLabel.setForeground(AssetStyles.FONT_COLOR);
            sectionLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
            quadrantPanel.add(sectionLabel);
            quadrantPanel.add(Box.createVerticalStrut(8));

            JPanel matrixPanel = new JPanel(new GridBagLayout());
            matrixPanel.setOpaque(false);
            matrixPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

            GridBagConstraints header = new GridBagConstraints();
            header.gridy = 0;
            header.insets = new Insets(4, 4, 4, 4);
            header.anchor = GridBagConstraints.CENTER;

            int column = 1;
            for (AntMod subtype : subtypes) {
                header.gridx = column++;
                String subtypeTip = subtypeTooltip(subtype);
                JLabel subtypeHeader = new JLabel(subtype.getIcon());
                subtypeHeader.setToolTipText(subtypeTip);
                matrixPanel.add(subtypeHeader, header);
            }

            header.gridx = column;
            JLabel totalHeader = new JLabel(LanguageStrings.get(LanguageStrings.HATCH_SUBTYPE_ROW_TOTAL));
            totalHeader.setFont(AssetStyles.FONT_BOLD);
            totalHeader.setForeground(AssetStyles.FONT_COLOR);
            matrixPanel.add(totalHeader, header);

            Map<AntClass, Map<Integer, JSpinner>> typeSpinners = new HashMap<>();
            subtypeSpinnerMap.put(slot, typeSpinners);
            Map<AntClass, JLabel> rowTotals = new HashMap<>();
            subtypeRowTotalLabels.put(slot, rowTotals);

            int rowIndex = 1;
            GridBagConstraints cell = new GridBagConstraints();
            cell.insets = new Insets(4, 4, 4, 4);
            cell.anchor = GridBagConstraints.CENTER;

            for (AntClass type : subtypeTypes) {
                cell.gridy = rowIndex;
                cell.gridx = 0;
                String typeTip = typeTooltip(type);
                JLabel typeLabel = new JLabel(type.getIcon());
                typeLabel.setToolTipText(typeTip);
                matrixPanel.add(typeLabel, cell);

                Map<Integer, JSpinner> digitSpinners = new HashMap<>();
                typeSpinners.put(type, digitSpinners);

                column = 1;
                for (AntMod subtype : subtypes) {
                    cell.gridx = column++;
                    float currentRate = colony.getModHatchRate(type, slot, subtype.getDigit());
                    SpinnerModel model = new SpinnerNumberModel((int) currentRate, 0, 100, 1);
                    JSpinner spinner = new JSpinner(model);
                    AssetStyles.styleSpinner(spinner);
                    spinner.setPreferredSize(new Dimension(75, 45));
                    spinner.setToolTipText(matrixCellTooltip(type, subtype));
                    spinner.addChangeListener(e -> handleSubtypeSpinnerChange(slot, type, subtype.getDigit(), spinner));
                    disableSpinnerLetterInput(spinner);
                    digitSpinners.put(subtype.getDigit(), spinner);
                    matrixPanel.add(spinner, cell);
                }

                cell.gridx = column;
                JLabel rowTotal = new JLabel(LanguageStrings.format(LanguageStrings.HATCH_TOTAL, 100));
                rowTotal.setFont(AssetStyles.FONT_BOLD);
                rowTotal.setForeground(AssetStyles.FONT_COLOR);
                rowTotals.put(type, rowTotal);
                matrixPanel.add(rowTotal, cell);

                updateSubtypeRowTotals(slot, type);
                rowIndex++;
            }

            quadrantPanel.add(matrixPanel);
            qgc.gridx = qIndex % 2;
            qgc.gridy = qIndex / 2;
            host.add(quadrantPanel, qgc);
            qIndex++;
        }
    }

    private static String sectionLabelKey(AntModSlot slot) {
        return switch (slot) {
            case HEAD -> LanguageStrings.HATCH_SUBTYPE_HEAD_SECTION;
            case TORSO -> LanguageStrings.HATCH_SUBTYPE_TORSO_SECTION;
            case ABDOMEN -> LanguageStrings.HATCH_SUBTYPE_ABDOMEN_SECTION;
            default -> LanguageStrings.HATCH_DESC;
        };
    }

    private static String typeTooltip(AntClass type) {
        return formatStackedTooltip(type.getName(), helpDescForType(type));
    }

    private static String subtypeTooltip(AntMod subtype) {
        String effect = subtype.getDesc();
        if (subtype.isNone()) {
            return formatStackedTooltip(subtype.getName(), effect);
        }
        return formatStackedTooltip(
                subtype.getName(),
                effect,
                LanguageStrings.get(LanguageStrings.SUBTYPE_FOOD_COST_PER_TRAIT));
    }

    private static String matrixCellTooltip(AntClass type, AntMod subtype) {
        String effect = subtype.getDesc();
        if (subtype.isNone()) {
            return formatStackedTooltip(type.getName() + " — " + subtype.getName(), effect);
        }
        return formatStackedTooltip(
                type.getName() + " — " + subtype.getName(),
                effect,
                LanguageStrings.get(LanguageStrings.SUBTYPE_FOOD_COST_PER_TRAIT));
    }

    private static String helpDescForType(AntClass type) {
        if (type == GameConstants.CLASS_WORKER) {
            return LanguageStrings.get(LanguageStrings.HELP_TYPE_WORKER_DESC);
        }
        if (type == GameConstants.CLASS_SOLDIER) {
            return LanguageStrings.get(LanguageStrings.HELP_TYPE_SOLDIER_DESC);
        }
        if (type == GameConstants.CLASS_MAJOR) {
            return LanguageStrings.get(LanguageStrings.HELP_TYPE_MAJOR_DESC);
        }
        if (type == GameConstants.CLASS_PRINCESS) {
            return LanguageStrings.get(LanguageStrings.HELP_TYPE_PRINCESS_DESC);
        }
        if (type == GameConstants.CLASS_DRONE) {
            return LanguageStrings.get(LanguageStrings.HELP_TYPE_DRONE_DESC);
        }
        if (type == GameConstants.CLASS_QUEEN) {
            return LanguageStrings.get(LanguageStrings.HELP_TYPE_QUEEN_DESC);
        }
        return "";
    }

    private static String formatStackedTooltip(String title, String... details) {
        StringBuilder sb = new StringBuilder("<html><body style='width:240px'><b>");
        sb.append(escapeHtml(title == null ? "" : title));
        sb.append("</b>");
        if (details != null) {
            for (String detail : details) {
                if (detail == null || detail.isEmpty()) {
                    continue;
                }
                sb.append("<br>").append(escapeHtml(detail));
            }
        }
        sb.append("</body></html>");
        return sb.toString();
    }

    private static String escapeHtml(String text) {
        return text
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }

    private void handleSpinnerChange(AntClass type, JSpinner spinner) {
        if (isAdjusting) {
            return;
        }
        isAdjusting = true;

        try {
            int newValue = ((Number) spinner.getValue()).intValue();
            int otherTotal = 0;

            for (Map.Entry<AntClass, JSpinner> entry : spinnerMap.entrySet()) {
                if (entry.getKey() != type) {
                    otherTotal += ((Number) entry.getValue().getValue()).intValue();
                }
            }

            if (newValue + otherTotal > 100) {
                AntClass workerType = GameConstants.CLASS_WORKER;
                JSpinner workerSpinner = spinnerMap.get(workerType);

                if (type != workerType && workerSpinner != null) {
                    int workerValue = ((Number) workerSpinner.getValue()).intValue();
                    int excess = (newValue + otherTotal) - 100;

                    if (workerValue >= excess) {
                        int newWorkerValue = workerValue - excess;
                        workerSpinner.setValue(newWorkerValue);
                        colony.setHatchRate(workerType, (float) newWorkerValue);
                    } else {
                        newValue = 100 - otherTotal;
                        spinner.setValue(newValue);
                    }
                } else {
                    newValue = 100 - otherTotal;
                    spinner.setValue(newValue);
                }
            }

            colony.setHatchRate(type, (float) newValue);
            updateHatchRateTotals();

        } finally {
            isAdjusting = false;
        }
    }

    private void handleSubtypeSpinnerChange(AntModSlot slot, AntClass type, int digit, JSpinner spinner) {
        if (isAdjusting) {
            return;
        }
        isAdjusting = true;
        try {
            int newValue = ((Number) spinner.getValue()).intValue();
            Map<AntClass, Map<Integer, JSpinner>> slotSpinners = subtypeSpinnerMap.get(slot);
            if (slotSpinners == null) {
                return;
            }
            Map<Integer, JSpinner> typeSpinners = slotSpinners.get(type);
            if (typeSpinners == null) {
                return;
            }

            int otherTotal = 0;
            for (Map.Entry<Integer, JSpinner> entry : typeSpinners.entrySet()) {
                if (entry.getKey() != digit) {
                    otherTotal += ((Number) entry.getValue().getValue()).intValue();
                }
            }

            if (newValue + otherTotal > 100) {
                JSpinner noneSpinner = typeSpinners.get(AntMod.DIGIT_NONE);
                if (digit != AntMod.DIGIT_NONE && noneSpinner != null) {
                    int noneValue = ((Number) noneSpinner.getValue()).intValue();
                    int excess = (newValue + otherTotal) - 100;
                    if (noneValue >= excess) {
                        int newNoneValue = noneValue - excess;
                        noneSpinner.setValue(newNoneValue);
                        colony.setModHatchRate(type, slot, AntMod.DIGIT_NONE, (float) newNoneValue);
                    } else {
                        newValue = 100 - otherTotal;
                        spinner.setValue(newValue);
                    }
                } else {
                    newValue = 100 - otherTotal;
                    spinner.setValue(newValue);
                }
            }

            colony.setModHatchRate(type, slot, digit, (float) newValue);
            updateSubtypeRowTotals(slot, type);
        } finally {
            isAdjusting = false;
        }
    }

    private void finalizeHatchRates() {
        int currentTotal = 0;
        for (JSpinner s : spinnerMap.values()) {
            currentTotal += ((Number) s.getValue()).intValue();
        }

        if (currentTotal < 100) {
            int remainder = 100 - currentTotal;
            int currentWorkerRate = (int) colony.getHatchRate(GameConstants.CLASS_WORKER);

            colony.setHatchRate(GameConstants.CLASS_WORKER, (float) (currentWorkerRate + remainder));
        }

        for (AntModSlot slot : subtypeSpinnerMap.keySet()) {
            finalizeSubtypeRates(slot);
        }
    }

    private void finalizeSubtypeRates(AntModSlot slot) {
        Map<AntClass, Map<Integer, JSpinner>> slotSpinners = subtypeSpinnerMap.get(slot);
        if (slotSpinners == null) {
            return;
        }
        for (Map.Entry<AntClass, Map<Integer, JSpinner>> typeEntry : slotSpinners.entrySet()) {
            AntClass type = typeEntry.getKey();
            Map<Integer, JSpinner> digitSpinners = typeEntry.getValue();
            int currentTotal = 0;
            for (JSpinner spinner : digitSpinners.values()) {
                currentTotal += ((Number) spinner.getValue()).intValue();
            }
            if (currentTotal < 100) {
                int remainder = 100 - currentTotal;
                int currentNoneRate = (int) colony.getModHatchRate(type, slot, AntMod.DIGIT_NONE);
                colony.setModHatchRate(type, slot, AntMod.DIGIT_NONE,
                        (float) (currentNoneRate + remainder));
            }
        }
    }

    private void disableSpinnerLetterInput(JSpinner spinner) {
        if (spinner.getEditor() instanceof JSpinner.DefaultEditor) {
            JFormattedTextField textField = ((JSpinner.DefaultEditor) spinner.getEditor()).getTextField();
            textField.addKeyListener(new java.awt.event.KeyAdapter() {
                public void keyTyped(java.awt.event.KeyEvent e) {
                    if (Character.isLetter(e.getKeyChar())) {
                        e.consume();
                    }
                }
            });
        }
    }

    private void updateHatchRateTotals() {
        int totalAssigned = 0;
        for (JSpinner s : spinnerMap.values()) {
            totalAssigned += ((Number) s.getValue()).intValue();
        }

        totalLabel.setText(LanguageStrings.format(LanguageStrings.HATCH_TOTAL, totalAssigned));

        if (totalAssigned != 100) {
            totalLabel.setForeground(AssetStyles.FONT_COLOR_ERROR);
            totalLabel.setToolTipText(LanguageStrings.get(LanguageStrings.HATCH_WARNING_TOTAL));
        } else {
            totalLabel.setForeground(AssetStyles.FONT_COLOR);
            totalLabel.setToolTipText(LanguageStrings.get(LanguageStrings.HATCH_TOTAL_OK));
        }
    }

    private void updateSubtypeRowTotals(AntModSlot slot, AntClass type) {
        Map<AntClass, JLabel> rowTotals = subtypeRowTotalLabels.get(slot);
        Map<AntClass, Map<Integer, JSpinner>> slotSpinners = subtypeSpinnerMap.get(slot);
        if (rowTotals == null || slotSpinners == null) {
            return;
        }
        JLabel rowTotal = rowTotals.get(type);
        Map<Integer, JSpinner> typeSpinners = slotSpinners.get(type);
        if (rowTotal == null || typeSpinners == null) {
            return;
        }
        int totalAssigned = 0;
        for (JSpinner spinner : typeSpinners.values()) {
            totalAssigned += ((Number) spinner.getValue()).intValue();
        }
        rowTotal.setText(LanguageStrings.format(LanguageStrings.HATCH_TOTAL, totalAssigned));
        if (totalAssigned != 100) {
            rowTotal.setForeground(AssetStyles.FONT_COLOR_ERROR);
            rowTotal.setToolTipText(LanguageStrings.get(LanguageStrings.HATCH_WARNING_TOTAL));
        } else {
            rowTotal.setForeground(AssetStyles.FONT_COLOR);
            rowTotal.setToolTipText(LanguageStrings.get(LanguageStrings.HATCH_TOTAL_OK));
        }
    }
}
