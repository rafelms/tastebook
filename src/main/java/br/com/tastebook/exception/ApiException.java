package br.com.tastebook.exception;

import lombok.Getter;

@Getter
public class ApiException extends RuntimeException {

    private final ErrorType type;

    public ApiException(ErrorType type, String message) {
        super(message);
        this.type = type;
    }

}
