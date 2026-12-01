package br.com.controlefinanceiro.exception;

import br.com.controlefinanceiro.model.TipoMovimentacao;
import jakarta.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.net.URI;
import java.time.LocalDate;
import java.time.YearMonth;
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
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.exc.InvalidFormatException;
import tools.jackson.databind.exc.MismatchedInputException;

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
        ResponseEntity<ProblemDetail> resposta =
                problema(ex.getStatus(), ex.getTitulo(), ex.getMessage(), ex.getCodigo(), request);
        if (!ex.getErros().isEmpty()) {
            resposta.getBody().setProperty("erros", ex.getErros());
        }
        return resposta;
    }

    /** Parâmetro de consulta obrigatório ausente (relatórios — 004, research R9). */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ProblemDetail> tratarParametroAusente(MissingServletRequestParameterException ex,
                                                                HttpServletRequest request) {
        String mensagem = switch (ex.getParameterName()) {
            case "dataInicio" -> "A data inicial é obrigatória.";
            case "dataFim" -> "A data final é obrigatória.";
            case "secao" -> "A seção é obrigatória.";
            default -> "O parâmetro '" + ex.getParameterName() + "' é obrigatório.";
        };
        ResponseEntity<ProblemDetail> resposta =
                problema(HttpStatus.BAD_REQUEST, "Dados inválidos", mensagem, "VALIDACAO", request);
        resposta.getBody().setProperty("erros", List.of(new ErroCampo(ex.getParameterName(), mensagem)));
        return resposta;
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

    /** Restrições em parâmetros de consulta (ex.: limite 1–50), validadas pelo próprio Spring MVC. */
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ProblemDetail> tratarValidacaoDeParametros(HandlerMethodValidationException ex,
                                                                     HttpServletRequest request) {
        List<ErroCampo> erros = ex.getParameterValidationResults().stream()
                .flatMap(resultado -> resultado.getResolvableErrors().stream()
                        .map(erro -> new ErroCampo(resultado.getMethodParameter().getParameterName(),
                                erro.getDefaultMessage())))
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
        if (ex.getRequiredType() == YearMonth.class) {
            return problema(HttpStatus.BAD_REQUEST, "Requisição inválida",
                    "O parâmetro '" + ex.getName() + "' deve estar no formato AAAA-MM.", "REQUISICAO_INVALIDA", request);
        }
        if (ex.getRequiredType() == LocalDate.class) {
            return problema(HttpStatus.BAD_REQUEST, "Requisição inválida",
                    "O parâmetro '" + ex.getName() + "' deve ser uma data no formato AAAA-MM-DD.",
                    "REQUISICAO_INVALIDA", request);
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
        ErroCampo erroDeFormato = erroDeFormato(ex);
        if (erroDeFormato != null) {
            ResponseEntity<ProblemDetail> resposta = problema(HttpStatus.BAD_REQUEST, "Dados inválidos",
                    erroDeFormato.mensagem(), "VALIDACAO", request);
            resposta.getBody().setProperty("erros", List.of(erroDeFormato));
            return resposta;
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
        if (causa.contains(RESTRICAO_MOVIMENTACAO_CATEGORIA) && causa.contains("is not present")) {
            // Categoria removida em paralelo ao registro/alteração de uma movimentação (research R8).
            return problema(HttpStatus.BAD_REQUEST, CategoriaReferenciadaInexistenteException.TITULO,
                    "A categoria informada não foi encontrada.", CategoriaReferenciadaInexistenteException.CODIGO,
                    request);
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

    /** Data ou valor com formato inválido no corpo vira erro de campo (FR-018). */
    private static ErroCampo erroDeFormato(Throwable ex) {
        for (Throwable causa = ex; causa != null; causa = causa.getCause()) {
            if (causa instanceof MismatchedInputException entrada) {
                String mensagem = entrada.getTargetType() == LocalDate.class ? "Data inválida."
                        : entrada.getTargetType() == BigDecimal.class ? "Valor inválido." : null;
                if (mensagem != null) {
                    return new ErroCampo(nomeDoCampo(entrada), mensagem);
                }
            }
        }
        return null;
    }

    private static String nomeDoCampo(JacksonException ex) {
        List<JacksonException.Reference> caminho = ex.getPath();
        return caminho.isEmpty() ? "" : String.valueOf(caminho.getLast().getPropertyName());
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
