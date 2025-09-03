package com.ap.text_share.paste.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDateTime;

public class PasteResp {

    private Long id;
    private String title;
    private String content;
    private String language;
    private String visibility;
    private String authorName;
    private Long viewCount;
    private Long commentCount;
    private boolean passwordProtected;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime expiresAt;


    public PasteResp() {}

    public PasteResp(Long id, String title, String content, String language, String visibility,
                     String authorName, Long viewCount, LocalDateTime createdAt,
                     LocalDateTime expiresAt, boolean passwordProtected, Long commentCount) {
        this.id = id;
        this.title = title;
        this.content = content;
        this.language = language;
        this.visibility = visibility;
        this.authorName = authorName;
        this.viewCount = viewCount;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
        this.passwordProtected = passwordProtected;
        this.commentCount = commentCount;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }

    public String getVisibility() { return visibility; }
    public void setVisibility(String visibility) { this.visibility = visibility; }

    public String getAuthorName() { return authorName; }
    public void setAuthorName(String authorName) { this.authorName = authorName; }

    public Long getViewCount() { return viewCount; }
    public void setViewCount(Long viewCount) { this.viewCount = viewCount; }

    public Long getCommentCount() { return commentCount; }
    public void setCommentCount(Long commentCount) { this.commentCount = commentCount; }

    public boolean isPasswordProtected() { return passwordProtected; }
    public void setPasswordProtected(boolean passwordProtected) { this.passwordProtected = passwordProtected; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getExpiresAt() { return expiresAt; }
    public void setExpiresAt(LocalDateTime expiresAt) { this.expiresAt = expiresAt; }
}