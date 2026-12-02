package com.thorstenduval.explorer.launcher;

import java.io.IOException;
import java.io.InputStream;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import java.util.jar.*;
import java.util.stream.Stream;
import javax.tools.*;

/**
 * jar in, native app out: unpacks the resources of the player's jar, compiles the game source with the Java SE
 * shim, packs both into one runnable jar and, when the JDK has jpackage, wraps it into an app for this system
 * (Explorer.app on macOS, Explorer\Explorer.exe on Windows, Explorer/bin/Explorer on Linux).
 * Nothing is sent anywhere. The game's own files are only read from the jar the player chose.
 */
final class Builder {
    interface Log { void line(String s); }

    static final String NO_SOURCE = "This folder is incomplete: it needs shim/, mappings/ and patch/ next to launcher/. See the README.";
    static final Tools.Tool JADX = new Tools.Tool("jadx-1.5.6.zip", "https://github.com/skylot/jadx/releases/download/v1.5.6/jadx-1.5.6.zip",
        "545ea2be9c242511bc145755cf4bda2485ade42966e096f8b4d3da2a230e8974", "lib/jadx-1.5.6-all.jar", "73 MB");
    static final String APP_NAME = "Explorer";
    static final String MAIN_CLASS = "oe.Launcher";

    /** The kit folder: has shim/, mappings/ and patch/ (null when missing). */
    static Path findPayload() {
        List<Path> starts = new ArrayList<>();
        String p = System.getProperty("explorer.payload");
        if (p != null) starts.add(Paths.get(p));
        try {
            starts.add(Paths.get(Builder.class.getProtectionDomain().getCodeSource().getLocation().toURI()));
        } catch (Exception ignored) { }
        starts.add(Paths.get("").toAbsolutePath());
        for (Path s : starts)
            for (Path d = s.toAbsolutePath(); d != null; d = d.getParent())
                if (Files.isDirectory(d.resolve("patch")) && Files.isDirectory(d.resolve("mappings")) && Files.isDirectory(d.resolve("shim"))) return d;
        return null;
    }

    /** Where the app and the saves go by default: ~/Documents/Explorer. */
    static Path defaultOutput() {
        return Paths.get(System.getProperty("user.home"), "Documents", APP_NAME);
    }

    static Path build(Path jar, Path outDir, Path payload, Log log) throws Exception {
        log.line("Checking " + jar);
        JarCheck c = JarCheck.of(jar);
        if (!c.isGame) throw new IOException("This is not the Orcs and Elves jar (no MIDlet-Name \"Orcs and Elves\" / App.class).");
        log.line("Orcs and Elves " + c.version + ", SHA-256 " + c.sha256);
        if (c.isTested) log.line("This is the tested version.");
        else log.line("WARNING: this is not the version that was tested (" + JarCheck.TESTED_VERSION + ", SHA-256 " + JarCheck.TESTED_SHA256 + "). It may not work.");

        if (!Files.isRegularFile(payload.resolve("patch/fixes.patch")) || !Files.isRegularFile(payload.resolve("mappings/names.mapping"))) throw new IOException(NO_SOURCE);
        Files.createDirectories(outDir);
        Path work = Files.createTempDirectory(outDir, ".explorer-build-");   // inside outDir, so the final move stays on one file system
        try {
            Path classes = Files.createDirectories(work.resolve("classes"));
            log.line("Unpacking the game's data files");
            int files = unpackResources(jar, classes);
            log.line("  " + files + " files");

            Path src = prepareSource(jar, payload, work, log);
            log.line("Compiling");
            compile(payload, src, classes, log);

            Path appJar = work.resolve("input").resolve("explorer.jar");
            Files.createDirectories(appJar.getParent());
            log.line("Packing explorer.jar");
            pack(classes, appJar);

            Path icon = makeIcon(jar, work, log);
            Path result = null;
            String jp = Paths.get(System.getProperty("java.home"), "bin", windows() ? "jpackage.exe" : "jpackage").toString();
            if (Files.isExecutable(Paths.get(jp))) {
                result = jpackage(jp, appJar, work, outDir, icon, log);
            } else {
                log.line("jpackage not found in this JDK, so no native app is made.");
            }
            if (result == null) {
                Path kept = outDir.resolve("explorer.jar");
                Files.copy(appJar, kept, StandardCopyOption.REPLACE_EXISTING);
                log.line("Saved " + kept + "  (run it with: java -jar \"" + kept + "\")");
                result = kept;
            }
            log.line("Saves go to " + outDir.resolve("saves"));
            log.line("Done: " + result);
            return result;
        } finally {
            deleteTree(work);
        }
    }

