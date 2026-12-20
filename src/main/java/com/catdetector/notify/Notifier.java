package com.catdetector.notify;

import java.awt.AWTException;
import java.awt.Color;
import java.awt.GraphicsEnvironment;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.SystemTray;
import java.awt.Toolkit;
import java.awt.TrayIcon;
import java.awt.image.BufferedImage;

/**
 * Desktop notification when the cat arrives: a system tray balloon (a toast on Windows 10/11) plus a sound.
 * Falls back to the sound alone where there is no system tray (e.g. headless or some Linux desktops).
 */
public final class Notifier implements AutoCloseable {

    private final TrayIcon trayIcon;

    private Notifier(TrayIcon trayIcon) {
        this.trayIcon = trayIcon;
    }

    /** @return a notifier; check {@link #hasDesktopNotifications()} to see if toasts are available */
    public static Notifier create() {
        if (GraphicsEnvironment.isHeadless() || !SystemTray.isSupported()) {
            return new Notifier(null);
        }
        TrayIcon icon = new TrayIcon(icon(), "Cat on table detector");
        icon.setImageAutoSize(true);
        try {
            SystemTray.getSystemTray().add(icon);
            return new Notifier(icon);
        } catch (AWTException e) {
            return new Notifier(null);
        }
    }

    public boolean hasDesktopNotifications() {
        return trayIcon != null;
    }

    public void notify(String title, String message) {
        if (trayIcon != null) {
            trayIcon.displayMessage(title, message, TrayIcon.MessageType.INFO);
        }
        if (!GraphicsEnvironment.isHeadless()) {
            Toolkit.getDefaultToolkit().beep();
        }
    }

    @Override
    public void close() {
        if (trayIcon != null) {
            SystemTray.getSystemTray().remove(trayIcon);
        }
    }

    /** A small orange dot, so the app is recognizable in the tray. */
    private static BufferedImage icon() {
        BufferedImage image = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(0xF2, 0x8C, 0x28));
        g.fillOval(2, 2, 28, 28);
        g.dispose();
        return image;
    }
}
