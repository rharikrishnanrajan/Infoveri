package com.legaldms.dmsbackend.web.comments;

import com.legaldms.dmsbackend.security.ClientIpResolver;
import com.legaldms.dmsbackend.service.CommentService;
import com.legaldms.dmsbackend.web.CurrentUser;
import com.legaldms.dmsbackend.web.dto.CommentResponse;
import com.legaldms.dmsbackend.web.dto.CreateCommentRequest;
import com.legaldms.dmsbackend.web.dto.PageResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/documents/{id}/comments")
public class CommentController {

    private final CommentService commentService;

    public CommentController(CommentService commentService) {
        this.commentService = commentService;
    }

    @GetMapping
    public PageResponse<CommentResponse> list(@PathVariable UUID id,
                                              Pageable pageable,
                                              Authentication authentication,
                                              HttpServletRequest httpRequest) {
        return commentService.list(id, pageable, CurrentUser.require(authentication),
                ClientIpResolver.resolve(httpRequest));
    }

    @PostMapping
    public ResponseEntity<CommentResponse> create(@PathVariable UUID id,
                                                  @Valid @RequestBody CreateCommentRequest request,
                                                  Authentication authentication,
                                                  HttpServletRequest httpRequest) {
        CommentResponse created = commentService.create(id, request, CurrentUser.require(authentication),
                ClientIpResolver.resolve(httpRequest));
        return ResponseEntity.created(URI.create("/api/documents/" + id + "/comments/" + created.id()))
                .body(created);
    }
}
