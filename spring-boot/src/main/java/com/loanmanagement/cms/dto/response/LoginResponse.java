package com.loanmanagement.cms.dto.response;

import com.loanmanagement.common.dto.BaseResponse;
import lombok.Getter;

@Getter
public class LoginResponse extends BaseResponse {
    private final String token;

    public LoginResponse(String token, String message, ResponseStatus status) {
        super(message, status);
        this.token = token;
    }
}
