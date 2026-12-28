package com.loanmanagement.cms.controller;
import com.loanmanagement.cms.dto.request.RegisterUserRequest;
import com.loanmanagement.cms.dto.response.CreatedUserResponse;
import com.loanmanagement.cms.dto.request.LoginRequest;
import com.loanmanagement.cms.dto.response.LoginResponse;
import com.loanmanagement.cms.service.CmsLoginService;
import com.loanmanagement.cms.service.CmsRegistrationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cms")
@RequiredArgsConstructor()
public class CmsAuthController {
    private final CmsLoginService loginService;
    private final CmsRegistrationService registrationService;

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return loginService.authenticate(request);
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public CreatedUserResponse register(@Valid @RequestBody RegisterUserRequest request) {
        return registrationService.create(request);
    }

}
