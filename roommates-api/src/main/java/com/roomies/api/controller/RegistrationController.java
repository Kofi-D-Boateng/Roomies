package com.roomies.api.controller;

import com.roomies.api.enums.ServiceResponse;
import com.roomies.api.model.request.RegistrationRequest;
import com.roomies.api.service.RegistrationService;
import com.roomies.api.util.Utils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Objects;

import static com.roomies.api.util.Utils.*;

@RestController
@RequiredArgsConstructor
@RequestMapping(path = "/api/v1/registration")
@Slf4j
@Tag(name = "Registration", description = "Create and verify user accounts")
public class RegistrationController {

    private final RegistrationService registrationService;

    @PostMapping("/signup")
    @Operation(summary = "Register an account", description = "Submits account details to begin registration.")
    public ResponseEntity<ServiceResponse> registration(@RequestBody RegistrationRequest request, HttpServletRequest servletRequest){
        if(!Utils.emailCheck(request.email()) || !Utils.passwordChecker(request.password())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(null);
        }
        log.info("New Signup request for ip: {} ",getRealIp(servletRequest));
        ServiceResponse response = registrationService.registerNewUser(request);
        if(!response.equals(ServiceResponse.SUCCESSFUL)){
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }
        return ResponseEntity.status(HttpStatus.OK).body(null);
    }

    @GetMapping("/verification")
    @Operation(summary = "Verify an account", description = "Completes registration using the verification token.")
    public ResponseEntity<ServiceResponse> verification(
            @Parameter(description = "Token sent to the user's email address", required = true)
            @RequestParam("token") String verificationToken){
        if(Objects.isNull(verificationToken)){
            log.error("Token was not present in the url path.");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(null);
        } else {
            log.info("Beginning Registration process for token: {}",verificationToken);
        }

        ServiceResponse response = registrationService.verification(verificationToken);

        if(!response.equals(ServiceResponse.SUCCESSFUL)){
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        } else {
            return ResponseEntity.status(HttpStatus.OK).body(null);
        }
    }
}
