package br.mush.analyzer.api;

import br.mush.analyzer.cache.PlayerCache;
import br.mush.analyzer.config.ModConfig;
import org.apache.logging.log4j.LogManager;

import java.io.IOException;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.*;

/** Rate limited, deduplicated, with exponential backoff. */
public final class RequestScheduler {
    private final ModConfig config;
    private final PlayerCache cache;
    private final MushApiClient client;
    private final ExecutorService workers;
    private final Set<UUID> inFlight =
            java.util.Collections.newSetFromMap(new ConcurrentHashMap<UUID, Boolean>());
    private volatile long pausedUntil;
    private long lastDispatch;

    public RequestScheduler(ModConfig config, PlayerCache cache, MushApiClient client) {
        this.config = config;
        this.cache = cache;
        this.client = client;
        this.workers = Executors.newFixedThreadPool(config.maxConcurrent, new ThreadFactory() {
            public Thread newThread(Runnable r) {
                Thread t = new Thread(r, "MPA-API");
                t.setDaemon(true);
                return t;
            }
        });
    }

    public boolean ready() {
        long now = System.currentTimeMillis();
        return now >= pausedUntil && now - lastDispatch >= config.requestIntervalMillis
                && inFlight.size() < config.maxConcurrent;
    }

    /** Returns true if a request was started. */
    public boolean submit(final UUID id, final String nick) {
        final PlayerCache.Entry entry = cache.entry(id);
        if (!entry.needsFetch(System.currentTimeMillis(), config.cacheMinutes * 60000L)
                || !inFlight.add(id)) return false;
        lastDispatch = System.currentTimeMillis();
        workers.execute(new Runnable() {
            public void run() {
                try {
                    entry.success(client.fetch(nick));
                } catch (MushApiClient.ApiException e) {
                    if (e.status == 429 || e.status == 403) {
                        // The server asked us to stop: pause everything.
                        long seconds = Math.max(e.retryAfterSeconds, e.status == 403 ? 600 : 60);
                        pausedUntil = System.currentTimeMillis() + seconds * 1000;
                    }
                    entry.failure(e.status == 404 ? config.notFoundRetrySeconds * 1000L : backoff(entry));
                    LogManager.getLogger("MPA").debug("{}: {}", nick, e.getMessage());
                } catch (IOException e) {
                    entry.failure(backoff(entry));
                    LogManager.getLogger("MPA").debug("{}: {}", nick, e.toString());
                } catch (RuntimeException e) {
                    entry.failure(backoff(entry));
                    LogManager.getLogger("MPA").warn("Lookup failed", e);
                } finally {
                    inFlight.remove(id);
                }
            }
        });
        return true;
    }

    private long backoff(PlayerCache.Entry e) {
        long seconds = (long) config.retryBaseSeconds << Math.min(e.failures(), 10);
        return Math.min(seconds, config.retryMaxSeconds) * 1000;
    }

    /** Runs a diagnostic task on the same bounded pool. */
    public void run(Runnable r) { workers.execute(r); }

    public void shutdown() { workers.shutdownNow(); }
}
