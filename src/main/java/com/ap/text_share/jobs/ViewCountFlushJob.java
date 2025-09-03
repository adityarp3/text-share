package com.ap.text_share.jobs;

import com.example.pastebin.paste.PasteRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.util.Set;

@Component
public class ViewCountFlushJob {

    private static final Logger logger = LoggerFactory.getLogger(ViewCountFlushJob.class);
    private static final String VIEW_COUNT_PREFIX = "paste:views:";

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Autowired
    private PasteRepository pasteRepository;

    @Value("${pastebin.view-count.flush-interval:300000}") // Default 5 minutes
    private long flushInterval;

    @Value("${pastebin.view-count.batch-size:1000}")
    private int batchSize;

    @Scheduled(fixedRateString = "${pastebin.view-count.flush-interval:300000}")
    @Transactional
    public void flushViewCounts() {
        logger.debug("Starting view count flush job");

        try {
            Set<String> viewCountKeys = redisTemplate.keys(VIEW_COUNT_PREFIX + "*");

            if (viewCountKeys == null || viewCountKeys.isEmpty()) {
                logger.debug("No view counts to flush");
                return;
            }

            logger.info("Flushing {} view counts to database", viewCountKeys.size());

            int flushedCount = 0;
            int errorCount = 0;

            for (String key : viewCountKeys) {
                try {
                    String pasteIdStr = key.substring(VIEW_COUNT_PREFIX.length());
                    Long pasteId = Long.parseLong(pasteIdStr);

                    Object viewCountObj = redisTemplate.opsForValue().get(key);
                    if (viewCountObj == null) {
                        continue;
                    }

                    Long viewCount;
                    if (viewCountObj instanceof Integer) {
                        viewCount = ((Integer) viewCountObj).longValue();
                    } else if (viewCountObj instanceof Long) {
                        viewCount = (Long) viewCountObj;
                    } else {
                        logger.warn("Invalid view count type for paste {}: {}",
                                pasteId, viewCountObj.getClass());
                        continue;
                    }

                    if (viewCount > 0) {
                        int updated = pasteRepository.addToViewCount(pasteId, viewCount);

                        if (updated > 0) {
                            redisTemplate.delete(key);
                            flushedCount++;

                            logger.debug("Flushed {} views for paste {}", viewCount, pasteId);
                        } else {
                            logger.warn("Failed to update view count for paste {} - paste may not exist", pasteId);
                            redisTemplate.delete(key);
                        }
                    } else {
                        redisTemplate.delete(key);
                    }

                } catch (NumberFormatException e) {
                    logger.error("Invalid paste ID in view count key: {}", key);
                    redisTemplate.delete(key); // Clean up invalid key
                    errorCount++;
                } catch (Exception e) {
                    logger.error("Error flushing view count for key {}: {}", key, e.getMessage());
                    errorCount++;
                }
            }

            logger.info("View count flush completed. Flushed: {}, Errors: {}", flushedCount, errorCount);

        } catch (Exception e) {
            logger.error("Error during view count flush job: {}", e.getMessage(), e);
        }
    }

    public void incrementViewCount(Long pasteId) {
        try {
            String key = VIEW_COUNT_PREFIX + pasteId;
            redisTemplate.opsForValue().increment(key, 1);

            logger.debug("Incremented view count for paste {} in Redis", pasteId);
        } catch (Exception e) {
            logger.error("Failed to increment view count in Redis for paste {}: {}",
                    pasteId, e.getMessage());

            try {
                pasteRepository.incrementViewCount(pasteId);
                logger.debug("Used fallback database update for paste {} view count", pasteId);
            } catch (Exception dbError) {
                logger.error("Fallback view count update also failed for paste {}: {}",
                        pasteId, dbError.getMessage());
            }
        }
    }

    public Long getCurrentViewCount(Long pasteId) {
        try {
            String key = VIEW_COUNT_PREFIX + pasteId;
            Object redisCount = redisTemplate.opsForValue().get(key);

            Long pendingViews = 0L;
            if (redisCount instanceof Integer) {
                pendingViews = ((Integer) redisCount).longValue();
            } else if (redisCount instanceof Long) {
                pendingViews = (Long) redisCount;
            }

            Long dbCount = pasteRepository.getViewCount(pasteId);
            if (dbCount == null) {
                dbCount = 0L;
            }

            return dbCount + pendingViews;

        } catch (Exception e) {
            logger.error("Error getting current view count for paste {}: {}",
                    pasteId, e.getMessage());

            Long dbCount = pasteRepository.getViewCount(pasteId);
            return dbCount != null ? dbCount : 0L;
        }
    }
}