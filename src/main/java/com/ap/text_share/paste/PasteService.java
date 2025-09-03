package com.ap.text_share.paste;

import com.example.pastebin.paste.dto.*;
import com.example.pastebin.paste.model.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
@Transactional
public class PasteService {

    @Autowired
    private PasteRepository pasteRepository;

    @Autowired
    private CommentRepository commentRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ViewCountFlushJob viewCountFlushJob;

    public PasteResp createPaste(CreatePasteReq request, User currentUser) {
        Paste paste = new Paste();
        paste.setTitle(request.getTitle());
        paste.setContent(request.getContent());
        paste.setLanguage(request.getLanguage() != null ? request.getLanguage() : "text");
        paste.setVisibility(request.getVisibility() != null ? request.getVisibility() : Paste.Visibility.PUBLIC);
        paste.setUser(currentUser); // Can be null for anonymous pastes

        // expiration
        if (request.getExpirationMinutes() != null && request.getExpirationMinutes() > 0) {
            paste.setExpiresAt(LocalDateTime.now().plusMinutes(request.getExpirationMinutes()));
        }

        // password protection
        if (request.getPassword() != null && !request.getPassword().trim().isEmpty()) {
            paste.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        }

        if (paste.getContent().length() > 1_000_000) { // 1MB limit
            throw new IllegalArgumentException("Paste content too large (max 1MB)");
        }

        paste = pasteRepository.save(paste);
        return convertToResponse(paste);
    }

    @Transactional(readOnly = true)
    public Optional<PasteResp> getPaste(Long id, User currentUser, String password) {
        Optional<Paste> pasteOpt = pasteRepository.findById(id);

        if (pasteOpt.isEmpty()) {
            return Optional.empty();
        }

        Paste paste = pasteOpt.get();

        // expiration
        if (paste.isExpired()) {
            return Optional.empty();
        }

        // access permissions
        if (!canAccessPaste(paste, currentUser, password)) {
            return Optional.empty();
        }

        // view count
        incrementViewCountAsync(id);

        return Optional.of(convertToResponseWithComments(paste));
    }

    @Transactional(readOnly = true)
    public PageResp<PasteResp> getPublicPastes(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Paste> pastePage = pasteRepository.findActiveByVisibility(
                Paste.Visibility.PUBLIC,
                LocalDateTime.now(),
                pageable
        );

        return convertToPageResponse(pastePage);
    }

    @Transactional(readOnly = true)
    public PageResp<PasteResp> getUserPastes(User user, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Paste> pastePage = pasteRepository.findByUserOrderByCreatedAtDesc(user, pageable);
        return convertToPageResponse(pastePage);
    }

    @Transactional(readOnly = true)
    public PageResp<PasteResp> searchPastes(String query, int page, int size) {
        if (query == null || query.trim().isEmpty()) {
            return getPublicPastes(page, size);
        }

        Pageable pageable = PageRequest.of(page, size);
        Page<Paste> pastePage = pasteRepository.searchPublicPastes(query.trim(), pageable);
        return convertToPageResponse(pastePage);
    }

    public boolean deletePaste(Long id, User currentUser) {
        Optional<Paste> pasteOpt = pasteRepository.findById(id);

        if (pasteOpt.isEmpty()) {
            return false;
        }

        Paste paste = pasteOpt.get();

        if (paste.getUser() == null || !paste.getUser().getId().equals(currentUser.getId())) {
            return false;
        }

        pasteRepository.delete(paste);
        return true;
    }

    public void addComment(Long pasteId, CreateCommentReq request, User currentUser) {
        Optional<Paste> pasteOpt = pasteRepository.findById(pasteId);

        if (pasteOpt.isEmpty() || pasteOpt.get().isExpired()) {
            throw new IllegalArgumentException("Paste not found or expired");
        }

        Paste paste = pasteOpt.get();

        if (!canAccessPaste(paste, currentUser, null)) {
            throw new IllegalArgumentException("Cannot comment on this paste");
        }

        Comment comment = new Comment();
        comment.setContent(request.getContent());
        comment.setPaste(paste);
        comment.setUser(currentUser); // Can be null for anonymous

        if (request.getParentCommentId() != null) {
            Optional<Comment> parentOpt = commentRepository.findById(request.getParentCommentId());
            if (parentOpt.isPresent() && parentOpt.get().getPaste().getId().equals(pasteId)) {
                comment.setParentComment(parentOpt.get());
            }
        }

        commentRepository.save(comment);
    }

    private boolean canAccessPaste(Paste paste, User currentUser, String password) {
        if (!paste.isAccessibleByUser(currentUser)) {
            return false;
        }

        if (paste.isPasswordProtected()) {
            if (password == null) {
                return false;
            }
            return passwordEncoder.matches(password, paste.getPasswordHash());
        }

        return true;
    }

    private void incrementViewCountAsync(Long pasteId) {
        viewCountFlushJob.incrementViewCount(pasteId);
    }

    private PasteResp convertToResponse(Paste paste) {
        Long currentViewCount = viewCountFlushJob.getCurrentViewCount(paste.getId());

        return new PasteResp(
                paste.getId(),
                paste.getTitle(),
                paste.getContent(),
                paste.getLanguage(),
                paste.getVisibility().toString(),
                paste.getUser() != null ? paste.getUser().getUsername() : "Anonymous",
                currentViewCount,
                paste.getCreatedAt(),
                paste.getExpiresAt(),
                paste.isPasswordProtected(),
                0L
        );
    }

    private PasteResp convertToResponseWithComments(Paste paste) {
        PasteResp response = convertToResponse(paste);
        long commentCount = commentRepository.countByPaste(paste);

        Long currentViewCount = viewCountFlushJob.getCurrentViewCount(paste.getId());
        response.setViewCount(currentViewCount);
        response.setCommentCount(commentCount);

        return response;
    }

    private PageResp<PasteResp> convertToPageResponse(Page<Paste> pastePage) {
        return new PageResp<>(
                pastePage.getContent().stream().map(this::convertToResponse).toList(),
                pastePage.getNumber(),
                pastePage.getSize(),
                pastePage.getTotalElements(),
                pastePage.getTotalPages()
        );
    }
}