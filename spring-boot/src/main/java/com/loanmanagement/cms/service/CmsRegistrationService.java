package com.loanmanagement.cms.service;

import com.loanmanagement.cms.dto.response.CreatedUserResponse;
import com.loanmanagement.cms.dto.request.RegisterUserRequest;
import com.loanmanagement.cms.model.CmsRole;
import com.loanmanagement.cms.model.CmsUser;
import com.loanmanagement.cms.repository.CmsRoleRepository;
import com.loanmanagement.cms.repository.CmsUserRepository;
import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class CmsRegistrationService {
    private final CmsUserRepository users;
    private final CmsRoleRepository roles;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public CreatedUserResponse create(RegisterUserRequest request) {
        CmsRole role = resolveRole(request.getRole());
        String hash = passwordEncoder.encode(request.getPassword());
        CmsUser user = new CmsUser(request.getFullName(), request.getEmail(), hash, role);
        try {
            users.saveAndFlush(user);
        } catch (DataIntegrityViolationException ex) {
            if (ex.getCause() instanceof ConstraintViolationException violation
                    && violation.getKind() == ConstraintViolationException.ConstraintKind.UNIQUE) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
            }
            throw ex;
        }
        return new CreatedUserResponse(user.getId(), user.getFullName(), user.getEmail(), role.getCode(), user.isEnabled());
    }

    private CmsRole resolveRole(String code) {
        if (code == null) {
            return roles.findByRegistrationDefaultTrue()
                    .orElseThrow(() -> new IllegalStateException("No default CMS role configured"));
        }
        return roles.findByCode(code)
                .filter(role -> role.getCode().equals(code))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown CMS role"));
    }
}
