package com.ap.text_share.paste.dto;

import jakarta.validation.constraints.*;

public class CreateCommentReq {

    @NotBlank(message = "Comment content is required")
    @Size(max = 10_000, message = "Comment cannot exceed 10,000 characters")
    private String content;

    private Long parentCommentId; // null for top-level comments

    public CreateCommentReq() {}

    public CreateCommentReq(String content) {
        this.content = content;
    }

    public CreateCommentReq(String content, Long parentCommentId) {
        this.content = content;
        this.parentCommentId = parentCommentId;
    }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public Long getParentCommentId() { return parentCommentId; }
    public void setParentCommentId(Long parentCommentId) { this.parentCommentId = parentCommentId; }
}