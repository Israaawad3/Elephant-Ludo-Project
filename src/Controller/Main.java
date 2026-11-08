package Controller;

import javax.swing.*;

/** Entry point of the Ludo – Educational Edition application (Group Elephant). */
public class Main {
    /**
     * Starts the application.
     * @param args not used
     */
    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        try { UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName()); } catch (Exception ignored) {}
        AppController.get().start();
    }
}
