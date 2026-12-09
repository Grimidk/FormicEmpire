package com.grimidk.formicempire.classes.interfaces.ui.util;

import com.grimidk.formicempire.classes.infrasctructure.i18n.LanguageStrings;
import com.grimidk.formicempire.classes.interfaces.MainFrame;
import com.grimidk.formicempire.classes.interfaces.ui.AssetStyles;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JPanel;
import javax.swing.JRootPane;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.LayoutManager;
import java.awt.SecondaryLoop;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.WindowEvent;
import java.awt.event.WindowListener;
import java.util.concurrent.CopyOnWriteArrayList;

public class InWindowDialog extends JPanel implements WindowConstants {

    private static final int TITLE_BAR_HEIGHT = Math.max(28, AssetStyles.MIN_CONTROL_HIT_SIZE + 8);
    private static Window fallbackEventSource;

    private final Component owner;
    private final MainFrame mainFrame;
    private final JRootPane dialogRootPane;
    private final JPanel titleBar;
    private final JLabel titleLabel;
    private final JButton titleCloseButton;
    private final CopyOnWriteArrayList<WindowListener> windowListeners = new CopyOnWriteArrayList<>();

    private Dialog.ModalityType modalityType;
    private int defaultCloseOperation = WindowConstants.HIDE_ON_CLOSE;
    private boolean undecorated;
    private boolean fillParent;
    private boolean disposed;
    private boolean shownOnce;
    private SecondaryLoop modalLoop;
    private boolean rootPaneCheckingEnabled;

    public InWindowDialog(Component owner) {
        this(owner, "", Dialog.ModalityType.APPLICATION_MODAL);
    }

    public InWindowDialog(Component owner, String title) {
        this(owner, title, Dialog.ModalityType.APPLICATION_MODAL);
    }

    public InWindowDialog(Component owner, String title, boolean modal) {
        this(owner, title, modal ? Dialog.ModalityType.APPLICATION_MODAL : Dialog.ModalityType.MODELESS);
    }

