package com.thorstenduval.explorer.launcher;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;

/**
 * Applies patch/fixes.patch to the decompiler's output. The patch holds only replacement lines: for each region the file,
 * the first line and the line count of the region in the decompiler's output, a SHA-256 of that region, and the new lines.
 * If the decompiler's output is not exactly what the patch was made for (another jar, another tool version) a hash
 * differs and the build stops instead of producing a broken game.
 */
final class SourcePatch {
    private SourcePatch() { }

    private record Hunk(int start, int oldCount, String hash, List<String> lines) { }

    static int apply(Path patch, Path dir) throws IOException {
        List<String> p = Files.readAllLines(patch, StandardCharsets.UTF_8);
        if (p.isEmpty() || !p.get(0).equals("OAEPATCH 1")) throw new IOException("Not a patch file: " + patch);
        Map<String, List<Hunk>> files = new LinkedHashMap<>();
        List<Hunk> cur = null;
        for (int i = 1; i < p.size(); ) {
            String l = p.get(i);
            if (l.startsWith("FILE ")) { cur = files.computeIfAbsent(l.substring(5), k -> new ArrayList<>()); i++; }
            else if (l.startsWith("@ ") && cur != null) {
                String[] f = l.split(" ");
                int n = Integer.parseInt(f[4]);
                List<String> nl = new ArrayList<>();
                for (int k = 1; k <= n; k++) nl.add(p.get(i + k).substring(1));
                cur.add(new Hunk(Integer.parseInt(f[1]), Integer.parseInt(f[2]), f[3], nl));
                i += 1 + n;
            } else i++;
        }
        int total = 0;
        for (Map.Entry<String, List<Hunk>> e : files.entrySet()) {
            Path file = dir.resolve(e.getKey());
            if (!Files.isRegularFile(file)) throw new IOException("The decompiler did not produce " + e.getKey() + ". Is this the tested version of the game?");
            String text = Files.readString(file, StandardCharsets.UTF_8);
            boolean trailing = text.endsWith("\n");
            List<String> lines = new ArrayList<>(Arrays.asList(text.split("\n", -1)));
            if (trailing) lines.remove(lines.size() - 1);
            List<Hunk> hs = new ArrayList<>(e.getValue());
            hs.sort(Comparator.comparingInt(Hunk::start).reversed());
            for (Hunk h : hs) {
                int from = h.start() - 1, to = from + h.oldCount();
                if (from < 0 || to > lines.size()) throw new IOException("Patch does not fit " + e.getKey() + " at line " + h.start());
                StringBuilder sb = new StringBuilder();
                for (String s : lines.subList(from, to)) sb.append(s).append('\n');
                if (!sha256(sb.toString()).equals(h.hash()))
                    throw new IOException("The decompiler output differs from what the patch expects (" + e.getKey() + ", line " + h.start()
                        + "). Use the tested version of the game and the tools the build downloads.");
                List<String> sub = lines.subList(from, to);
                sub.clear();
                sub.addAll(h.lines());
                total++;
            }
            Files.writeString(file, String.join("\n", lines) + (trailing ? "\n" : ""), StandardCharsets.UTF_8);
        }
        return total;
    }

    private static String sha256(String s) throws IOException {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)));
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IOException(e);
        }
    }
}
