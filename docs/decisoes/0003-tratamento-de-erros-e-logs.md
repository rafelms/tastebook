# 0003. Tratamento de erros único e padrão de logs

- **Data:** 06/12/2026
- **Status:** Proposta, aguardando aval do humano

## Contexto

O humano pediu um `GlobalExceptionHandler` único, sem criação massiva de exceções, e um padrão de logs com semântica correta.

## Decisão proposta

- Uma exceção de negócio, `ApiException`, com um `ErrorType` (enum com status HTTP e título) e a mensagem definida pelo service.
- `GlobalExceptionHandler` estende `ResponseEntityExceptionHandler` do Spring e responde sempre em `ProblemDetail` (RFC 9457). Erros 4xx são logados em `warn`, erros inesperados em `error` e viram 500 sem detalhes internos.
- Configuração de logs em `logback-spring.xml` (e não `logback.xml`): com esse nome o Spring Boot aplica os blocos `springProfile`, o que permite texto legível no `dev` e JSON (ECS) no `prod`.

## Consequências

- Um ponto único para mudar o formato de erro da API.
- Novos tipos de erro passam a ser um valor novo no enum, não uma classe nova.
