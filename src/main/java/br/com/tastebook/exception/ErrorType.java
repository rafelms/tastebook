package br.com.tastebook.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorType {

    BAD_REQUEST(HttpStatus.BAD_REQUEST, "Requisição inválida"),
    FORBIDDEN(HttpStatus.FORBIDDEN, "Acesso negado"),
    RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND, "Recurso não encontrado"),
    CONFLICT(HttpStatus.CONFLICT, "Conflito com o estado atual"),
    BUSINESS_RULE(HttpStatus.UNPROCESSABLE_CONTENT, "Regra de negócio violada"),
    TOO_MANY_REQUESTS(HttpStatus.TOO_MANY_REQUESTS, "Limite de requisições atingido");

    private final HttpStatus status;
    private final String title;

}
