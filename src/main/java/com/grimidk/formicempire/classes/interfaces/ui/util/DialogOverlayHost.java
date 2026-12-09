package com.grimidk.formicempire.classes.interfaces.ui.util;

import com.grimidk.formicempire.classes.interfaces.MainFrame;
import com.grimidk.formicempire.classes.interfaces.ui.AssetStyles;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.Dimension;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseMotionAdapter;
import java.awt.event.MouseWheelEvent;
import java.util.ArrayList;
import java.util.List;

public class DialogOverlayHost extends JPanel {

    private static final int MARGIN_PX = 24;

    private final MainFrame mainFrame;
    private final List<InWindowDialog> stack = new ArrayList<>();

    public DialogOverlayHost(MainFrame mainFrame) {
        this.mainFrame = mainFrame;
        setLayout(null);
        setOpaque(true);
        setBackground(AssetStyles.BACKGROUND_DARK);
        setVisible(false);

        addMouseListener(new MouseAdapter() {});
        addMouseMotionListener(new MouseMotionAdapter() {});
        addMouseWheelListener(MouseWheelEvent::consume);
    }

    public boolean hasActiveDialog() {
        return !stack.isEmpty();
    }

    public InWindowDialog getTopDialog() {
        return stack.isEmpty() ? null : stack.get(stack.size() - 1);
    }

    public void showDialog(InWindowDialog dialog) {
        if (dialog == null) {
            return;
        }
        boolean wasEmpty = stack.isEmpty();

        for (InWindowDialog existing : stack) {
            if (existing != dialog) {
                existing.setOverlayVisibleInternal(false);
            }
        }

        stack.remove(dialog);
        stack.add(dialog);

        if (dialog.getParent() != this) {
            add(dialog);
        }
        setComponentZOrder(dialog, 0);
        dialog.setOverlayVisibleInternal(true);

        if (wasEmpty) {
            setVisible(true);
            if (mainFrame != null) {
                mainFrame.onOverlayStackChanged(true);
            }
        }

        layoutTopDialog();
        revalidate();
        repaint();

        if (mainFrame != null) {
            mainFrame.applyGameCursors(dialog);
        }
        SwingUtilities.invokeLater(() -> {
            if (getTopDialog() == dialog && dialog.isVisible()) {
                if (!dialog.requestFocusInWindow() && dialog.getRootPane() != null) {
                    dialog.getRootPane().requestFocusInWindow();
                }
            }
        });
    }

    public void hideDialog(InWindowDialog dialog) {
        if (dialog == null) {
            return;
        }
        boolean removed = stack.remove(dialog);
        if (dialog.getParent() == this) {
            remove(dialog);
        }
        dialog.setOverlayVisibleInternal(false);

        if (!stack.isEmpty()) {
            InWindowDialog next = stack.get(stack.size() - 1);
            if (next.getParent() != this) {
                add(next);
            }
            setComponentZOrder(next, 0);
            next.setOverlayVisibleInternal(true);
            layoutTopDialog();
            next.onRestoredToFront();
            if (mainFrame != null) {
                mainFrame.applyGameCursors(next);
            }
            revalidate();
            repaint();
            SwingUtilities.invokeLater(() -> {
                if (getTopDialog() == next && next.isVisible()) {
                    next.requestFocusInWindow();
                }
            });
        } else if (removed || isVisible()) {
            setVisible(false);
            revalidate();
            repaint();
            if (mainFrame != null) {
                mainFrame.onOverlayStackChanged(false);
            }
        }
    }

    public void promoteToFront(InWindowDialog dialog) {
        if (dialog == null || !stack.contains(dialog)) {
            return;
        }
        if (getTopDialog() == dialog) {
            layoutTopDialog();
            return;
        }
        showDialog(dialog);
    }

    public void layoutTopDialog() {
        InWindowDialog top = getTopDialog();
        if (top == null) {
            return;
        }
        int hostW = Math.max(0, getWidth());
        int hostH = Math.max(0, getHeight());
        if (hostW <= 0 || hostH <= 0) {
            return;
        }
        if (top.isFillParent()) {
            top.applyHostBounds(0, 0, hostW, hostH);
            return;
        }

        Dimension requested = top.getSize();
        Dimension pref = top.getPreferredSize();
        int targetW = requested.width > 0 ? requested.width : (pref != null ? pref.width : AssetStyles.DEFAULT_DIALOG_SIZE.width);
        int targetH = requested.height > 0 ? requested.height : (pref != null ? pref.height : AssetStyles.DEFAULT_DIALOG_SIZE.height);

        int maxW = Math.max(100, hostW - MARGIN_PX);
        int maxH = Math.max(100, hostH - MARGIN_PX);
        int w = Math.min(targetW, maxW);
        int h = Math.min(targetH, maxH);

        Dimension min = top.getMinimumSize();
        if (min != null) {
            w = Math.max(w, Math.min(min.width, hostW));
            h = Math.max(h, Math.min(min.height, hostH));
        }

        int x = Math.max(0, (hostW - w) / 2);
        int y = Math.max(0, (hostH - h) / 2);
        top.applyHostBounds(x, y, w, h);
    }

    public void onHostResized() {
        if (!stack.isEmpty()) {
            layoutTopDialog();
            revalidate();
            repaint();
        }
    }

    public void disposeAll() {
        if (stack.isEmpty()) {
            setVisible(false);
            return;
        }
        List<InWindowDialog> copy = new ArrayList<>(stack);
        for (int i = copy.size() - 1; i >= 0; i--) {
            copy.get(i).dispose();
        }
    }

    public void refreshTheme() {
        setBackground(AssetStyles.BACKGROUND_DARK);
        for (InWindowDialog dialog : new ArrayList<>(stack)) {
            dialog.refreshOverlayChromeTheme();
            AssetStyles.applyThemeToContainer(dialog.getContentPane());
        }
    }

    public void refreshTranslations() {
        for (InWindowDialog dialog : new ArrayList<>(stack)) {
            dialog.refreshOverlayChromeTranslations();
            UiIconTooltips.refreshTree(dialog);
        }
    }
}