    /**
     * The app icon is the game's own icon.png from the jar the player chose, converted for this system: .icns on macOS
     * (iconutil), .ico on Windows, .png elsewhere. Nothing of it is shipped; it is made at build time. Null when there is none.
     */
    private static Path makeIcon(Path jar, Path work, Log log) {
        try (JarFile jf = new JarFile(jar.toFile())) {
            JarEntry e = jf.getJarEntry("icon.png");
            if (e == null) { log.line("The jar has no icon.png: the app gets the default icon."); return null; }
            BufferedImage src;
            try (InputStream in = jf.getInputStream(e)) { src = javax.imageio.ImageIO.read(in); }
            if (src == null) return null;
            Path dir = Files.createDirectories(work.resolve("icon"));
            String os = System.getProperty("os.name", "").toLowerCase();
            Path out;
            if (os.contains("mac")) {
                Path set = Files.createDirectories(dir.resolve(APP_NAME + ".iconset"));
                int[][] sizes = {{16, 16}, {32, 16}, {32, 32}, {64, 32}, {128, 128}, {256, 128}, {256, 256}, {512, 256}, {512, 512}, {1024, 512}};
                for (int[] s : sizes) {
                    String n = "icon_" + s[1] + "x" + s[1] + (s[0] == s[1] ? "" : "@2x") + ".png";
                    javax.imageio.ImageIO.write(scaleIcon(src, s[0]), "png", set.resolve(n).toFile());
                }
                out = dir.resolve(APP_NAME + ".icns");
                Process pr = new ProcessBuilder("iconutil", "-c", "icns", set.toString(), "-o", out.toString()).redirectErrorStream(true).start();
                String msg = new String(pr.getInputStream().readAllBytes());
                if (pr.waitFor() != 0) { log.line("iconutil failed (" + msg.trim() + "): default icon."); return null; }
            } else if (windows()) {
                out = dir.resolve(APP_NAME + ".ico");
                int[] sizes = {16, 32, 48, 64, 128, 256};
                java.util.List<byte[]> pngs = new ArrayList<>();
                for (int s : sizes) {
                    java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
                    javax.imageio.ImageIO.write(scaleIcon(src, s), "png", bo);
                    pngs.add(bo.toByteArray());
                }
                java.nio.ByteBuffer bb = java.nio.ByteBuffer.allocate(6 + 16 * sizes.length + pngs.stream().mapToInt(a -> a.length).sum()).order(java.nio.ByteOrder.LITTLE_ENDIAN);
                bb.putShort((short) 0).putShort((short) 1).putShort((short) sizes.length);
                int off = 6 + 16 * sizes.length;
                for (int i = 0; i < sizes.length; i++) {
                    bb.put((byte) (sizes[i] == 256 ? 0 : sizes[i])).put((byte) (sizes[i] == 256 ? 0 : sizes[i])).put((byte) 0).put((byte) 0);
                    bb.putShort((short) 1).putShort((short) 32).putInt(pngs.get(i).length).putInt(off);
                    off += pngs.get(i).length;
                }
                for (byte[] png : pngs) bb.put(png);
                Files.write(out, bb.array());
            } else {
                out = dir.resolve(APP_NAME + ".png");
                javax.imageio.ImageIO.write(scaleIcon(src, 256), "png", out.toFile());
            }
            log.line("App icon: the game's icon.png (" + src.getWidth() + "x" + src.getHeight() + ")");
            return out;
        } catch (Exception ex) {
            log.line("No app icon (" + ex + "): default icon.");
            return null;
        }
    }

