package com.loanmanagement.cms.service;

import com.loanmanagement.cms.dto.response.LoginResponse;
import com.loanmanagement.cms.model.CmsUser;
import com.loanmanagement.cms.dto.request.LoginRequest;
import com.loanmanagement.cms.repository.CmsUserRepository;
import com.loanmanagement.common.dto.BaseResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class CmsLoginService {
    private final CmsUserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtEncoder encoder;

    @Transactional(readOnly = true)
    public LoginResponse authenticate(LoginRequest request) {
        String email = request.getEmail().strip().toLowerCase(Locale.ROOT);

        CmsUser user = users.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Invalid credentials"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())
                || !user.isEnabled()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
        }

        String token = getToken(user);
        return new LoginResponse(token, "Logged In", BaseResponse.ResponseStatus.SUCCESS);
    }

    private String getToken(CmsUser user){
        Instant now = Instant.now();
        long expiry = 3600L;
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("self")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(expiry))
                .subject(user.getId().toString())
                .build();
        return this.encoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();
    }

}
