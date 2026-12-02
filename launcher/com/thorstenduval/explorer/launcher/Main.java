package com.thorstenduval.explorer.launcher;

import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.nio.file.Path;
import java.nio.file.Paths;
import javax.swing.*;

/**
 * Explorer: asks for your copy of the game jar and builds the game for this computer.
 *   (no arguments)                       window
 *   --build <game.jar> [--out <folder>]  the same without a window
 */
public final class Main {
    public static void main(String[] args) throws Exception {
        if (args.length > 0 && args[0].equals("--build")) {
            if (args.length < 2) { System.err.println("usage: --build <game.jar> [--out <folder>]"); System.exit(2); }
            Path out = Builder.defaultOutput();
            for (int i = 2; i + 1 < args.length; i++) if (args[i].equals("--out")) out = Paths.get(args[i + 1]);
            Path payload = Builder.findPayload();
            if (payload == null) { System.err.println(Builder.NO_SOURCE); System.exit(1); }
            try {
                Builder.build(Paths.get(args[1]), out, payload, System.out::println);
            } catch (Exception e) {
                System.err.println("Failed: " + e.getMessage());
                System.exit(1);
            }
            return;
        }
        System.setProperty("apple.awt.application.name", "Explorer");   // macOS menu bar name
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception ignored) { }
        SwingUtilities.invokeLater(Main::window);
    }

    private static void window() {
        JFrame f = new JFrame("Explorer");
        f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JTextArea intro = new JTextArea(
            "Explorer builds Orcs & Elves (the 2007 phone game by Electronic Arts) for this computer, from your own copy of the game.\n\n"
          + "The game is not included. Get the jar yourself, at your own risk; it is already on the web:\n"
          + JarCheck.DOWNLOAD_URL + "\n\n"
          + "Tested with version " + JarCheck.TESTED_VERSION + " (the Nokia 6280 build, SHA-256 " + JarCheck.TESTED_SHA256.substring(0, 12) + "...). Other versions may not work.");
        intro.setEditable(false); intro.setLineWrap(true); intro.setWrapStyleWord(true); intro.setOpaque(false);
        intro.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));

        JTextField jarField = new JTextField(34);
        JButton browse = new JButton("Choose jar...");
        JTextField outField = new JTextField(Builder.defaultOutput().toString(), 34);
        JButton outBrowse = new JButton("Choose folder...");
        JButton copy = new JButton("Copy link");
        JButton build = new JButton("Build");
        JButton open = new JButton("Open folder");
        open.setEnabled(false);
        JTextArea log = new JTextArea(12, 60);
        log.setEditable(false);
        log.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));

        browse.addActionListener(e -> {
            JFileChooser c = new JFileChooser();
            c.setDialogTitle("Orcs and Elves jar");
            if (c.showOpenDialog(f) == JFileChooser.APPROVE_OPTION) jarField.setText(c.getSelectedFile().getPath());
        });
        outBrowse.addActionListener(e -> {
            JFileChooser c = new JFileChooser(outField.getText());
            c.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
            if (c.showOpenDialog(f) == JFileChooser.APPROVE_OPTION) outField.setText(c.getSelectedFile().getPath());
        });
        copy.addActionListener(e -> Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(JarCheck.DOWNLOAD_URL), null));
        open.addActionListener(e -> {
            try { Desktop.getDesktop().open(Paths.get(outField.getText()).toFile()); } catch (Exception ex) { log.append("Cannot open the folder: " + ex.getMessage() + "\n"); }
        });
        build.addActionListener(e -> {
            String jar = jarField.getText().trim();
            if (jar.isEmpty()) { log.append("Choose the game jar first.\n"); return; }
            Path payload = Builder.findPayload();
            if (payload == null) { log.append(Builder.NO_SOURCE + "\n"); return; }
            build.setEnabled(false); open.setEnabled(false);
            Path out = Paths.get(outField.getText().trim());
            new Thread(() -> {
                try {
                    Builder.build(Paths.get(jar), out, payload, s -> SwingUtilities.invokeLater(() -> log.append(s + "\n")));
                    SwingUtilities.invokeLater(() -> open.setEnabled(true));
                } catch (Exception ex) {
                    SwingUtilities.invokeLater(() -> log.append("Failed: " + ex.getMessage() + "\n"));
                } finally {
                    SwingUtilities.invokeLater(() -> build.setEnabled(true));
                }
            }, "build").start();
        });

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(3, 3, 3, 3); g.anchor = GridBagConstraints.WEST; g.fill = GridBagConstraints.HORIZONTAL;
        g.gridy = 0; g.gridx = 0; form.add(new JLabel("Game jar"), g);
        g.gridx = 1; g.weightx = 1; form.add(jarField, g); g.gridx = 2; g.weightx = 0; form.add(browse, g);
        g.gridy = 1; g.gridx = 0; form.add(new JLabel("Put the game in"), g);
        g.gridx = 1; g.weightx = 1; form.add(outField, g); g.gridx = 2; g.weightx = 0; form.add(outBrowse, g);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        buttons.add(build); buttons.add(open); buttons.add(copy);

        JPanel top = new JPanel(new BorderLayout());
        top.add(intro, BorderLayout.NORTH); top.add(form, BorderLayout.CENTER); top.add(buttons, BorderLayout.SOUTH);
        JPanel root = new JPanel(new BorderLayout(0, 6));
        root.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        root.add(top, BorderLayout.NORTH);
        root.add(new JScrollPane(log), BorderLayout.CENTER);
        f.setContentPane(root);
        f.pack();
        f.setLocationRelativeTo(null);
        f.setVisible(true);
    }
}
