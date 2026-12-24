package in.honestmirror.controller;

import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {
  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<Map<String,String>> invalidValidation(MethodArgumentNotValidException exception) {
    String message="Invalid request";
    if(exception.getBindingResult().getFieldError()!=null) {
      message=exception.getBindingResult().getFieldError().getDefaultMessage();
    }
    return ResponseEntity.badRequest().body(Map.of("error",message));
  }

  @ExceptionHandler(HttpMessageNotReadableException.class)
  public ResponseEntity<Map<String,String>> unreadable(HttpMessageNotReadableException exception) {
    return ResponseEntity.badRequest().body(Map.of("error","Malformed request"));
  }

  @ExceptionHandler(SecurityException.class)
  public ResponseEntity<Map<String,String>> forbidden(SecurityException exception) {
    return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error",exception.getMessage()));
  }
}
