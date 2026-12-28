package com.roomies.api.controller;

import com.roomies.api.enums.ServiceResponse;
import com.roomies.api.model.request.RegistrationRequest;
import com.roomies.api.service.RegistrationService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class RegistrationControllerTest {

    @Test
    void registrationValidatesInputAndReturnsServiceResults() {
        RegistrationService service = mock(RegistrationService.class);
        RegistrationController controller = new RegistrationController(service);
        MockHttpServletRequest servletRequest = new MockHttpServletRequest();
        servletRequest.setRemoteAddr("127.0.0.1");
        RegistrationRequest request = new RegistrationRequest(
                "person@example.com", "Password!1", LocalDate.of(1990, 1, 1), "government-id", 1234567890L);

        RegistrationRequest invalid = new RegistrationRequest(
                "invalid", "weak", request.dateOfBirth(), request.governmentIdentification(), request.phoneNumber());
        assertEquals(HttpStatus.BAD_REQUEST, controller.registration(invalid, servletRequest).getStatusCode());
        verifyNoInteractions(service);

        when(service.registerNewUser(request)).thenReturn(ServiceResponse.FAULTY_IDENTIFIERS);
        assertEquals(HttpStatus.UNAUTHORIZED, controller.registration(request, servletRequest).getStatusCode());
        when(service.registerNewUser(request)).thenReturn(ServiceResponse.SUCCESSFUL);
        assertEquals(HttpStatus.OK, controller.registration(request, servletRequest).getStatusCode());
    }

    @Test
    void verificationReturnsBadRequestUnauthorizedAndSuccessResponses() {
        RegistrationService service = mock(RegistrationService.class);
        RegistrationController controller = new RegistrationController(service);

        when(service.verification("bad")).thenReturn(ServiceResponse.FAULTY_TOKEN);
        assertEquals(HttpStatus.UNAUTHORIZED, controller.verification("bad").getStatusCode());
        when(service.verification("good")).thenReturn(ServiceResponse.SUCCESSFUL);
        assertEquals(HttpStatus.OK, controller.verification("good").getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST, controller.verification(null).getStatusCode());
        verify(service).verification("bad");
        verify(service).verification("good");
    }
}
