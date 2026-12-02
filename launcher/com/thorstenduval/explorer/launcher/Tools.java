package com.thorstenduval.explorer.launcher;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * The open-source tools the build needs (a decompiler, and for the second game a renamer), downloaded once from their
 * official release pages and checked against a fixed SHA-256 before use. A file with the same name in the kit's own
 * tools/ folder is used instead of a download (for working offline). Only these downloads touch the network.
 */
final class Tools {
    private Tools() { }

    /** One pinned tool: where it comes from, the hash of the downloaded file, and (for a zip) the file wanted inside it. */
    record Tool(String file, String url, String sha256, String insideZip, String size) { }

    static Path cacheDir() {
        return Paths.get(System.getProperty("user.home"), ".cache", "orcs-and-elves-tools");
    }

    /** Returns the path of the tool's jar, downloading and verifying it when it is not there yet. */
    static Path get(Tool t, Path payload, Builder.Log log) throws IOException {
        Path cache = Files.createDirectories(cacheDir());
        Path wanted = cache.resolve(t.insideZip() == null ? t.file() : t.insideZip().replaceAll(".*/", ""));
        String marker = t.sha256();
        Path stamp = cache.resolve(wanted.getFileName() + ".sha256-of-download");
        if (Files.isRegularFile(wanted) && Files.isRegularFile(stamp) && marker.equals(Files.readString(stamp).trim())) return wanted;

        Path download = payload.resolve("tools").resolve(t.file());
        if (!Files.isRegularFile(download)) {
            download = cache.resolve(t.file());
            if (!Files.isRegularFile(download) || !sha256(download).equals(marker)) {
                log.line("Downloading " + t.file() + " (" + t.size() + ", once) from " + URI.create(t.url()).getHost());
                try {
                    HttpClient c = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.ALWAYS).build();
                    HttpResponse<Path> r = c.send(HttpRequest.newBuilder(URI.create(t.url())).header("User-Agent", "orcs-and-elves-build").build(),
                        HttpResponse.BodyHandlers.ofFile(cache.resolve(t.file() + ".part")));
                    if (r.statusCode() != 200) throw new IOException("HTTP " + r.statusCode());
                    Files.move(r.body(), download, StandardCopyOption.REPLACE_EXISTING);
                } catch (InterruptedException e) {
                    throw new IOException("interrupted");
                } catch (IOException e) {
                    throw new IOException("Could not download " + t.url() + " (" + e.getMessage() + "). Download it yourself and put it, with the same file name, into the folder "
                        + payload.resolve("tools") + " (create it), then build again.");
                }
            }
        }
        String got = sha256(download);
        if (!got.equals(marker)) throw new IOException(download + " is not the expected file (SHA-256 " + got + ", expected " + marker + "). Delete it and try again.");
        log.line("  " + t.file() + " checked (SHA-256 matches)");
        if (t.insideZip() == null) {
            if (!download.equals(wanted)) Files.copy(download, wanted, StandardCopyOption.REPLACE_EXISTING);
        } else {
            try (ZipFile z = new ZipFile(download.toFile())) {
                ZipEntry e = z.getEntry(t.insideZip());
                if (e == null) throw new IOException(t.insideZip() + " is not in " + t.file());
                try (InputStream in = z.getInputStream(e)) { Files.copy(in, wanted, StandardCopyOption.REPLACE_EXISTING); }
            }
        }
        Files.writeString(stamp, marker);
        return wanted;
    }

    static String sha256(Path p) throws IOException {
        try (InputStream in = Files.newInputStream(p)) {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] buf = new byte[1 << 16];
            for (int n; (n = in.read(buf)) > 0; ) md.update(buf, 0, n);
            return HexFormat.of().formatHex(md.digest());
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IOException(e);
        }
    }

    /** Runs the JDK's own java with the given arguments; returns the output, throws when the exit code is not 0. */
    static String java(Builder.Log log, String what, List<String> args, boolean ignoreExitCode) throws IOException {
        List<String> cmd = new ArrayList<>();
        cmd.add(Paths.get(System.getProperty("java.home"), "bin", Builder.windows() ? "java.exe" : "java").toString());
        cmd.addAll(args);
        Process pr = new ProcessBuilder(cmd).redirectErrorStream(true).start();
        String out = new String(pr.getInputStream().readAllBytes());
        try { if (pr.waitFor() != 0 && !ignoreExitCode) throw new IOException(what + " failed:\n" + out.trim()); }
        catch (InterruptedException e) { throw new IOException("interrupted"); }
        return out;
    }
}
