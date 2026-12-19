package com.legaldms.dmsbackend.web.cases;

import com.legaldms.dmsbackend.domain.User;
import com.legaldms.dmsbackend.domain.enums.UserRole;
import com.legaldms.dmsbackend.domain.enums.UserStatus;
import com.legaldms.dmsbackend.security.UserPrincipal;
import com.legaldms.dmsbackend.service.CaseService;
import com.legaldms.dmsbackend.web.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CaseAccessControllerTest {

    @Test
    void getUserWithoutCaseAccessReturns403JsonAndDoesNotLeakDetails() throws Exception {
        CaseService caseService = mock(CaseService.class);
        UUID caseId = UUID.randomUUID();
        User outsider = user(UserRole.FORENSIC_ANALYST);
        UserPrincipal principal = new UserPrincipal(outsider);
        Authentication authentication = new UsernamePasswordAuthenticationToken(
                principal, null, principal.getAuthorities());
        when(caseService.get(eq(caseId), any(UserPrincipal.class), any()))
                .thenThrow(new AccessDeniedException("denied"));
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new CaseController(caseService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        mockMvc.perform(get("/api/cases/{id}", caseId).principal(authentication))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.error").value("Forbidden"))
                .andExpect(jsonPath("$.message").value("Access denied"))
                .andExpect(jsonPath("$.path").value("/api/cases/" + caseId));

        verify(caseService).get(eq(caseId), any(UserPrincipal.class), any());
    }

    private static User user(UserRole role) {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail("user@example.test");
        user.setFullName("Test User");
        user.setRole(role);
        user.setStatus(UserStatus.ACTIVE);
        user.setTwoFactorEnabled(false);
        user.setFailedLoginCount(0);
        return user;
    }
}
