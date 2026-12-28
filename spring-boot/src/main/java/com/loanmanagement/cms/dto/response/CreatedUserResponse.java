package com.loanmanagement.cms.dto.response;

import lombok.Value;

@Value
public class CreatedUserResponse {
    long id;
    String fullName;
    String email;
    String role;
    boolean enabled;
}
