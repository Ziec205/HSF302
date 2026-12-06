package com.morningleaf.mvc.service.impl.menu;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CloudMediaCleanup {
    private static final Logger log = LoggerFactory.getLogger(CloudMediaCleanup.class);
    private final JdbcTemplate jdbc;
    private final CloudMediaStorage storage;
    public CloudMediaCleanup(JdbcTemplate jdbc, CloudMediaStorage storage) { this.jdbc = jdbc; this.storage = storage; }

    // Record the intended public ID before upload, even if its caller later rolls back.
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registerUpload(String publicId, String type) {
        jdbc.update("INSERT INTO cloud_media_cleanup (cloud_name, public_id, resource_type, not_before) VALUES (?, ?, ?, ?)",
                storage.cloudName(), publicId, type, Timestamp.valueOf(LocalDateTime.now().plusHours(24)));
    }

    // Deletion is queued in the caller's transaction and only processed after commit.
    @Transactional
    public void registerDeletion(String cloudName, String publicId, String type) {
        int updated = jdbc.update("UPDATE cloud_media_cleanup SET resource_type = ?, not_before = ? WHERE cloud_name = ? AND public_id = ?",
                type, Timestamp.valueOf(LocalDateTime.now()), cloudName, publicId);
        if (updated == 0) jdbc.update("INSERT INTO cloud_media_cleanup (cloud_name, public_id, resource_type, not_before) VALUES (?, ?, ?, ?)",
                cloudName, publicId, type, Timestamp.valueOf(LocalDateTime.now()));
    }

    @Scheduled(fixedDelayString = "${app.cloudinary.cleanup-delay-ms:300000}")
    public void retryPending() {
        if (storage.cloudName().isBlank()) return;
        List<CleanupItem> items = jdbc.query("SELECT TOP 50 public_id, resource_type FROM cloud_media_cleanup WHERE cloud_name = ? AND not_before <= SYSDATETIME() ORDER BY created_at",
                (rs, row) -> new CleanupItem(rs.getString(1), rs.getString(2)), storage.cloudName());
        for (CleanupItem item : items) {
            try {
                Integer references = jdbc.queryForObject("SELECT COUNT(*) FROM dish_media WHERE cloud_name = ? AND cloud_public_id = ?", Integer.class, storage.cloudName(), item.id());
                if ((references != null && references > 0) || storage.destroy(item.id(), item.type()))
                    jdbc.update("DELETE FROM cloud_media_cleanup WHERE cloud_name = ? AND public_id = ?", storage.cloudName(), item.id());
            } catch (Exception ex) { log.warn("Cloud media cleanup failed; request retained for retry."); }
        }
    }
    private record CleanupItem(String id, String type) { }
}
