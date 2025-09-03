package com.ap.text_share.paste;

import com.example.pastebin.paste.dto.*;
import com.example.pastebin.paste.model.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class CommentService {

    @Autowired
    private CommentRepository commentRepository;

    @Autowired
    private PasteRepository pasteRepository;

    @Transactional(readOnly = true)
    public List<CommentResp> getCommentsForPaste(Long pasteId) {
        Optional<Paste> pasteOpt = pasteRepository.findById(pasteId);

        if (pasteOpt.isEmpty()) {
            return List.of();
        }

        Paste paste = pasteOpt.get();
        List<Comment> topLevelComments = commentRepository
                .findByPasteAndParentCommentIsNullOrderByCreatedAtAsc(paste);

        return topLevelComments.stream()
                .map(this::convertToResponseWithReplies)
                .toList();
    }

    @Transactional(readOnly = true)
    public PageResp<CommentResp> getCommentsForPaste(Long pasteId, int page, int size) {
        Optional<Paste> pasteOpt = pasteRepository.findById(pasteId);

        if (pasteOpt.isEmpty()) {
            return new PageResp<>(List.of(), page, size, 0L, 0);
        }

        Paste paste = pasteOpt.get();
        Pageable pageable = PageRequest.of(page, size);
        Page<Comment> commentPage = commentRepository
                .findByPasteAndParentCommentIsNullOrderByCreatedAtAsc(paste, pageable);

        List<CommentResp> comments = commentPage.getContent().stream()
                .map(this::convertToResponseWithReplies)
                .toList();

        return new PageResp<>(
                comments,
                commentPage.getNumber(),
                commentPage.getSize(),
                commentPage.getTotalElements(),
                commentPage.getTotalPages()
        );
    }

    public boolean deleteComment(Long commentId, User currentUser) {
        Optional<Comment> commentOpt = commentRepository.findById(commentId);

        if (commentOpt.isEmpty()) {
            return false;
        }

        Comment comment = commentOpt.get();

        if (comment.getUser() == null || !comment.getUser().getId().equals(currentUser.getId())) {
            return false;
        }

        commentRepository.delete(comment); // Cascades to replies
        return true;
    }

    private CommentResp convertToResponse(Comment comment) {
        return new CommentResp(
                comment.getId(),
                comment.getContent(),
                comment.getAuthorName(),
                comment.getCreatedAt(),
                comment.getParentComment() != null ? comment.getParentComment().getId() : null,
                List.of() // replies will be populated separately
        );
    }

    private CommentResp convertToResponseWithReplies(Comment comment) {
        CommentResp response = convertToResponse(comment);

        List<Comment> replies = commentRepository.findByParentCommentOrderByCreatedAtAsc(comment);
        response.setReplies(replies.stream().map(this::convertToResponse).toList());

        return response;
    }
}