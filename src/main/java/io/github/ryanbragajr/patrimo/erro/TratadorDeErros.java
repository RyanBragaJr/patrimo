package io.github.ryanbragajr.patrimo.erro;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Todo erro da API sai no mesmo formato, o ProblemDetail (RFC 9457): {"status", "title", "detail", ...}.
 * A classe-mãe já cuida dos erros do Spring (JSON quebrado, rota inexistente, tipo errado na URL…);
 * os textos em português deles estão em messages.properties.
 */
@RestControllerAdvice
class TratadorDeErros extends ResponseEntityExceptionHandler {

    @ExceptionHandler(NaoEncontradoException.class)
    ProblemDetail naoEncontrado(NaoEncontradoException erro) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, erro.getMessage());
    }

    @ExceptionHandler(RegraVioladaException.class)
    ProblemDetail regraViolada(RegraVioladaException erro) {
        return ProblemDetail.forStatusAndDetail(HttpStatusCode.valueOf(422), erro.getMessage());
    }

    // Senhas erradas demais em seguida, no login ou na troca de senha: o Retry-After diz os segundos que faltam
    @ExceptionHandler(MuitasTentativasException.class)
    ResponseEntity<ProblemDetail> muitasTentativas(MuitasTentativasException erro) {
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .header(HttpHeaders.RETRY_AFTER, String.valueOf(erro.getSegundos()))
                .body(ProblemDetail.forStatusAndDetail(HttpStatus.TOO_MANY_REQUESTS, erro.getMessage()));
    }

    // Do filtro de segurança: sem login (pediu uma rota fechada) ou login errado (e-mail desconhecido, senha errada ou conta
    // inativa: o mesmo texto para os três, para não revelar quem tem login)
    @ExceptionHandler(AuthenticationException.class)
    ProblemDetail semLogin(AuthenticationException erro) {
        String detalhe = erro instanceof InsufficientAuthenticationException
                ? "Entre no Patrimo para continuar."
                : "E-mail ou senha incorretos.";
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, detalhe);
    }

    // Do filtro de segurança: o papel não permite a rota, ou faltou o token de CSRF
    @ExceptionHandler(AccessDeniedException.class)
    ProblemDetail semPermissao(AccessDeniedException erro) {
        String detalhe = erro instanceof CsrfException
                ? "Falta o token de CSRF: mande o cookie XSRF-TOKEN de volta no cabeçalho X-XSRF-TOKEN."
                : "O seu perfil não permite esta ação.";
        return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, detalhe);
    }

    // Do serviço: o papel permite a rota, mas o registro é de outra pessoa
    @ExceptionHandler(ProibidoException.class)
    ProblemDetail proibido(ProibidoException erro) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, erro.getMessage());
    }

    @ExceptionHandler(ConflitoException.class)
    ProblemDetail conflito(ConflitoException erro) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, erro.getMessage());
        if (erro.getConflito() != null) {
            problema.setProperty("conflito", erro.getConflito());
        }
        return problema;
    }

    // Rede de segurança: se duas requisições passarem juntas pela checagem do serviço, a constraint do banco barra a segunda
    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail violacaoNoBanco(DataIntegrityViolationException erro) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Os dados conflitam com um registro que já existe.");
    }

    // A trava otimista (@Version do Ativo): outra requisição mudou o item entre a leitura e a gravação desta
    @ExceptionHandler(OptimisticLockingFailureException.class)
    ProblemDetail mudouNoMeioDoCaminho(OptimisticLockingFailureException erro) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "O item mudou enquanto você mexia nele. Carregue de novo e tente outra vez.");
    }

    // Devolve cada campo inválido com a sua mensagem: {"campos": {"nome": "não deve estar em branco"}}
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException erro, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Map<String, String> campos = new LinkedHashMap<>();
        erro.getBindingResult().getFieldErrors()
                .forEach(campo -> campos.putIfAbsent(campo.getField(), campo.getDefaultMessage()));
        ProblemDetail problema = erro.getBody();
        problema.setDetail("Há campos inválidos na requisição.");
        problema.setProperty("campos", campos);
        return handleExceptionInternal(erro, problema, headers, status, request);
    }
}