    /** Integer nearest-neighbour step (hard pixels stay hard), then a smooth step to the exact size. */
    private static BufferedImage scaleIcon(BufferedImage src, int size) {
        int k = Math.max(1, (int) Math.ceil(size / (double) Math.max(src.getWidth(), src.getHeight())));
        BufferedImage big = new BufferedImage(src.getWidth() * k, src.getHeight() * k, BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D g = big.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(src, 0, 0, big.getWidth(), big.getHeight(), null);
        g.dispose();
        BufferedImage out = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(big, 0, 0, size, size, null);
        g.dispose();
        return out;
    }

    private static int unpackResources(Path jar, Path to) throws IOException {
        int n = 0;
        try (JarFile jf = new JarFile(jar.toFile())) {
            for (Enumeration<JarEntry> en = jf.entries(); en.hasMoreElements(); ) {
                JarEntry e = en.nextElement();
                String name = e.getName();
                if (e.isDirectory() || name.endsWith(".class") || name.startsWith("META-INF/")) continue;
                Path t = to.resolve(name).normalize();
                if (!t.startsWith(to)) throw new IOException("Unsafe path in jar: " + name);
                Files.createDirectories(t.getParent());
                try (InputStream in = jf.getInputStream(e)) { Files.copy(in, t); }
                n++;
            }
        }
        return n;
    }

    /**
     * The game's source is not shipped. It is made here, from the player's own jar: jadx turns the classes back into Java
     * using mappings/names.mapping (real names), the package is set, and patch/fixes.patch corrects what the decompiler gets wrong.
     */
    private static Path prepareSource(Path jar, Path payload, Path work, Log log) throws IOException {
        log.line("Getting the decompiler");
        Path jadx = Tools.get(JADX, payload, log);
        log.line("Decompiling your jar (about a minute)");
        Path raw = work.resolve("jadx");
        Tools.java(log, "jadx", Arrays.asList("-cp", jadx.toString(), "jadx.cli.JadxCLI", "-q", "--show-bad-code",
            "--mappings-path", payload.resolve("mappings/names.mapping").toString(), "-d", raw.toString(), jar.toString()), true);   // jadx exits with 3 when it had to leave some code as comments: expected, the patch covers it
        Path from = raw.resolve("sources/defpackage");
        if (!Files.isDirectory(from)) throw new IOException("The decompiler produced no sources. Is this the Orcs and Elves jar?");
        Path src = Files.createDirectories(work.resolve("src"));
        int n = 0;
        try (Stream<Path> s = Files.list(from)) {
            for (Path f : (Iterable<Path>) s.filter(x -> x.toString().endsWith(".java"))::iterator) {
                String t = Files.readString(f, java.nio.charset.StandardCharsets.UTF_8).replaceFirst("(?m)^package defpackage;", "package com.thorstenduval.explorer;");
                Files.writeString(src.resolve(f.getFileName().toString()), t, java.nio.charset.StandardCharsets.UTF_8);
                n++;
            }
        }
        log.line("  " + n + " classes");
        log.line("Applying the fixes (" + SourcePatch.apply(payload.resolve("patch/fixes.patch"), src) + " regions, each checked against a hash)");
        return src;
    }

    private static void compile(Path payload, Path src, Path classes, Log log) throws IOException {
        JavaCompiler javac = ToolProvider.getSystemJavaCompiler();
        if (javac == null) throw new IOException("This Java has no compiler. Run Explorer with a JDK (not a plain JRE).");
        List<Path> sources = new ArrayList<>();
        for (Path dir : new Path[] {payload.resolve("shim"), src})
            try (Stream<Path> s = Files.walk(dir)) {
                s.filter(p -> p.toString().endsWith(".java")).forEach(sources::add);
            }
        DiagnosticCollector<JavaFileObject> diag = new DiagnosticCollector<>();
        try (StandardJavaFileManager fm = javac.getStandardFileManager(diag, null, java.nio.charset.StandardCharsets.UTF_8)) {
            List<String> opts = Arrays.asList("-proc:none", "-nowarn", "-Xlint:none", "-encoding", "UTF-8", "-d", classes.toString());
            boolean ok = javac.getTask(null, fm, diag, opts, null, fm.getJavaFileObjectsFromPaths(sources)).call();
            for (Diagnostic<? extends JavaFileObject> d : diag.getDiagnostics())
                if (d.getKind() == Diagnostic.Kind.ERROR) log.line("  " + d);
            if (!ok) throw new IOException("Compiling failed.");
        }
        log.line("  " + sources.size() + " source files");
    }

    private static void pack(Path dir, Path jarFile) throws IOException {
        Manifest mf = new Manifest();
        mf.getMainAttributes().put(Attributes.Name.MANIFEST_VERSION, "1.0");
        mf.getMainAttributes().put(Attributes.Name.MAIN_CLASS, MAIN_CLASS);
        try (JarOutputStream out = new JarOutputStream(Files.newOutputStream(jarFile), mf); Stream<Path> s = Files.walk(dir)) {
            for (Path p : (Iterable<Path>) s.filter(Files::isRegularFile).sorted()::iterator) {
                out.putNextEntry(new JarEntry(dir.relativize(p).toString().replace('\\', '/')));
                Files.copy(p, out);
                out.closeEntry();
            }
        }
    }

    /** Returns the app that was made, or null when jpackage failed (the log says why). */
    private static Path jpackage(String jp, Path appJar, Path work, Path outDir, Path icon, Log log) throws Exception {
        Path dest = Files.createDirectories(work.resolve("dest"));
        List<String> cmd = new ArrayList<>(Arrays.asList(jp, "--type", "app-image", "--name", APP_NAME, "--app-version", "1.0",
            "--input", appJar.getParent().toString(), "--main-jar", "explorer.jar", "--main-class", MAIN_CLASS,
            "--add-modules", "java.desktop", "--dest", dest.toString()));
        if (icon != null) cmd.addAll(Arrays.asList("--icon", icon.toString()));
        // where the saves go: next to the app, in the same Explorer folder
        cmd.addAll(Arrays.asList("--java-options", "-Doe.saves=" + outDir.resolve("saves")));
        log.line("Making the app with jpackage (this takes a minute)");
        Process pr = new ProcessBuilder(cmd).redirectErrorStream(true).start();
        try (java.io.BufferedReader r = new java.io.BufferedReader(new java.io.InputStreamReader(pr.getInputStream()))) {
            for (String l; (l = r.readLine()) != null; ) log.line("  " + l);
        }
        if (pr.waitFor() != 0) { log.line("jpackage failed."); return null; }
        Path made;
        try (Stream<Path> s = Files.list(dest)) { made = s.findFirst().orElse(null); }
        if (made == null) return null;
        Path target = outDir.resolve(made.getFileName());
        if (Files.exists(target)) throw new IOException(target + " already exists. Remove it or pick another folder, then build again.");
        moveTree(made, target);
        return target;
    }

    static boolean windows() { return System.getProperty("os.name", "").toLowerCase().contains("win"); }

    private static void moveTree(Path from, Path to) throws IOException {
        try {
            Files.move(from, to);
        } catch (IOException e) {   // across file systems
            try (Stream<Path> s = Files.walk(from)) {
                for (Path p : (Iterable<Path>) s::iterator) {
                    Path t = to.resolve(from.relativize(p).toString());
                    if (Files.isDirectory(p)) Files.createDirectories(t);
                    else { Files.copy(p, t, StandardCopyOption.COPY_ATTRIBUTES); }
                }
            }
        }
    }

    private static void deleteTree(Path p) {
        try (Stream<Path> s = Files.walk(p)) {
            s.sorted(Comparator.reverseOrder()).forEach(x -> x.toFile().delete());
        } catch (IOException ignored) { }
    }
}