    public InWindowDialog(Component owner, String title, Dialog.ModalityType modalityType) {
        super(new BorderLayout());
        this.owner = owner;
        this.mainFrame = resolveMainFrame(owner);
        this.modalityType = modalityType != null ? modalityType : Dialog.ModalityType.APPLICATION_MODAL;

        this.dialogRootPane = new JRootPane();
        this.dialogRootPane.getContentPane().setLayout(new BorderLayout());
        this.dialogRootPane.getContentPane().setBackground(AssetStyles.UI_BG_PRIMARY);

        this.titleBar = new JPanel(new BorderLayout(8, 0));
        this.titleBar.setBackground(AssetStyles.UI_BG_SECONDARY);
        this.titleBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, AssetStyles.BORDER_THICKNESS_INTERNAL, 0, AssetStyles.BORDER_COLOR),
                new EmptyBorder(4, 10, 4, 6)));
        this.titleBar.setPreferredSize(new Dimension(0, TITLE_BAR_HEIGHT));

        this.titleLabel = new JLabel(title != null ? title : "");
        this.titleLabel.setFont(AssetStyles.FONT_BOLD);
        this.titleLabel.setForeground(AssetStyles.FONT_COLOR_HEADER);
        this.titleLabel.setVerticalAlignment(SwingConstants.CENTER);

        this.titleCloseButton = new JButton();
        this.titleCloseButton.setFocusable(false);
        configureCloseButton(this.titleCloseButton);
        this.titleCloseButton.addActionListener(e -> triggerTitleBarClose());

        JPanel closeWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        closeWrap.setOpaque(false);
        closeWrap.add(this.titleCloseButton);

        this.titleBar.add(this.titleLabel, BorderLayout.CENTER);
        this.titleBar.add(closeWrap, BorderLayout.EAST);

        setBorder(BorderFactory.createLineBorder(AssetStyles.BORDER_COLOR, AssetStyles.BORDER_THICKNESS_EXTERNAL));
        setBackground(AssetStyles.UI_BG_PRIMARY);
        super.addImpl(this.titleBar, BorderLayout.NORTH, -1);
        super.addImpl(this.dialogRootPane, BorderLayout.CENTER, -1);
        this.rootPaneCheckingEnabled = true;

        super.setVisible(false);
        syncTitleBarCloseVisibility();
    }

    private void configureCloseButton(JButton button) {
        Icon closeIcon = UiResourceLoader.loadDialogIcon(InWindowDialog.class, "/icons/ui/Close.png", 14);
        AssetStyles.styleIconButton(button);
        if (closeIcon != null) {
            button.setIcon(closeIcon);
            button.setText("");
        } else {
            button.setText("X");
        }
        int hit = Math.max(AssetStyles.MIN_CONTROL_HIT_SIZE, 22);
        Dimension size = new Dimension(hit, hit);
        button.setPreferredSize(size);
        button.setMinimumSize(size);
        button.setMaximumSize(size);
        button.setToolTipText(LanguageStrings.get(LanguageStrings.UI_CLOSE));
    }

    public static MainFrame resolveMainFrame(Component owner) {
        if (owner == null) {
            return null;
        }
        if (owner instanceof MainFrame mf) {
            return mf;
        }
        if (owner instanceof InWindowDialog dialog && dialog.mainFrame != null) {
            return dialog.mainFrame;
        }
        InWindowDialog ancestorDialog = findAncestor(owner);
        if (ancestorDialog != null && ancestorDialog.mainFrame != null) {
            return ancestorDialog.mainFrame;
        }
        Window ancestorWindow = owner instanceof Window w ? w : SwingUtilities.getWindowAncestor(owner);
        if (ancestorWindow instanceof MainFrame mf) {
            return mf;
        }
        return null;
    }

    public static MainFrame resolveMainFrameAllowingActive(Component parent) {
        MainFrame mf = resolveMainFrame(parent);
        if (mf != null) {
            return mf;
        }
        for (Window w : Window.getWindows()) {
            if (w instanceof MainFrame candidate && candidate.isDisplayable()) {
                return candidate;
            }
        }
        return null;
    }

    public static InWindowDialog findAncestor(Component component) {
        for (Component cur = component; cur != null; cur = cur.getParent()) {
            if (cur instanceof InWindowDialog dialog) {
                return dialog;
            }
        }
        return null;
    }

    public MainFrame getMainFrame() {
        return mainFrame;
    }

    public Window getOwner() {
        if (mainFrame != null) {
            return mainFrame;
        }
        if (owner instanceof Window window) {
            return window;
        }
        return owner != null ? SwingUtilities.getWindowAncestor(owner) : null;
    }

    public String getTitle() {
        return titleLabel.getText();
    }

    public void setTitle(String title) {
        titleLabel.setText(title != null ? title : "");
    }

    public boolean isUndecorated() {
        return undecorated;
    }

    public void setUndecorated(boolean undecorated) {
        this.undecorated = undecorated;
        titleBar.setVisible(!undecorated);
        if (undecorated) {
            setBorder(null);
        } else {
            setBorder(BorderFactory.createLineBorder(AssetStyles.BORDER_COLOR, AssetStyles.BORDER_THICKNESS_EXTERNAL));
        }
    }

    public boolean isFillParent() {
        return fillParent;
    }

    public void setFillParent(boolean fillParent) {
        this.fillParent = fillParent;
        if (fillParent && !undecorated) {
            setBorder(null);
        }
        if (mainFrame != null && mainFrame.getDialogOverlayHost() != null
                && mainFrame.getDialogOverlayHost().getTopDialog() == this) {
            mainFrame.getDialogOverlayHost().layoutTopDialog();
        }
    }

    public Dialog.ModalityType getModalityType() {
        return modalityType;
    }

    public void setModalityType(Dialog.ModalityType modalityType) {
        this.modalityType = modalityType != null ? modalityType : Dialog.ModalityType.APPLICATION_MODAL;
    }

    public boolean isModal() {
        return modalityType != Dialog.ModalityType.MODELESS;
    }

    public void setModal(boolean modal) {
        setModalityType(modal ? Dialog.ModalityType.APPLICATION_MODAL : Dialog.ModalityType.MODELESS);
    }

    public int getDefaultCloseOperation() {
        return defaultCloseOperation;
    }

    public void setDefaultCloseOperation(int operation) {
        this.defaultCloseOperation = operation;
        syncTitleBarCloseVisibility();
    }

    public void setResizable(boolean resizable) {
    }

    public void setAlwaysOnTop(boolean alwaysOnTop) {
    }

    public void setLocationRelativeTo(Component c) {
    }

    public boolean isDisposed() {
        return disposed;
    }

    public boolean isDialogAlive() {
        return !disposed;
    }

    public void refreshOverlayChromeTheme() {
        setBackground(AssetStyles.UI_BG_PRIMARY);
        if (!undecorated && !fillParent) {
            setBorder(BorderFactory.createLineBorder(AssetStyles.BORDER_COLOR, AssetStyles.BORDER_THICKNESS_EXTERNAL));
        }
        titleBar.setBackground(AssetStyles.UI_BG_SECONDARY);
        titleBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, AssetStyles.BORDER_THICKNESS_INTERNAL, 0, AssetStyles.BORDER_COLOR),
                new EmptyBorder(4, 10, 4, 6)));
        titleLabel.setFont(AssetStyles.FONT_BOLD);
        titleLabel.setForeground(AssetStyles.FONT_COLOR_HEADER);
        configureCloseButton(titleCloseButton);
        dialogRootPane.getContentPane().setBackground(AssetStyles.UI_BG_PRIMARY);
    }

    public void refreshOverlayChromeTranslations() {
        titleCloseButton.setToolTipText(LanguageStrings.get(LanguageStrings.UI_CLOSE));
    }

    protected void onRestoredToFront() {
    }

    @Override
    public JRootPane getRootPane() {
        return dialogRootPane;
    }

    public Container getContentPane() {
        return dialogRootPane.getContentPane();
    }

    public void setContentPane(Container contentPane) {
        dialogRootPane.setContentPane(contentPane);
    }

    public JLayeredPane getLayeredPane() {
        return dialogRootPane.getLayeredPane();
    }

    public Component getGlassPane() {
        return dialogRootPane.getGlassPane();
    }

    public void setGlassPane(Component glassPane) {
        dialogRootPane.setGlassPane(glassPane);
    }

    @Override
    public void setLayout(LayoutManager mgr) {
        if (rootPaneCheckingEnabled) {
            dialogRootPane.getContentPane().setLayout(mgr);
        } else {
            super.setLayout(mgr);
        }
    }

    @Override
    protected void addImpl(Component comp, Object constraints, int index) {
        if (rootPaneCheckingEnabled) {
            dialogRootPane.getContentPane().add(comp, constraints, index);
        } else {
            super.addImpl(comp, constraints, index);
        }
    }

    @Override
    public void remove(Component comp) {
        if (rootPaneCheckingEnabled) {
            dialogRootPane.getContentPane().remove(comp);
        } else {
            super.remove(comp);
        }
    }

    @Override
    public void removeAll() {
        if (rootPaneCheckingEnabled) {
            dialogRootPane.getContentPane().removeAll();
        } else {
            super.removeAll();
        }
    }

    @Override
    public void validate() {
        super.validate();
        if (!isDisplayable()) {
            layoutTreeWithoutPeer(this);
        }
    }

    private static void layoutTreeWithoutPeer(Container container) {
        container.doLayout();
        int count = container.getComponentCount();
        for (int i = 0; i < count; i++) {
            Component child = container.getComponent(i);
            if (child instanceof Container nested) {
                layoutTreeWithoutPeer(nested);
            }
        }
    }

    public void pack() {
        Dimension contentPref = dialogRootPane.getPreferredSize();
        Dimension existingPref = isPreferredSizeSet() ? getPreferredSize() : null;
        int titleH = (!undecorated && titleBar.isVisible()) ? TITLE_BAR_HEIGHT : 0;
        int w = contentPref != null ? contentPref.width : 0;
        int h = (contentPref != null ? contentPref.height : 0) + titleH;
        if (existingPref != null) {
            w = Math.max(w, existingPref.width);
            h = Math.max(h, existingPref.height);
        }
        if (w <= 0 || h <= 0) {
            Dimension fallback = AssetStyles.DEFAULT_DIALOG_SIZE;
            w = Math.max(w, fallback.width);
            h = Math.max(h, fallback.height);
        }
        super.setSize(w, h);
        validate();
        if (mainFrame != null && mainFrame.getDialogOverlayHost() != null
                && mainFrame.getDialogOverlayHost().getTopDialog() == this) {
            mainFrame.getDialogOverlayHost().layoutTopDialog();
        }
    }

    void applyHostBounds(int x, int y, int width, int height) {
        super.setBounds(x, y, width, height);
        validate();
    }

    void setOverlayVisibleInternal(boolean visible) {
        super.setVisible(visible);
    }

    @Override
    public boolean isShowing() {
        if (mainFrame == null) {
            return isVisible() && !disposed;
        }
        return super.isShowing();
    }

    @Override
    public void setVisible(boolean visible) {
        if (visible) {
            disposed = false;
            DialogOverlayHost host = mainFrame != null ? mainFrame.getDialogOverlayHost() : null;
            if (host != null) {
                if (getWidth() <= 0 || getHeight() <= 0) {
                    pack();
                }
                host.showDialog(this);
                if (!shownOnce) {
                    shownOnce = true;
                    fireWindowEvent(WindowEvent.WINDOW_OPENED);
                }
                if (modalityType != Dialog.ModalityType.MODELESS
                        && SwingUtilities.isEventDispatchThread()
                        && mainFrame.isDisplayable()
                        && isVisible()
                        && !disposed) {
                    SecondaryLoop loop = Toolkit.getDefaultToolkit().getSystemEventQueue().createSecondaryLoop();
                    this.modalLoop = loop;
                    try {
                        loop.enter();
                    } finally {
                        if (this.modalLoop == loop) {
                            this.modalLoop = null;
                        }
                    }
                }
            } else {
                if (getWidth() <= 0 || getHeight() <= 0) {
                    pack();
                }
                super.setVisible(true);
                if (!shownOnce) {
                    shownOnce = true;
                    fireWindowEvent(WindowEvent.WINDOW_OPENED);
                }
            }
        } else {
            exitModalLoop();
            DialogOverlayHost host = mainFrame != null ? mainFrame.getDialogOverlayHost() : null;
            if (host != null) {
                host.hideDialog(this);
            }
            super.setVisible(false);
        }
    }

    public void toFront() {
        if (mainFrame != null && mainFrame.getDialogOverlayHost() != null) {
            mainFrame.getDialogOverlayHost().promoteToFront(this);
        }
    }

    public void dispose() {
        if (disposed) {
            return;
        }
        disposed = true;
        exitModalLoop();
        DialogOverlayHost host = mainFrame != null ? mainFrame.getDialogOverlayHost() : null;
        if (host != null) {
            host.hideDialog(this);
        }
        super.setVisible(false);
        fireWindowEvent(WindowEvent.WINDOW_CLOSED);
    }

    private void exitModalLoop() {
        SecondaryLoop loop = this.modalLoop;
        if (loop != null) {
            this.modalLoop = null;
            loop.exit();
        }
    }

    private void triggerTitleBarClose() {
        fireWindowEvent(WindowEvent.WINDOW_CLOSING);
        if (disposed) {
            return;
        }
        if (defaultCloseOperation == WindowConstants.DISPOSE_ON_CLOSE) {
            dispose();
        } else if (defaultCloseOperation == WindowConstants.HIDE_ON_CLOSE) {
            setVisible(false);
        }
    }

    public void addWindowListener(WindowListener l) {
        if (l != null) {
            windowListeners.addIfAbsent(l);
            syncTitleBarCloseVisibility();
        }
    }

    public void removeWindowListener(WindowListener l) {
        if (l != null) {
            windowListeners.remove(l);
            syncTitleBarCloseVisibility();
        }
    }

    private void syncTitleBarCloseVisibility() {
        boolean canClose = defaultCloseOperation != WindowConstants.DO_NOTHING_ON_CLOSE || !windowListeners.isEmpty();
        titleCloseButton.setVisible(canClose);
    }

    private void fireWindowEvent(int id) {
        if (windowListeners.isEmpty()) {
            return;
        }
        Window src = mainFrame != null ? mainFrame : getFallbackEventSource();
        WindowEvent event = new WindowEvent(src, id);
        for (WindowListener listener : windowListeners) {
            switch (id) {
                case WindowEvent.WINDOW_OPENED -> listener.windowOpened(event);
                case WindowEvent.WINDOW_CLOSING -> listener.windowClosing(event);
                case WindowEvent.WINDOW_CLOSED -> listener.windowClosed(event);
                default -> {
                }
            }
        }
    }

    private static Window getFallbackEventSource() {
        if (fallbackEventSource == null) {
            fallbackEventSource = new JDialog();
        }
        return fallbackEventSource;
    }
}
