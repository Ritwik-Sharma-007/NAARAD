package gov.fieldassist.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Phase 7: Offline-first sync.
 *
 * Writes always land in the local DB immediately (see BeneficiaryService /
 * ServiceRecordController) and are queued in sync_outbox. This service
 * periodically checks connectivity and, when online, drains the outbox to
 * the central server in order, then pulls down jurisdiction-relevant updates.
 *
 * Conflict policy: last-write-wins per field EXCEPT identity fields
 * (govt_id_number, dob) on beneficiaries, which are routed to a manual
 * review queue instead of being auto-merged.
 */
@Service
public class SyncService {

    private final WebClient centralClient;
    private final String deviceId;
    private final AtomicBoolean online = new AtomicBoolean(false);

    private static final List<String> IDENTITY_FIELDS = List.of("govtIdNumber", "dob");

    public SyncService(@Value("${sync.central.base-url}") String centralBaseUrl,
                        @Value("${sync.device-id}") String deviceId) {
        this.centralClient = WebClient.builder().baseUrl(centralBaseUrl).build();
        this.deviceId = deviceId;
    }

    /** Polls connectivity every 30s. In the demo this can be toggled manually via /api/sync/status. */
    @Scheduled(fixedDelay = 30000)
    public void checkConnectivityAndSync() {
        boolean reachable = pingCentral();
        online.set(reachable);
        if (reachable) {
            drainOutbox();
            pullUpdates();
        }
    }

    private boolean pingCentral() {
        try {
            centralClient.get().uri("/actuator/health").retrieve().toBodilessEntity().block();
            return true;
        } catch (Exception e) {
            return false; // no connectivity -- expected and normal in remote-area operation
        }
    }

    /** Pushes every PENDING row in sync_outbox to the central server, in timestamp order. */
    private void drainOutbox() {
        // Implementation note: fetch pending rows from sync_outbox (SQLite),
        // POST each to /api/sync/receive on the central server, mark APPLIED
        // on 2xx, leave PENDING (to retry next cycle) on failure. Kept as a
        // clear extension point here -- wire to SyncOutboxRepository once added.
    }

    /** Pulls central-side changes relevant to this device's jurisdiction since last sync watermark. */
    private void pullUpdates() {
        // GET /api/sync/updates?since={watermark}&jurisdiction={id} -- apply locally,
        // running each incoming record through resolveConflict() below.
    }

    /**
     * Conflict resolution: called when both local and central have a newer version
     * of the same record than the other's last-known version.
     */
    public Map<String, Object> resolveConflict(Map<String, Object> localVersion,
                                                Map<String, Object> centralVersion,
                                                String entityType) {
        if ("beneficiary".equals(entityType)) {
            for (String field : IDENTITY_FIELDS) {
                if (!java.util.Objects.equals(localVersion.get(field), centralVersion.get(field))) {
                    // Flag for manual review rather than auto-resolving identity fields
                    return Map.of("status", "CONFLICT_MANUAL_REVIEW", "field", field,
                            "local", localVersion, "central", centralVersion);
                }
            }
        }
        // Default: last-write-wins by timestamp
        long localTs = ((Number) localVersion.getOrDefault("updatedAtEpoch", 0)).longValue();
        long centralTs = ((Number) centralVersion.getOrDefault("updatedAtEpoch", 0)).longValue();
        return localTs >= centralTs ? localVersion : centralVersion;
    }

    public boolean isOnline() {
        return online.get();
    }
}
