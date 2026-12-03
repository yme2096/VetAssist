package com.vetassist.controller;

import com.vetassist.dto.RegisterRequest;
import com.vetassist.entity.UserRole;
import com.vetassist.repository.AppUserRepository;
import com.vetassist.service.AccountActionService;
import com.vetassist.service.AuthService;
import com.vetassist.service.SecurityEventService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class AuthControllerRestrictedDemoTest {
    @Test
    void publicDemoRejectsRegistrationWithoutSyntheticDataAcknowledgement() {
        AuthService auth = mock(AuthService.class);
        AuthController controller = new AuthController(auth, mock(AppUserRepository.class),
                mock(AccountActionService.class), mock(SecurityEventService.class), true);

        var response = controller.farmer(new RegisterRequest(
                "Synthetic Farmer", "farmer@example.test", "SyntheticPassword123!", "+15550100", false));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        verifyNoInteractions(auth);
    }

    @Test
    void publicDemoAllowsRegistrationOnlyAfterExplicitSyntheticDataAcknowledgement() {
        AuthService auth = mock(AuthService.class);
        AuthController controller = new AuthController(auth, mock(AppUserRepository.class),
                mock(AccountActionService.class), mock(SecurityEventService.class), true);

        var response = controller.farmer(new RegisterRequest(
                "Synthetic Farmer", "farmer@example.test", "SyntheticPassword123!", "+15550100", true));

        assertEquals(HttpStatus.ACCEPTED, response.getStatusCode());
        verify(auth).register(any(RegisterRequest.class), eq(UserRole.FARMER));
    }
}
