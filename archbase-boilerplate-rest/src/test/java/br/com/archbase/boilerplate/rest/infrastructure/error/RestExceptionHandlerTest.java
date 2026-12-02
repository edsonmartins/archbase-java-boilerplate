package br.com.archbase.boilerplate.rest.infrastructure.error;

import br.com.archbase.boilerplate.core.domain.exception.EntityNotFoundException;
import br.com.archbase.security.exception.ArchbasePasswordChangeRejectedException;
import br.com.archbase.validation.exception.ArchbaseValidationException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.context.request.ServletWebRequest;

import static org.assertj.core.api.Assertions.assertThat;

class RestExceptionHandlerTest {

    private final RestExceptionHandler handler = new RestExceptionHandler();

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void preencheOPathSemQueryString() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/produtos/42");
        request.setQueryString("token=segredo");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        ResponseEntity<Object> resposta = handler.handleEntityNotFound(new EntityNotFoundException("Produto", "42"));

        ApiError erro = (ApiError) resposta.getBody();
        assertThat(erro.getPath()).isEqualTo("/api/v1/produtos/42");
    }

    @Test
    void semRequisicaoEmCursoMantemPathNulo() {
        ResponseEntity<Object> resposta = handler.handleEntityNotFound(new EntityNotFoundException("Produto", "42"));

        assertThat(((ApiError) resposta.getBody()).getPath()).isNull();
    }

    // O tratador genérico (Exception.class) fica à frente do archbase-error-handling (HIGHEST_PRECEDENCE) e
    // respondia 500 a recusas que o framework devolve como 400: troca de senha recusada e senha fora da política.

    @Test
    void trocaDeSenhaRecusadaResponde400ComAMensagem() {
        ResponseEntity<Object> resposta = handler.handleAllExceptions(
                new ArchbasePasswordChangeRejectedException("Senha incorreta"), requisicao());

        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(((ApiError) resposta.getBody()).getMessage()).isEqualTo("Senha incorreta");
    }

    @Test
    void senhaForaDaPoliticaResponde400ComAMensagem() {
        ResponseEntity<Object> resposta = handler.handleArchbaseValidation(
                new ArchbaseValidationException("A senha deve ter no mínimo 12 caracteres."));

        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(((ApiError) resposta.getBody()).getMessage()).isEqualTo("A senha deve ter no mínimo 12 caracteres.");
    }

    @Test
    void excecaoSemStatusDeclaradoContinua500() {
        ResponseEntity<Object> resposta = handler.handleAllExceptions(new IllegalStateException("falha"), requisicao());

        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(((ApiError) resposta.getBody()).getMessage()).isEqualTo("Ocorreu um erro interno no servidor");
    }

    private static ServletWebRequest requisicao() {
        return new ServletWebRequest(new MockHttpServletRequest("PATCH", "/api/v1/user"));
    }
}
