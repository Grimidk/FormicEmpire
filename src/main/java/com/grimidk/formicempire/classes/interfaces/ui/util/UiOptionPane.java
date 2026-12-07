package com.grimidk.formicempire.classes.interfaces.ui.util;

import com.grimidk.formicempire.classes.infrasctructure.audio.SfxService;
import com.grimidk.formicempire.classes.infrasctructure.i18n.LanguageStrings;
import com.grimidk.formicempire.classes.infrasctructure.registries.SoundEffects;
import com.grimidk.formicempire.classes.interfaces.MainFrame;
import com.grimidk.formicempire.classes.interfaces.ui.AssetStyles;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dialog;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.UIManager;
import javax.swing.WindowConstants;

public final class UiOptionPane {
    private static final int DIALOG_ICON_SIZE_PX = 32;
    private static Icon dialogIcon;

    private UiOptionPane() {
    }

    public static void applyLocalizedButtonTexts() {
        UIManager.put("OptionPane.yesButtonText", LanguageStrings.get(LanguageStrings.UI_YES));
        UIManager.put("OptionPane.noButtonText", LanguageStrings.get(LanguageStrings.UI_NO));
        UIManager.put("OptionPane.okButtonText", LanguageStrings.get(LanguageStrings.UI_OK));
        UIManager.put("OptionPane.cancelButtonText", LanguageStrings.get(LanguageStrings.UI_CANCEL));
    }

    public static void showMessageDialog(Component parent, Object message) {
        showMessageDialog(parent, message, null, JOptionPane.INFORMATION_MESSAGE);
    }

    public static void showMessageDialog(Component parent, Object message, String title, int messageType) {
        showOptionPane(parent, title, createPane(message, messageType, JOptionPane.DEFAULT_OPTION, null, null, null));
    }

    public static void showForegroundMessageDialog(Component parent, Object message, String title, int messageType) {
        showMessageDialog(InWindowDialog.resolveMainFrameAllowingActive(parent), message, title, messageType);
    }

    public static int showConfirmDialog(Component parent, Object message, String title, int optionType) {
        return showConfirmDialog(parent, message, title, optionType, JOptionPane.PLAIN_MESSAGE);
    }

    public static int showConfirmDialog(Component parent, Object message, String title, int optionType, int messageType) {
        JOptionPane pane = createPane(message, messageType, optionType, null, null, null);
        showOptionPane(parent, title, pane);
        return readIntegerValue(pane.getValue());
    }

    public static int showOptionDialog(
            Component parent,
            Object message,
            String title,
            int optionType,
            int messageType,
            Object[] options,
            Object initialValue) {
        return showOptionDialog(parent, message, title, optionType, messageType, null, options, initialValue);
    }

    public static int showOptionDialog(
            Component parent,
            Object message,
            String title,
            int optionType,
            int messageType,
            Icon icon,
            Object[] options,
            Object initialValue) {
        JOptionPane pane = createPane(message, messageType, optionType, icon, options, initialValue);
        showOptionPane(parent, title, pane);
        return readOptionValue(pane.getValue(), options);
    }

    public static int showForegroundOptionDialog(
            Component parent,
            Object message,
            String title,
            int optionType,
            int messageType,
            Icon icon,
            Object[] options,
            Object initialValue) {
        MainFrame mainFrame = InWindowDialog.resolveMainFrameAllowingActive(parent);
        return showOptionDialog(mainFrame != null ? mainFrame : parent, message, title, optionType, messageType, icon, options, initialValue);
    }

    public static String showInputDialog(Component parent, Object message, Object initialSelectionValue) {
        return showInputDialog(parent, message, null, JOptionPane.PLAIN_MESSAGE, initialSelectionValue);
    }

    public static String showInputDialog(Component parent, Object message, String title, int messageType) {
        return showInputDialog(parent, message, title, messageType, null);
    }

    public static String showInputDialog(
            Component parent,
            Object message,
            String title,
            int messageType,
            Object initialSelection) {
        JOptionPane pane = createPane(message, messageType, JOptionPane.OK_CANCEL_OPTION, null, null, initialSelection);
        pane.setWantsInput(true);
        showOptionPane(parent, title, pane);
        Object value = pane.getInputValue();
        if (value == null || value == JOptionPane.UNINITIALIZED_VALUE) {
            return null;
        }
        return value.toString();
    }

