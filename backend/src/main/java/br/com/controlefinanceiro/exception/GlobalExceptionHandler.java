package br.com.controlefinanceiro.exception;

import br.com.controlefinanceiro.model.TipoMovimentacao;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.util.Comparator;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import tools.jackson.databind.exc.InvalidFormatException;

/**
 * Converte todos os erros da API em Problem Details (RFC 9457) com as extensões
 * {@code codigo} e, para validação, {@code erros} (ver contracts/categorias-api.yaml).
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private static final String RESTRICAO_NOME_TIPO = "uk_categoria_nome_normalizado_tipo";
    private static final String RESTRICAO_MOVIMENTACAO_CATEGORIA = "fk_movimentacao_categoria";
    private static final String MENSAGEM_TIPO_INVALIDO = "Tipo inválido. Valores aceitos: RECEITA, DESPESA.";

    public record ErroCampo(String campo, String mensagem) {
    }

    @ExceptionHandler(RegraNegocioException.class)
    public ResponseEntity<ProblemDetail> tratarRegraNegocio(RegraNegocioException ex, HttpServletRequest request) {
        return problema(ex.getStatus(), ex.getTitulo(), ex.getMessage(), ex.getCodigo(), request);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> tratarValidacao(MethodArgumentNotValidException ex,
                                                         HttpServletRequest request) {
        List<ErroCampo> erros = ex.getBindingResult().getFieldErrors().stream()
                .map(erro -> new ErroCampo(erro.getField(), erro.getDefaultMessage()))
                .sorted(Comparator.comparing(ErroCampo::campo).thenComparing(ErroCampo::mensagem))
                .toList();
        String detalhe = erros.stream().map(ErroCampo::mensagem).distinct()
                .reduce((a, b) -> a + " " + b).orElse("Dados inválidos.");
        ResponseEntity<ProblemDetail> resposta =
                problema(HttpStatus.BAD_REQUEST, "Dados inválidos", detalhe, "VALIDACAO", request);
        resposta.getBody().setProperty("erros", erros);
        return resposta;
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ProblemDetail> tratarParametroInvalido(MethodArgumentTypeMismatchException ex,
                                                                 HttpServletRequest request) {
        if (ex.getRequiredType() == TipoMovimentacao.class) {
            return problema(HttpStatus.BAD_REQUEST, "Tipo inválido", MENSAGEM_TIPO_INVALIDO, "TIPO_INVALIDO", request);
        }
        return problema(HttpStatus.BAD_REQUEST, "Requisição inválida",
                "O parâmetro '" + ex.getName() + "' possui um valor inválido.", "REQUISICAO_INVALIDA", request);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ProblemDetail> tratarCorpoIlegivel(HttpMessageNotReadableException ex,
                                                             HttpServletRequest request) {
        if (causadoPorTipoInvalido(ex)) {
            return problema(HttpStatus.BAD_REQUEST, "Tipo inválido", MENSAGEM_TIPO_INVALIDO, "TIPO_INVALIDO", request);
        }
        return problema(HttpStatus.BAD_REQUEST, "Requisição inválida",
                "O corpo da requisição está ausente ou mal formatado.", "REQUISICAO_INVALIDA", request);
    }

    /** Segunda barreira para condições de corrida: as restrições do banco (FR-005, FR-013). */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ProblemDetail> tratarIntegridade(DataIntegrityViolationException ex,
                                                           HttpServletRequest request) {
        String causa = String.valueOf(ex.getMostSpecificCause().getMessage());
        if (causa.contains(RESTRICAO_NOME_TIPO)) {
            return problema(HttpStatus.CONFLICT, CategoriaDuplicadaException.TITULO,
                    "Já existe uma categoria com esse nome e tipo.", CategoriaDuplicadaException.CODIGO, request);
        }
        if (causa.contains(RESTRICAO_MOVIMENTACAO_CATEGORIA)) {
            return problema(HttpStatus.CONFLICT, CategoriaEmUsoException.TITULO,
                    "A categoria possui movimentações associadas e não pode ser excluída.",
                    CategoriaEmUsoException.CODIGO, request);
        }
        log.error("Violação de integridade não mapeada", ex);
        return erroInterno(request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> tratarInesperado(Exception ex, HttpServletRequest request) {
        if (ex instanceof ErrorResponse erroSpring) {
            HttpStatusCode status = erroSpring.getStatusCode();
            String titulo = switch (status.value()) {
                case 404 -> "Recurso não encontrado";
                case 405 -> "Método não permitido";
                case 415 -> "Tipo de conteúdo não suportado";
                default -> "Requisição inválida";
            };
            return problema(status, titulo, titulo + ".", "REQUISICAO_INVALIDA", request);
        }
        log.error("Erro inesperado ao processar {}", request.getRequestURI(), ex);
        return erroInterno(request);
    }

    private static ResponseEntity<ProblemDetail> erroInterno(HttpServletRequest request) {
        return problema(HttpStatus.INTERNAL_SERVER_ERROR, "Erro interno",
                "Ocorreu um erro inesperado. Tente novamente mais tarde.", "ERRO_INTERNO", request);
    }

    private static boolean causadoPorTipoInvalido(Throwable ex) {
        for (Throwable causa = ex; causa != null; causa = causa.getCause()) {
            if (causa instanceof InvalidFormatException formato && formato.getTargetType() == TipoMovimentacao.class) {
                return true;
            }
        }
        return false;
    }

    private static ResponseEntity<ProblemDetail> problema(HttpStatusCode status, String titulo, String detalhe,
                                                          String codigo, HttpServletRequest request) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(status, detalhe);
        problema.setTitle(titulo);
        problema.setInstance(URI.create(request.getRequestURI()));
        problema.setProperty("codigo", codigo);
        return ResponseEntity.status(status).body(problema);
    }
}
