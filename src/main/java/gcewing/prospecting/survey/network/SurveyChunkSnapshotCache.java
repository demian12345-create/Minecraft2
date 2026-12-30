package gcewing.prospecting.survey.network;

import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import gcewing.prospecting.survey.SurveyChunkSnapshot;

/** Thread-safe, bounded LRU client cache that also suppresses duplicate in-flight chunk requests. */
public class SurveyChunkSnapshotCache {

    private static final int MAX_CACHED_SNAPSHOTS = 8192;
    private static final int MAX_PENDING_REQUESTS = 64;

    private final Map<Key, SurveyChunkSnapshot> snapshots = new LinkedHashMap<Key, SurveyChunkSnapshot>(
        16,
        0.75f,
        true);
    private final Map<Key, Long> pending = new HashMap<Key, Long>();
    private long version;

    public synchronized SurveyChunkSnapshot get(String dimension, int chunkX, int chunkZ) {
        return snapshots.get(new Key(dimension, chunkX, chunkZ));
    }

    public synchronized boolean markPending(String dimension, int chunkX, int chunkZ, long requestTick) {
        Key key = new Key(dimension, chunkX, chunkZ);
        if (snapshots.containsKey(key)) return false;
        if (pending.containsKey(key)) return false;
        if (pending.size() >= MAX_PENDING_REQUESTS) return false;
        pending.put(key, requestTick);
        return true;
    }

    public synchronized int expirePending(long currentTick, long timeoutTicks) {
        if (timeoutTicks <= 0) throw new IllegalArgumentException("Pending request timeout must be positive");
        int expired = 0;
        Iterator<Map.Entry<Key, Long>> iterator = pending.entrySet()
            .iterator();
        while (iterator.hasNext()) {
            Map.Entry<Key, Long> entry = iterator.next();
            if (currentTick - entry.getValue() >= timeoutTicks) {
                iterator.remove();
                expired++;
            }
        }
        return expired;
    }

    public synchronized void accept(SurveyChunkSnapshot snapshot) {
        Key key = new Key(snapshot.getDimension(), snapshot.getChunkX(), snapshot.getChunkZ());
        if (!snapshots.containsKey(key) && snapshots.size() >= MAX_CACHED_SNAPSHOTS) {
            Iterator<Key> eldest = snapshots.keySet()
                .iterator();
            eldest.next();
            eldest.remove();
        }
        snapshots.put(key, snapshot);
        pending.remove(key);
        version++;
    }

    public synchronized void invalidate(String dimension, int minChunkX, int minChunkZ, int maxChunkX, int maxChunkZ) {
        Iterator<Key> iterator = snapshots.keySet()
            .iterator();
        while (iterator.hasNext()) {
            Key key = iterator.next();
            if (java.util.Objects.equals(key.dimension, dimension) && key.chunkX >= minChunkX
                && key.chunkX <= maxChunkX
                && key.chunkZ >= minChunkZ
                && key.chunkZ <= maxChunkZ) iterator.remove();
        }
        version++;
    }

    public synchronized void clear() {
        snapshots.clear();
        pending.clear();
        version++;
    }

    /** Cache content generation; increments whenever snapshots change. */
    public synchronized long getVersion() {
        return version;
    }

    /** Copy of all cached snapshots for one dimension (for map overlays). */
    public synchronized List<SurveyChunkSnapshot> snapshotsForDimension(String dimension) {
        List<SurveyChunkSnapshot> result = new ArrayList<SurveyChunkSnapshot>();
        for (Map.Entry<Key, SurveyChunkSnapshot> entry : snapshots.entrySet()) {
            if (java.util.Objects.equals(entry.getKey().dimension, dimension)) result.add(entry.getValue());
        }
        return result;
    }

    private static final class Key {

        private final String dimension;
        private final int chunkX;
        private final int chunkZ;

        private Key(String dimension, int chunkX, int chunkZ) {
            this.dimension = dimension;
            this.chunkX = chunkX;
            this.chunkZ = chunkZ;
        }

        @Override
        public boolean equals(Object object) {
            if (this == object) return true;
            if (!(object instanceof Key)) return false;
            Key other = (Key) object;
            return java.util.Objects.equals(dimension, other.dimension) && chunkX == other.chunkX && chunkZ == other.chunkZ;
        }

        @Override
        public int hashCode() {
            int result = dimension == null ? 0 : dimension.hashCode();
            result = 31 * result + chunkX;
            result = 31 * result + chunkZ;
            return result;
        }
    }
}
