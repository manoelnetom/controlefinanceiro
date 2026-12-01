package br.com.controlefinanceiro.exception;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.SQLException;
import java.time.YearMonth;
import org.springframework.core.MethodParameter;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();
    private final MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/categorias");

    private ResponseEntity<ProblemDetail> tratar(String mensagemDoBanco) {
        return handler.tratarIntegridade(
                new DataIntegrityViolationException("falha", new SQLException(mensagemDoBanco)), request);
    }

    @Test
    void violacaoDaUnicidadeNomeTipoViraCategoriaDuplicada() {
        ResponseEntity<ProblemDetail> resposta = tratar("violates unique constraint \"uk_categoria_nome_normalizado_tipo\"");

        assertThat(resposta.getStatusCode().value()).isEqualTo(409);
        assertThat(resposta.getBody().getProperties()).containsEntry("codigo", "CATEGORIA_DUPLICADA");
    }

    @Test
    void violacaoDaChaveEstrangeiraViraCategoriaEmUso() {
        ResponseEntity<ProblemDetail> resposta = tratar("violates foreign key constraint \"fk_movimentacao_categoria\"");

        assertThat(resposta.getStatusCode().value()).isEqualTo(409);
        assertThat(resposta.getBody().getProperties()).containsEntry("codigo", "CATEGORIA_EM_USO");
    }

    @Test
    void violacaoNaoMapeadaUsaCodigoDoContrato() {
        ResponseEntity<ProblemDetail> resposta = tratar("violates check constraint \"movimentacao_valor_check\"");

        assertThat(resposta.getStatusCode().value()).isEqualTo(500);
        assertThat(resposta.getBody().getProperties()).containsEntry("codigo", "ERRO_INTERNO");
        assertThat(resposta.getBody().getDetail()).isEqualTo("Ocorreu um erro inesperado. Tente novamente mais tarde.");
    }

    @Test
    void chaveEstrangeiraAusenteNaInsercaoViraCategoriaNaoEncontrada() {
        ResponseEntity<ProblemDetail> resposta = tratar("insert or update on table \"movimentacao\" violates foreign key "
                + "constraint \"fk_movimentacao_categoria\" Detail: Key (categoria_id)=(9) is not present in table");

        assertThat(resposta.getStatusCode().value()).isEqualTo(400);
        assertThat(resposta.getBody().getProperties()).containsEntry("codigo", "CATEGORIA_NAO_ENCONTRADA");
    }

    @Test
    void chaveEstrangeiraAindaReferenciadaContinuaCategoriaEmUso() {
        ResponseEntity<ProblemDetail> resposta = tratar("update or delete on table \"categoria\" violates foreign key "
                + "constraint \"fk_movimentacao_categoria\" Detail: Key (id)=(9) is still referenced");

        assertThat(resposta.getStatusCode().value()).isEqualTo(409);
        assertThat(resposta.getBody().getProperties()).containsEntry("codigo", "CATEGORIA_EM_USO");
    }

    @Test
    void mesInvalidoNoParametroTemMensagemDoFormato() throws Exception {
        MethodParameter parametro = new MethodParameter(
                GlobalExceptionHandlerTest.class.getDeclaredMethod("metodoComMes", YearMonth.class), 0);
        var ex = new MethodArgumentTypeMismatchException("2026-13", YearMonth.class, "mes", parametro, null);

        ResponseEntity<ProblemDetail> resposta = handler.tratarParametroInvalido(ex, request);

        assertThat(resposta.getStatusCode().value()).isEqualTo(400);
        assertThat(resposta.getBody().getProperties()).containsEntry("codigo", "REQUISICAO_INVALIDA");
        assertThat(resposta.getBody().getDetail()).isEqualTo("O parâmetro 'mes' deve estar no formato AAAA-MM.");
    }

    @SuppressWarnings("unused")
    private void metodoComMes(YearMonth mes) {
    }
}
