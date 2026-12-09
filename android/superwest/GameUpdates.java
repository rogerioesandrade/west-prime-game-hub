package br.com.westprime.superwest;

import java.io.*;
import java.net.*;
import java.security.MessageDigest;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Each verified release is immutable. A failed transfer cannot overwrite the active game. */
final class GameUpdates {
    private static final long MAX_BYTES = 128L << 20;
    private final File directory;
    private final URL feed;
    GameUpdates(File directory, URL feed) { this.directory = directory; this.feed = feed; }

    static String readId(InputStream stream) throws IOException {
        try (InputStream in = stream) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            int value;
            while ((value = in.read()) != -1 && out.size() <= 80) out.write(value);
            String id = out.toString("US-ASCII").trim();
            if (!id.matches("[0-9a-f]{64}")) throw new IOException("Invalid content ID");
            return id;
        }
    }
    File file(String id) { return new File(directory, id + ".zip"); }

    private HttpURLConnection open(String leaf) throws IOException {
        HttpURLConnection c = (HttpURLConnection)new URL(feed, leaf).openConnection();
        c.setUseCaches(false);
        c.setInstanceFollowRedirects(false);
        c.setConnectTimeout(3500);
        c.setReadTimeout(6000);
        c.setRequestProperty("Cache-Control", "no-cache");
        return c;
    }
    private InputStream body(HttpURLConnection c) throws IOException {
        if (c.getResponseCode() != 200) throw new IOException("Update unavailable");
        return c.getInputStream();
    }
    String check(String active, String embedded) throws Exception {
        HttpURLConnection manifest = open("current.txt");
        String id;
        try { id = readId(body(manifest)); } finally { manifest.disconnect(); }
        if (id.equals(active) || id.equals(embedded) || file(id).isFile()) return id;
        File temp = File.createTempFile("download-", ".part", directory);
        HttpURLConnection archive = open(id+".zip");
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            long size = 0;
            long deadline = System.nanoTime() + 90000000000L;
            byte[] buffer = new byte[65536];
            try (InputStream in = body(archive); FileOutputStream out = new FileOutputStream(temp)) {
                int count;
                while ((count=in.read(buffer))!=-1) {
                    size += count;
                    if (size>MAX_BYTES || System.nanoTime()>deadline) throw new IOException("Download exceeded limit");
                    digest.update(buffer,0,count);
                    out.write(buffer,0,count);
                }
                out.getFD().sync();
            }
            StringBuilder hash = new StringBuilder();
            for (byte v : digest.digest()) hash.append(String.format(Locale.ROOT,"%02x",v & 255));
            if (!id.contentEquals(hash)) throw new IOException("Incomplete update");
            try (ZipFile z = new ZipFile(temp)) {
                for (String path : new String[]{"index.html","driver.js","variants.js","progress.js"})
                    if (z.getEntry(path)==null) throw new IOException("Incomplete game");
            }
            if (!temp.renameTo(file(id)) && !file(id).isFile()) throw new IOException("Install failed");
            return id;
        } finally { archive.disconnect(); temp.delete(); }
    }

    InputStream asset(String id, String path) throws IOException {
        final ZipFile z = new ZipFile(file(id));
        try {
            ZipEntry entry = z.getEntry(path);
            if (entry==null || entry.isDirectory()) throw new FileNotFoundException(path);
            return new FilterInputStream(z.getInputStream(entry)) {
                @Override public void close() throws IOException { try { super.close(); } finally { z.close(); } }
            };
        } catch (IOException e) { z.close(); throw e; }
    }
    void remove(String id) { if (id!=null && id.matches("[0-9a-f]{64}")) file(id).delete(); }
}
