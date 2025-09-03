package com.ap.text_share.paste.dto;

import com.example.pastebin.paste.model.Paste;
import jakarta.validation.constraints.*;

public class CreatePasteReq {

    @Size(max = 255, message = "Title cannot exceed 255 characters")
    private String title;

    @NotBlank(message = "Content is required")
    @Size(max = 1_000_000, message = "Content cannot exceed 1MB")
    private String content;

    @Size(max = 50, message = "Language cannot exceed 50 characters")
    private String language = "text";

    private Paste.Visibility visibility = Paste.Visibility.PUBLIC;

    @Min(value = 1, message = "Expiration must be at least 1 minute")
    @Max(value = 525600, message = "Expiration cannot exceed 1 year") // 365 * 24 * 60
    private Integer expirationMinutes;

    @Size(max = 100, message = "Password cannot exceed 100 characters")
    private String password;

    public CreatePasteReq() {}

    public CreatePasteReq(String content) {
        this.content = content;
    }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }

    public Paste.Visibility getVisibility() { return visibility; }
    public void setVisibility(Paste.Visibility visibility) { this.visibility = visibility; }

    public Integer getExpirationMinutes() { return expirationMinutes; }
    public void setExpirationMinutes(Integer expirationMinutes) { this.expirationMinutes = expirationMinutes; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
}