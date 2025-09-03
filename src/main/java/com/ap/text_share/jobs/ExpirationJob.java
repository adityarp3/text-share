package com.ap.text_share.jobs;

import com.example.pastebin.paste.PasteRepository;
import com.example.pastebin.paste.model.Paste;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;

@Component
public class ExpirationJob {

    private static final Logger logger = LoggerFactory.getLogger(ExpirationJob.class);

    @Autowired
    private PasteRepository pasteRepository;

    @Scheduled(fixedRate = 600000) // 10 minutes in milliseconds
    @Transactional
    public void cleanupExpiredPastes() {
        logger.info("Starting expired paste cleanup job");

        try {
            List<Paste> expiredPastes = pasteRepository.findExpiredPastes(LocalDateTime.now());

            if (expiredPastes.isEmpty()) {
                logger.debug("No expired pastes found");
                return;
            }

            logger.info("Found {} expired pastes to delete", expiredPastes.size());

            int batchSize = 100;
            int deletedCount = 0;

            for (int i = 0; i < expiredPastes.size(); i += batchSize) {
                int endIndex = Math.min(i + batchSize, expiredPastes.size());
                List<Paste> batch = expiredPastes.subList(i, endIndex);

                for (Paste paste : batch) {
                    try {
                        pasteRepository.delete(paste);
                        deletedCount++;

                        logger.debug("Deleted expired paste: {} (expired at: {})",
                                paste.getId(), paste.getExpiresAt());
                    } catch (Exception e) {
                        logger.error("Failed to delete expired paste {}: {}",
                                paste.getId(), e.getMessage());
                    }
                }

                if (endIndex < expiredPastes.size()) {
                    try {
                        Thread.sleep(100); // 100ms delay
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        logger.warn("Expiration job interrupted");
                        break;
                    }
                }
            }

            logger.info("Expired paste cleanup completed. Deleted {} pastes", deletedCount);

        } catch (Exception e) {
            logger.error("Error during expired paste cleanup: {}", e.getMessage(), e);
        }
    }

    @Scheduled(cron = "0 0 2 * * *")
    @Transactional
    public void cleanupOldAnonymousPastes() {
        logger.info("Starting old anonymous paste cleanup job");

        try {
            LocalDateTime cutoffDate = LocalDateTime.now().minusDays(30);

            List<Paste> oldPastes = pasteRepository.findOldAnonymousPastes(cutoffDate);

            if (oldPastes.isEmpty()) {
                logger.info("No old anonymous pastes found");
                return;
            }

            logger.info("Found {} old anonymous pastes to delete", oldPastes.size());

            int deletedCount = 0;
            for (Paste paste : oldPastes) {
                try {
                    pasteRepository.delete(paste);
                    deletedCount++;
                } catch (Exception e) {
                    logger.error("Failed to delete old anonymous paste {}: {}",
                            paste.getId(), e.getMessage());
                }
            }

            logger.info("Old anonymous paste cleanup completed. Deleted {} pastes", deletedCount);

        } catch (Exception e) {
            logger.error("Error during old anonymous paste cleanup: {}", e.getMessage(), e);
        }
    }
}