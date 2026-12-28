package com.loanmanagement.common.dto;

import lombok.Getter;

@Getter
public class ErrorResponse extends BaseResponse {

    private final String errorCode;

    public ErrorResponse(String errorCode, String message) {
        super(message, ResponseStatus.FAILED);
        this.errorCode = errorCode;
    }
}
