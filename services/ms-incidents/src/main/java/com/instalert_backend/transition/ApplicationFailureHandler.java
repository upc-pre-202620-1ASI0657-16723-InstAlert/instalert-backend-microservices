package com.instalert_backend.transition;

import com.instalert.chassis.ApplicationFailure;
import java.util.Map;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@org.springframework.core.annotation.Order(org.springframework.core.Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice
public class ApplicationFailureHandler {
  @ExceptionHandler(ApplicationFailure.class)
  public ResponseEntity<?> failure(ApplicationFailure error) {
    HttpStatus status =
        switch (error.kind()) {
          case INVALID -> HttpStatus.BAD_REQUEST;
          case FORBIDDEN -> HttpStatus.FORBIDDEN;
          case NOT_FOUND -> HttpStatus.NOT_FOUND;
          case CONFLICT -> HttpStatus.CONFLICT;
          case UNAVAILABLE -> HttpStatus.SERVICE_UNAVAILABLE;
        };
    return ResponseEntity.status(status)
        .body(
            Map.of(
                "status",
                status.value(),
                "error",
                status.getReasonPhrase(),
                "message",
                error.getMessage()));
  }
}
