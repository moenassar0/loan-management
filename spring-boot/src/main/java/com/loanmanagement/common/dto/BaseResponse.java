package com.loanmanagement.common.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@AllArgsConstructor
public class BaseResponse {
    public enum ResponseStatus {
        FAILED,
        SUCCESS
    }
    String message;
    ResponseStatus status;
}
