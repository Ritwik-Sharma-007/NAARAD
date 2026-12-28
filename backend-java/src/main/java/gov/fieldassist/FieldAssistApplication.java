package gov.fieldassist;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling  // needed for SyncService's periodic connectivity check (Phase 7)
public class FieldAssistApplication {
    public static void main(String[] args) {
        SpringApplication.run(FieldAssistApplication.class, args);
    }
}
