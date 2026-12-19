package com.legaldms.dmsbackend.service;

import com.legaldms.dmsbackend.domain.User;
import com.legaldms.dmsbackend.domain.enums.ClassificationLevel;
import com.legaldms.dmsbackend.domain.enums.DocumentType;
import com.legaldms.dmsbackend.domain.enums.UserRole;
import com.legaldms.dmsbackend.domain.enums.UserStatus;
import com.legaldms.dmsbackend.repository.SearchQueryRepository;
import com.legaldms.dmsbackend.repository.UserRepository;
import com.legaldms.dmsbackend.security.AccessPolicy;
import com.legaldms.dmsbackend.security.UserPrincipal;
import com.legaldms.dmsbackend.web.dto.PageResponse;
import com.legaldms.dmsbackend.web.dto.SearchResultResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class SearchServiceTest {

    private UserRepository userRepository;
    private SearchQueryRepository searchQueryRepository;
    private AccessPolicy accessPolicy;
    private SearchService service;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        searchQueryRepository = mock(SearchQueryRepository.class);
        accessPolicy = mock(AccessPolicy.class);
        service = new SearchService(userRepository, searchQueryRepository, accessPolicy);
    }

    @Test
    void blankQueryIsRejectedBeforeSearching() {
        User user = user(UserRole.INVESTIGATING_OFFICER);
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> service.search("   ", null, null, null, null, null,
                PageRequest.of(0, 20), new UserPrincipal(user)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("must not be blank");
        verifyNoInteractions(searchQueryRepository);
    }

    @Test
    void reversedDateRangeIsRejected() {
        User user = user(UserRole.INVESTIGATING_OFFICER);
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        OffsetDateTime from = OffsetDateTime.now(ZoneOffset.UTC);
        OffsetDateTime to = from.minusDays(1);

        assertThatThrownBy(() -> service.search("theft", null, null, null, from, to,
                PageRequest.of(0, 20), new UserPrincipal(user)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("'from' must not be after 'to'");
        verifyNoInteractions(searchQueryRepository);
    }

    @Test
    void nonGlobalUserSearchesWithAccessScopeAndMappedPaging() {
        User user = user(UserRole.INVESTIGATING_OFFICER);
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(accessPolicy.hasGlobalReadAccess(user)).thenReturn(false);

        UUID caseId = UUID.randomUUID();
        UUID documentId = UUID.randomUUID();
        OffsetDateTime from = OffsetDateTime.parse("2026-01-01T00:00:00Z");
        OffsetDateTime to = OffsetDateTime.parse("2026-12-31T23:59:59Z");
        OffsetDateTime createdAt = OffsetDateTime.parse("2026-06-01T10:00:00Z");
        SearchQueryRepository.SearchHit hit = new SearchQueryRepository.SearchHit(
                documentId, "Warehouse theft report", DocumentType.POLICE_REPORT,
                ClassificationLevel.CONFIDENTIAL, List.of("theft", "warehouse"),
                caseId, "CR-2026/0412", "…<mark>theft</mark> at the warehouse…", 0.75, createdAt);
        when(searchQueryRepository.search(any(SearchQueryRepository.SearchQuery.class), eq(20), eq(0L)))
                .thenReturn(new SearchQueryRepository.SearchPage(List.of(hit), 41));

        PageResponse<SearchResultResponse> response = service.search(
                "  theft  ", caseId, DocumentType.POLICE_REPORT, ClassificationLevel.CONFIDENTIAL,
                from, to, PageRequest.of(0, 20), new UserPrincipal(user));

        assertThat(response.page()).isZero();
        assertThat(response.size()).isEqualTo(20);
        assertThat(response.totalElements()).isEqualTo(41);
        assertThat(response.totalPages()).isEqualTo(3);
        assertThat(response.content()).hasSize(1);
        SearchResultResponse result = response.content().getFirst();
        assertThat(result.id()).isEqualTo(documentId);
        assertThat(result.title()).isEqualTo("Warehouse theft report");
        assertThat(result.docType()).isEqualTo(DocumentType.POLICE_REPORT);
        assertThat(result.classification()).isEqualTo(ClassificationLevel.CONFIDENTIAL);
        assertThat(result.tags()).containsExactly("theft", "warehouse");
        assertThat(result.caseId()).isEqualTo(caseId);
        assertThat(result.caseNumber()).isEqualTo("CR-2026/0412");
        assertThat(result.snippet()).contains("<mark>theft</mark>");
        assertThat(result.rank()).isEqualTo(0.75);
        assertThat(result.createdAt()).isEqualTo(createdAt);

        ArgumentCaptor<SearchQueryRepository.SearchQuery> queryCaptor =
                ArgumentCaptor.forClass(SearchQueryRepository.SearchQuery.class);
        verify(searchQueryRepository).search(queryCaptor.capture(), eq(20), eq(0L));
        SearchQueryRepository.SearchQuery query = queryCaptor.getValue();
        assertThat(query.text()).isEqualTo("theft");
        assertThat(query.caseId()).isEqualTo(caseId);
        assertThat(query.type()).isEqualTo(DocumentType.POLICE_REPORT);
        assertThat(query.classification()).isEqualTo(ClassificationLevel.CONFIDENTIAL);
        assertThat(query.from()).isEqualTo(from);
        assertThat(query.to()).isEqualTo(to);
        assertThat(query.userId()).isEqualTo(user.getId());
        assertThat(query.now()).isNotNull();
    }

    @Test
    void globalReaderSkipsUserAccessScopeAndUnpagedUsesDefaults() {
        User admin = user(UserRole.ADMIN);
        when(userRepository.findById(admin.getId())).thenReturn(Optional.of(admin));
        when(accessPolicy.hasGlobalReadAccess(admin)).thenReturn(true);
        when(searchQueryRepository.search(any(SearchQueryRepository.SearchQuery.class), anyInt(), anyLong()))
                .thenReturn(new SearchQueryRepository.SearchPage(List.of(), 0));

        PageResponse<SearchResultResponse> response = service.search(
                "theft", null, null, null, null, null, Pageable.unpaged(), new UserPrincipal(admin));

        assertThat(response.content()).isEmpty();
        assertThat(response.page()).isZero();
        assertThat(response.size()).isEqualTo(20);
        assertThat(response.totalPages()).isZero();

        ArgumentCaptor<SearchQueryRepository.SearchQuery> queryCaptor =
                ArgumentCaptor.forClass(SearchQueryRepository.SearchQuery.class);
        verify(searchQueryRepository).search(queryCaptor.capture(), eq(20), eq(0L));
        assertThat(queryCaptor.getValue().userId()).isNull();
        assertThat(queryCaptor.getValue().now()).isNull();
    }

    @Test
    void pageSizeIsClampedAndOffsetUsesClampedSize() {
        User user = user(UserRole.PROSECUTOR);
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(accessPolicy.hasGlobalReadAccess(user)).thenReturn(false);
        when(searchQueryRepository.search(any(SearchQueryRepository.SearchQuery.class), anyInt(), anyLong()))
                .thenReturn(new SearchQueryRepository.SearchPage(List.of(), 250));

        PageResponse<SearchResultResponse> response = service.search(
                "report", null, null, null, null, null, PageRequest.of(1, 500), new UserPrincipal(user));

        assertThat(response.size()).isEqualTo(100);
        assertThat(response.page()).isEqualTo(1);
        assertThat(response.totalPages()).isEqualTo(3);
        verify(searchQueryRepository).search(any(SearchQueryRepository.SearchQuery.class), eq(100), eq(100L));
        verify(searchQueryRepository, never()).search(any(), eq(0), anyLong());
    }

    private User user(UserRole role) {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail(role.name().toLowerCase() + "@example.test");
        user.setFullName(role.name());
        user.setRole(role);
        user.setStatus(UserStatus.ACTIVE);
        return user;
    }
}
