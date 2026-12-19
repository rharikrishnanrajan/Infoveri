package com.legaldms.dmsbackend.web.documents;

import com.legaldms.dmsbackend.security.ClientIpResolver;
import com.legaldms.dmsbackend.security.UserPrincipal;
import com.legaldms.dmsbackend.service.CustodyService;
import com.legaldms.dmsbackend.service.DocumentPersistenceService;
import com.legaldms.dmsbackend.service.DocumentService;
import com.legaldms.dmsbackend.web.CurrentUser;
import com.legaldms.dmsbackend.web.dto.CreateDocumentRequest;
import com.legaldms.dmsbackend.web.dto.CustodyEventResponse;
import com.legaldms.dmsbackend.web.dto.DocumentDetailResponse;
import com.legaldms.dmsbackend.web.dto.DocumentVersionResponse;
import com.legaldms.dmsbackend.web.dto.SignVersionRequest;
import com.legaldms.dmsbackend.web.dto.UpdateDocumentRequest;
import com.legaldms.dmsbackend.web.dto.VerifyIntegrityResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private final DocumentService documentService;
    private final CustodyService custodyService;

    public DocumentController(DocumentService documentService, CustodyService custodyService) {
        this.documentService = documentService;
        this.custodyService = custodyService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<DocumentDetailResponse> create(
            @Valid @RequestPart("metadata") CreateDocumentRequest metadata,
            @RequestPart("file") MultipartFile file,
            Authentication authentication,
            HttpServletRequest httpRequest) {
        UserPrincipal principal = CurrentUser.require(authentication);
        DocumentDetailResponse created = documentService.createDocument(
                metadata, file, principal.getId(), ClientIpResolver.resolve(httpRequest));
        return ResponseEntity.created(URI.create("/api/documents/" + created.id())).body(created);
    }

    @PostMapping(path = "/{id}/versions", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<DocumentVersionResponse> uploadVersion(
            @PathVariable UUID id,
            @RequestPart("file") MultipartFile file,
            Authentication authentication,
            HttpServletRequest httpRequest) {
        UserPrincipal principal = CurrentUser.require(authentication);
        DocumentVersionResponse created = documentService.uploadVersion(
                id, file, principal.getId(), ClientIpResolver.resolve(httpRequest));
        return ResponseEntity.created(
                URI.create("/api/documents/" + id + "/versions/" + created.id())).body(created);
    }

    @GetMapping("/{id}")
    public DocumentDetailResponse get(@PathVariable UUID id,
                                      Authentication authentication,
                                      HttpServletRequest httpRequest) {
        UserPrincipal principal = CurrentUser.require(authentication);
        return documentService.getDocument(id, principal.getId(), ClientIpResolver.resolve(httpRequest));
    }

    @PatchMapping("/{id}")
    public DocumentDetailResponse update(@PathVariable UUID id,
                                         @Valid @RequestBody UpdateDocumentRequest request,
                                         Authentication authentication,
                                         HttpServletRequest httpRequest) {
        UserPrincipal principal = CurrentUser.require(authentication);
        return documentService.updateDocument(id, request, principal.getId(),
                ClientIpResolver.resolve(httpRequest));
    }

    @GetMapping("/{id}/versions")
    public List<DocumentVersionResponse> listVersions(@PathVariable UUID id,
                                                      Authentication authentication,
                                                      HttpServletRequest httpRequest) {
        UserPrincipal principal = CurrentUser.require(authentication);
        return documentService.listVersions(id, principal.getId(), ClientIpResolver.resolve(httpRequest));
    }

    @GetMapping("/{id}/chain-of-custody")
    public List<CustodyEventResponse> chainOfCustody(@PathVariable UUID id,
                                                     Authentication authentication,
                                                     HttpServletRequest httpRequest) {
        UserPrincipal principal = CurrentUser.require(authentication);
        return custodyService.timeline(id, principal, ClientIpResolver.resolve(httpRequest));
    }

    @GetMapping("/{id}/versions/{versionId}/download")
    public ResponseEntity<StreamingResponseBody> download(@PathVariable UUID id,
                                                          @PathVariable UUID versionId,
                                                          Authentication authentication,
                                                          HttpServletRequest httpRequest) {
        UserPrincipal principal = CurrentUser.require(authentication);
        String ipAddress = ClientIpResolver.resolve(httpRequest);
        DocumentPersistenceService.VersionSnapshot snapshot =
                documentService.prepareDownload(id, versionId, principal.getId(), ipAddress);

        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(snapshot.fileName(), StandardCharsets.UTF_8)
                .build();
        MediaType contentType;
        try {
            contentType = MediaType.parseMediaType(snapshot.mimeType());
        } catch (InvalidMediaTypeException ex) {
            contentType = MediaType.APPLICATION_OCTET_STREAM;
        }

        StreamingResponseBody body = outputStream ->
                documentService.streamDownload(snapshot, outputStream, ipAddress);

        ResponseEntity.BodyBuilder builder = ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .contentType(contentType);
        if (snapshot.sizeBytes() != null) {
            builder.contentLength(snapshot.sizeBytes());
        }
        return builder.body(body);
    }

    @PostMapping("/{id}/versions/{versionId}/verify")
    public VerifyIntegrityResponse verify(@PathVariable UUID id,
                                          @PathVariable UUID versionId,
                                          Authentication authentication,
                                          HttpServletRequest httpRequest) {
        UserPrincipal principal = CurrentUser.require(authentication);
        return documentService.verify(id, versionId, principal.getId(),
                ClientIpResolver.resolve(httpRequest));
    }

    @PostMapping("/{id}/versions/{versionId}/signature")
    public DocumentVersionResponse sign(@PathVariable UUID id,
                                        @PathVariable UUID versionId,
                                        @Valid @RequestBody SignVersionRequest request,
                                        Authentication authentication,
                                        HttpServletRequest httpRequest) {
        UserPrincipal principal = CurrentUser.require(authentication);
        return documentService.signVersion(id, versionId, request, principal.getId(),
                ClientIpResolver.resolve(httpRequest));
    }
}
