package br.mush.analyzer.cache;

import br.mush.analyzer.api.PlayerProfile;
import br.mush.analyzer.classification.ClassificationEngine;
import br.mush.analyzer.classification.PlayerStatistics;
import br.mush.analyzer.classification.Rank;
import br.mush.analyzer.config.ModConfig;

import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** One entry per player; classifications are memoised separately for every game mode. */
public final class PlayerCache {
    public static final class Entry {
        volatile PlayerProfile profile;
        volatile long fetchedAt, retryAt, touched;
        volatile int failures;
        final Map<String, Rank> ranks = new ConcurrentHashMap<String, Rank>();

        public synchronized void success(PlayerProfile p) {
            profile = p;
            fetchedAt = System.currentTimeMillis();
            failures = 0;
            retryAt = 0;
            ranks.clear();
        }

        /** Keeps any previous profile, so temporary errors do not erase valid labels. */
        public void failure(long delayMillis) {
            failures++;
            retryAt = System.currentTimeMillis() + delayMillis;
        }

        public int failures() { return failures; }

        public boolean needsFetch(long now, long ttlMillis) {
            touched = now;
            return now >= retryAt && (profile == null || now - fetchedAt > ttlMillis);
        }
    }

    private final Map<UUID, Entry> entries = new ConcurrentHashMap<UUID, Entry>();

    public Entry entry(UUID id) {
        Entry e = entries.get(id);
        if (e == null) {
            e = new Entry();
            e.touched = System.currentTimeMillis();
            entries.put(id, e);
        }
        return e;
    }

    /** Cheap enough for the render thread. */
    public Rank rank(UUID id, String mode, ModConfig config) {
        Entry e = entries.get(id);
        if (e == null || e.profile == null) return Rank.NONE;
        Rank r = e.ranks.get(mode);
        if (r == null) {
            synchronized (e) {
                PlayerStatistics s = e.profile.statisticsFor(config.modes.get(mode).apiKeys, config.fields);
                r = ClassificationEngine.classify(s, config.thresholdsFor(mode));
                e.ranks.put(mode, r);
            }
        }
        return r;
    }

    public void prune(long maxIdleMillis) {
        long now = System.currentTimeMillis();
        for (Iterator<Entry> it = entries.values().iterator(); it.hasNext(); )
            if (now - it.next().touched > maxIdleMillis) it.remove();
    }

}
