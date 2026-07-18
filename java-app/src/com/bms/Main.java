package com.bms;

import com.bms.ui.LoginFrame;

import javax.swing.*;

/**
 * Main — Application entry point for the Bank Management System.
 * 
 * Initializes the Swing look-and-feel and launches the login screen.
 * From login, users are routed to either the Customer or Admin dashboard
 * based on their role.
 */
public class Main {

    public static void main(String[] args) {
        System.out.println("=========================================");
        System.out.println("  Bank Management System v1.0");
        System.out.println("  ML-Powered Fraud Detection");
        System.out.println("=========================================");

        // Set Nimbus look and feel for a modern appearance
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception e) {
            System.out.println("[UI] Nimbus L&F not available, using system default.");
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ex) {
                // Fall back to default
            }
        }

        // Launch the login screen on the Event Dispatch Thread
        SwingUtilities.invokeLater(() -> {
            LoginFrame loginFrame = new LoginFrame();
            loginFrame.setVisible(true);
            System.out.println("[UI] Login screen launched.");
        });
    }
}