    private static JOptionPane createPane(
            Object message,
            int messageType,
            int optionType,
            Icon icon,
            Object[] options,
            Object initialValue) {
        applyLocalizedButtonTexts();
        Icon resolvedIcon = resolveIcon(messageType, icon);
        if (options == null && initialValue == null) {
            return new JOptionPane(message, messageType, optionType, resolvedIcon);
        }
        return new JOptionPane(message, messageType, optionType, resolvedIcon, options, initialValue);
    }

    private static Icon resolveIcon(int messageType, Icon explicitIcon) {
        if (explicitIcon != null) {
            return explicitIcon;
        }
        if (messageType == JOptionPane.PLAIN_MESSAGE) {
            return null;
        }
        return dialogIcon();
    }

    private static Icon dialogIcon() {
        if (dialogIcon == null) {
            dialogIcon = UiResourceLoader.loadDialogIcon(
                    AssetStyles.class,
                    AssetStyles.META_DIALOG_ICON,
                    DIALOG_ICON_SIZE_PX);
        }
        return dialogIcon;
    }

    private static void showOptionPane(Component parent, String title, JOptionPane pane) {
        MainFrame mainFrame = InWindowDialog.resolveMainFrameAllowingActive(parent);
        String resolvedTitle = title != null ? title : LanguageStrings.APP_DISPLAY_NAME;
        if (mainFrame != null && mainFrame.isDisplayable()) {
            InWindowDialog dialog = new InWindowDialog(mainFrame, resolvedTitle, Dialog.ModalityType.APPLICATION_MODAL);
            dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
            JPanel wrapper = new JPanel(new BorderLayout());
            wrapper.setBackground(AssetStyles.UI_BG_PRIMARY);
            wrapper.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
            pane.setBackground(AssetStyles.UI_BG_PRIMARY);
            wrapper.add(pane, BorderLayout.CENTER);
            dialog.getContentPane().add(wrapper, BorderLayout.CENTER);

            pane.addPropertyChangeListener(evt -> {
                String prop = evt.getPropertyName();
                if (!dialog.isDisposed()
                        && JOptionPane.VALUE_PROPERTY.equals(prop)
                        && evt.getNewValue() != null
                        && evt.getNewValue() != JOptionPane.UNINITIALIZED_VALUE) {
                    dialog.dispose();
                }
            });
            dialog.addWindowListener(new WindowAdapter() {
                @Override
                public void windowOpened(WindowEvent e) {
                    pane.selectInitialValue();
                }

                @Override
                public void windowClosing(WindowEvent e) {
                    pane.setValue(Integer.valueOf(JOptionPane.CLOSED_OPTION));
                    dialog.dispose();
                }
            });
            EdgeTriggeredKeyBindings.bind(
                    dialog.getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW),
                    dialog.getRootPane().getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT),
                    dialog.getRootPane().getActionMap(),
                    KeyEvent.VK_ESCAPE,
                    "optionPaneEscape",
                    () -> {
                        pane.setValue(Integer.valueOf(JOptionPane.CLOSED_OPTION));
                        dialog.dispose();
                    });

            UiDialogUtils.prepareDialog(dialog, mainFrame);
            styleOptionPaneButtons(pane);
            dialog.pack();
            SfxService.play(SoundEffects.POPUP);
            dialog.setVisible(true);
            dialog.dispose();
            return;
        }

        Window fallbackOwner = UiDialogUtils.resolveForegroundOwner(parent);
        JDialog fallbackDialog = pane.createDialog(fallbackOwner, resolvedTitle);
        UiDialogUtils.prepareDialog(fallbackDialog, parent);
        styleOptionPaneButtons(pane);
        SfxService.play(SoundEffects.POPUP);
        fallbackDialog.setVisible(true);
        fallbackDialog.dispose();
    }

    private static void styleOptionPaneButtons(Container container) {
        for (Component comp : container.getComponents()) {
            if (comp instanceof AbstractButton button) {
                AssetStyles.styleButton(button);
            } else if (comp instanceof Container nested) {
                styleOptionPaneButtons(nested);
            }
        }
    }

    private static int readIntegerValue(Object value) {
        if (value instanceof Integer integer) {
            return integer;
        }
        return JOptionPane.CLOSED_OPTION;
    }

    private static int readOptionValue(Object value, Object[] options) {
        int integerValue = readIntegerValue(value);
        if (integerValue != JOptionPane.CLOSED_OPTION) {
            return integerValue;
        }
        if (value != null && options != null) {
            for (int i = 0; i < options.length; i++) {
                if (value.equals(options[i])) {
                    return i;
                }
            }
        }
        return JOptionPane.CLOSED_OPTION;
    }
}
