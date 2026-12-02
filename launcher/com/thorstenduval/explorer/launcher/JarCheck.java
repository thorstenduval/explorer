package com.thorstenduval.explorer.launcher;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.jar.JarFile;
import java.util.jar.Manifest;

/** Looks at the jar the player picked: is it the game, and is it the version that was tested. */
final class JarCheck {
    /** The one version this was tested with (MIDlet-Version 1.3.38, the Nokia 6280 build, 411729 bytes). */
    static final String TESTED_VERSION = "1.3.38";
    static final String TESTED_SHA256 = "091b723cefb20c178d90d3570a68c037afb1dd05a679167a2da87ea422156f9a";
    static final String DOWNLOAD_URL = "http://dedomil.net/games/701/download-jar/7850";

    final String sha256;
    final String name;
    final String version;
    final boolean isGame;
    final boolean isTested;

    private JarCheck(String sha256, String name, String version, boolean isGame) {
        this.sha256 = sha256;
        this.name = name;
        this.version = version;
        this.isGame = isGame;
        this.isTested = isGame && TESTED_SHA256.equalsIgnoreCase(sha256);
    }

    static JarCheck of(Path jar) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        try (InputStream in = Files.newInputStream(jar)) {
            byte[] buf = new byte[65536];
            for (int n; (n = in.read(buf)) > 0; ) md.update(buf, 0, n);
        }
        StringBuilder hex = new StringBuilder();
        for (byte b : md.digest()) hex.append(String.format("%02x", b));
        String name = null, version = null;
        boolean game = false;
        try (JarFile jf = new JarFile(jar.toFile())) {
            Manifest mf = jf.getManifest();
            if (mf != null) {
                name = mf.getMainAttributes().getValue("MIDlet-Name");
                version = mf.getMainAttributes().getValue("MIDlet-Version");
            }
            game = "Orcs and Elves".equals(name) && jf.getEntry("App.class") != null && jf.getEntry("maps.idx") != null;
        }
        return new JarCheck(hex.toString(), name, version, game);
    }
}
