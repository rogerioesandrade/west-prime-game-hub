package br.com.cabramacho.naestrada;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;

/** Each cached snapshot includes its content digest. A failed download leaves the old file intact. */
final class RaceUpdates {
    private static final int LIMIT = 20 * 1024 * 1024;

    static byte[] read(InputStream stream, int limit) throws IOException {
        try (InputStream in = stream; ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            byte[] block = new byte[32768];
            long deadline = System.nanoTime() + 12_000_000_000L;
            int n;
            while ((n = in.read(block)) != -1) {
                if (n > limit - bytes.size() || System.nanoTime() > deadline) throw new IOException("Download incompleto");
                bytes.write(block, 0, n);
            }
            return bytes.toByteArray();
        }
    }
    static String hash(byte[] bytes) {
        try {
            StringBuilder result = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256").digest(bytes))
                result.append(String.format(Locale.ROOT,"%02x", b & 255));
            return result.toString();
        } catch (NoSuchAlgorithmException e) { throw new AssertionError(e); }
    }
    private static byte[] fetch(URL url, int limit) throws IOException {
        HttpURLConnection c = (HttpURLConnection)url.openConnection();
        try {
            c.setUseCaches(false);
            c.setInstanceFollowRedirects(false);
            c.setConnectTimeout(2200);
            c.setReadTimeout(3500);
            if (c.getResponseCode() != 200) throw new IOException("Atualização indisponível");
            return read(c.getInputStream(), limit);
        } finally { c.disconnect(); }
    }
    static synchronized byte[] select(File dir, URL feed, byte[] bundled) {
        File current = new File(dir, "race.snapshot");
        File previous = new File(dir, "race.previous");
        byte[] active = bundled; boolean validCurrent = false;
        for (File snapshot : new File[]{current, previous}) {
            try (DataInputStream cached = new DataInputStream(new FileInputStream(snapshot))) {
                String id = cached.readUTF();
                byte[] content = read(cached, LIMIT);
                if (hash(content).equals(id)) { active = content; validCurrent = snapshot.equals(current); break; }
            } catch (IOException ignored) { /* Try the last complete generation. */ }
        }
        File temp = null;
        try {
            String id = new String(fetch(new URL(feed, "current.txt"), 80), StandardCharsets.US_ASCII).trim();
            if (!id.matches("[a-f0-9]{64}") || hash(active).equals(id)) return active;
            byte[] next = hash(bundled).equals(id) ? bundled : fetch(new URL(feed,id+".html"), LIMIT);
            if (!hash(next).equals(id)) return active;
            temp = File.createTempFile("race-", ".part", dir);
            try (FileOutputStream file = new FileOutputStream(temp); DataOutputStream out = new DataOutputStream(file)) {
                out.writeUTF(id);
                out.write(next);
                out.flush();
                file.getFD().sync();
            }
            // Keep a recoverable snapshot across interrupted replacements.
            if (!validCurrent && current.exists() && !current.delete()) return active;
            if (validCurrent) {
                if (previous.exists() && !previous.delete()) return active;
                if (!current.renameTo(previous)) return active;
            }
            if (temp.renameTo(current)) return next;
            if (previous.isFile()) previous.renameTo(current);
        } catch (IOException ignored) { /* Offline, timed out, or publication in progress. */ }
        finally { if (temp != null && temp.exists()) temp.delete(); }
        return active;
    }
}

