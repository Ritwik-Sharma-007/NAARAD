package gov.fieldassist.controller;

import gov.fieldassist.service.SyncService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/sync")
public class SyncController {

    private final SyncService syncService;

    public SyncController(SyncService syncService) {
        this.syncService = syncService;
    }

    @GetMapping("/status")
    public ResponseEntity<?> status() {
        return ResponseEntity.ok(Map.of(
                "online", syncService.isOnline(),
                "label", syncService.isOnline() ? "Synced" : "Offline - changes saved locally"
        ));
    }

    @PostMapping("/trigger")
    public ResponseEntity<?> trigger() {
        syncService.checkConnectivityAndSync();
        return ResponseEntity.ok(Map.of("triggered", true));
    }
}
