package com.ap.text_share.paste;

import com.example.pastebin.paste.model.Paste;
import com.example.pastebin.paste.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface PasteRepository extends JpaRepository<Paste, Long> {

    Page<Paste> findByVisibilityOrderByCreatedAtDesc(Paste.Visibility visibility, Pageable pageable);

    Page<Paste> findByUserOrderByCreatedAtDesc(User user, Pageable pageable);

    Page<Paste> findByUserAndVisibilityOrderByCreatedAtDesc(User user, Paste.Visibility visibility, Pageable pageable);

    @Query("SELECT p FROM Paste p WHERE (p.expiresAt IS NULL OR p.expiresAt > :now) AND p.visibility = :visibility ORDER BY p.createdAt DESC")
    Page<Paste> findActiveByVisibility(@Param("visibility") Paste.Visibility visibility, @Param("now") LocalDateTime now, Pageable pageable);

    @Query("SELECT p FROM Paste p WHERE p.expiresAt IS NOT NULL AND p.expiresAt <= :now")
    List<Paste> findExpiredPastes(@Param("now") LocalDateTime now);

    @Query("SELECT p FROM Paste p WHERE p.visibility = 'PUBLIC' AND " +
            "(LOWER(p.title) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
            "LOWER(p.content) LIKE LOWER(CONCAT('%', :query, '%'))) " +
            "ORDER BY p.createdAt DESC")
    Page<Paste> searchPublicPastes(@Param("query") String query, Pageable pageable);

    Page<Paste> findByLanguageAndVisibilityOrderByCreatedAtDesc(String language, Paste.Visibility visibility, Pageable pageable);

    @Modifying
    @Query("UPDATE Paste p SET p.viewCount = p.viewCount + 1 WHERE p.id = :id")
    void incrementViewCount(@Param("id") Long id);

    @Query("SELECT p FROM Paste p WHERE p.id = :id AND " +
            "(p.visibility = 'PUBLIC' OR p.visibility = 'UNLISTED' OR " +
            "(p.visibility = 'PRIVATE' AND p.user = :user))")
    Optional<Paste> findAccessiblePaste(@Param("id") Long id, @Param("user") User user);

    long countByUser(User user);

    @Query(value = "SELECT * FROM paste_summary WHERE visibility = 'PUBLIC' ORDER BY created_at DESC LIMIT :limit",
            nativeQuery = true)
    List<Object[]> findRecentPublicPastesWithCommentCount(@Param("limit") int limit);
}