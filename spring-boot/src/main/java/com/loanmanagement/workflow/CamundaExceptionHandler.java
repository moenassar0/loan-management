package com.loanmanagement.workflow;

import com.loanmanagement.common.dto.ErrorResponse;
import io.camunda.client.api.command.ProblemException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class CamundaExceptionHandler {

    @ExceptionHandler(ProblemException.class)
    public ResponseEntity<ErrorResponse> handleCamundaException(
            ProblemException exception
    ) {
        return switch (exception.code()) {
            case 404 -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ErrorResponse(
                            "TASK_NOT_FOUND",
                            "The requested task does not exist."
                    ));

            case 409 -> ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(new ErrorResponse(
                            "TASK_CONFLICT",
                            "The task is no longer available for this action."
                    ));

            default -> ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                    .body(new ErrorResponse(
                            "WORKFLOW_ERROR",
                            "Unable to perform the requested workflow action."
                    ));
        };
    }
}
