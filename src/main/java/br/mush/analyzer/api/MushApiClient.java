package br.mush.analyzer.api;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/** Blocking client: call only from worker threads. Uses the individual player endpoint only. */
public final class MushApiClient {
    private static final String BASE = "https://mush.com.br/api/player/";
    private static final int MAX_CHARS = 2000000;

    public static final class ApiException extends IOException {
        public final int status;
        public final long retryAfterSeconds;

        ApiException(int status, long retryAfterSeconds) {
            super("HTTP " + status);
            this.status = status;
            this.retryAfterSeconds = retryAfterSeconds;
        }
    }

    private final int timeout;

    public MushApiClient(int timeoutMillis) { this.timeout = timeoutMillis; }

    /** @param nick already validated against [A-Za-z0-9_]{1,16} */
    public String fetchRaw(String nick) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(BASE + nick).openConnection();
        c.setConnectTimeout(timeout);
        c.setReadTimeout(timeout);
        c.setRequestProperty("User-Agent", "MushPlayerAnalyzer/1.0");
        c.setRequestProperty("Accept", "application/json");
        try {
            int status = c.getResponseCode();
            if (status != 200) {
                long retry = 0;
                try { retry = Long.parseLong(c.getHeaderField("Retry-After")); }
                catch (NumberFormatException ignored) { }
                throw new ApiException(status, retry);
            }
            Reader r = new InputStreamReader(c.getInputStream(), StandardCharsets.UTF_8);
            try {
                StringBuilder out = new StringBuilder();
                char[] buf = new char[4096];
                for (int n; (n = r.read(buf)) != -1; ) {
                    out.append(buf, 0, n);
                    if (out.length() > MAX_CHARS) throw new IOException("response too large");
                }
                return out.toString();
            } finally {
                r.close();
            }
        } finally {
            c.disconnect();
        }
    }

    public PlayerProfile fetch(String nick) throws IOException {
        try {
            JsonElement root = new JsonParser().parse(fetchRaw(nick));
            PlayerProfile p = root.isJsonObject() ? PlayerProfile.parse(root.getAsJsonObject()) : null;
            if (p == null) throw new IOException("no stats in response");
            return p;
        } catch (RuntimeException e) {
            throw new IOException("malformed JSON", e);
        }
    }
}
