package com.typemaster;

import javax.swing.*;
public class TypingTutorSimple {
    public static void main(String[] args) {
        System.out.println("Simple started");
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Simple Test");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(600, 400);
            frame.add(new JButton("测试按钮"));
            frame.setVisible(true);
        });
    }
}
