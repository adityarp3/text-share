package com.ap.text_share.paste;

import com.example.pastebin.paste.dto.*;
import com.example.pastebin.paste.model.User;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Optional;
import java.util.Map;

@RestController
@RequestMapping("/api/pastes")
@CrossOrigin(origins = "*") // not for production
public class PasteController {

    @Autowired
    private PasteService pasteService;

    @Autowired
    private CommentService commentService;

    // create a new paste
    @PostMapping
    public ResponseEntity<?> createPaste(@Valid @RequestBody CreatePasteReq request,
                                         Authentication auth) {
        try {
            User currentUser = auth != null ? (User) auth.getPrincipal() : null;
            PasteResp paste = pasteService.createPaste(request, currentUser);
            return ResponseEntity.status(HttpStatus.CREATED).body(paste);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // get a specific paste
    @GetMapping("/{id}")
    public ResponseEntity<?> getPaste(@PathVariable Long id,
                                      @RequestParam(required = false) String password,
                                      Authentication auth) {
        User currentUser = auth != null ? (User) auth.getPrincipal() : null;
        Optional<PasteResp> paste = pasteService.getPaste(id, currentUser, password);

        if (paste.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(paste.get());
    }

    // get public pastes (homepage)
    @GetMapping
    public ResponseEntity<PageResp<PasteResp>> getPublicPastes(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        // Validate pagination parameters
        if (page < 0) page = 0;
        if (size < 1 || size > 100) size = 20;

        PageResp<PasteResp> pastes = pasteService.getPublicPastes(page, size);
        return ResponseEntity.ok(pastes);
    }

    // search pastes
    @GetMapping("/search")
    public ResponseEntity<PageResp<PasteResp>> searchPastes(
            @RequestParam String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        if (page < 0) page = 0;
        if (size < 1 || size > 100) size = 20;

        PageResp<PasteResp> results = pasteService.searchPastes(q, page, size);
        return ResponseEntity.ok(results);
    }

    // get user's own pastes
    @GetMapping("/my")
    public ResponseEntity<?> getMyPastes(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            Authentication auth) {

        if (auth == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Authentication required"));
        }

        if (page < 0) page = 0;
        if (size < 1 || size > 100) size = 20;

        User currentUser = (User) auth.getPrincipal();
        PageResp<PasteResp> pastes = pasteService.getUserPastes(currentUser, page, size);
        return ResponseEntity.ok(pastes);
    }

    // delete a paste
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deletePaste(@PathVariable Long id, Authentication auth) {
        if (auth == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Authentication required"));
        }

        User currentUser = (User) auth.getPrincipal();
        boolean deleted = pasteService.deletePaste(id, currentUser);

        if (deleted) {
            return ResponseEntity.ok(Map.of("message", "Paste deleted successfully"));
        } else {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Cannot delete this paste"));
        }
    }

    // get comments for a paste
    @GetMapping("/{id}/comments")
    public ResponseEntity<List<CommentResp>> getComments(@PathVariable Long id) {
        List<CommentResp> comments = commentService.getCommentsForPaste(id);
        return ResponseEntity.ok(comments);
    }

    // add a comment to a paste
    @PostMapping("/{id}/comments")
    public ResponseEntity<?> addComment(@PathVariable Long id,
                                        @Valid @RequestBody CreateCommentReq request,
                                        Authentication auth) {
        try {
            User currentUser = auth != null ? (User) auth.getPrincipal() : null;
            pasteService.addComment(id, request, currentUser);
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(Map.of("message", "Comment added successfully"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // delete a comment
    @DeleteMapping("/comments/{commentId}")
    public ResponseEntity<?> deleteComment(@PathVariable Long commentId, Authentication auth) {
        if (auth == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Authentication required"));
        }

        User currentUser = (User) auth.getPrincipal();
        boolean deleted = commentService.deleteComment(commentId, currentUser);

        if (deleted) {
            return ResponseEntity.ok(Map.of("message", "Comment deleted successfully"));
        } else {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Cannot delete this comment"));
        }
    }
}