package com.typemaster;

import javax.swing.*;
public class MinimalTest {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Minimal Test");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(400, 300);
            JButton button = new JButton("Hello");
            frame.add(button);
            frame.setVisible(true);
        });
    }
}
