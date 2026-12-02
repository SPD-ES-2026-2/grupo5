package br.ufg.inf.canteiro.api.web;

import br.ufg.inf.canteiro.comum.erro.EntidadeNaoEncontradaException;
import br.ufg.inf.canteiro.comum.erro.RegraDeNegocioException;
import br.ufg.inf.canteiro.comum.erro.ValidacaoException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import tools.jackson.core.JacksonException;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Converte as exceções em respostas no formato RFC 9457 ({@link ProblemDetail}, {@code application/problem+json}).
 *
 * <table>
 *   <caption>Mapeamento de exceções</caption>
 *   <tr><th>Exceção</th><th>Status</th></tr>
 *   <tr><td>{@link ValidacaoException}, {@link MethodArgumentNotValidException}, JSON ilegível</td>
 *       <td>400, com a propriedade {@code erros: {campo: mensagem}}</td></tr>
 *   <tr><td>{@link EntidadeNaoEncontradaException}</td><td>404</td></tr>
 *   <tr><td>{@link RegraDeNegocioException}</td><td>422</td></tr>
 *   <tr><td>{@link DuplicateKeyException} (índice único)</td><td>409</td></tr>
 *   <tr><td>{@link DataAccessResourceFailureException} (MongoDB fora do ar)</td><td>503</td></tr>
 * </table>
 */
@RestControllerAdvice
public class ControladorErros extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ControladorErros.class);
    private static final String ERROS = "erros";
    private static final String TITULO_DADOS_INVALIDOS = "Dados inválidos";

    /**
     * Construtor usado pelo Spring.
     */
    public ControladorErros() {
        // sem estado inicial
    }

    /**
     * Erros de campo detectados pelas regras de {@code comum}.
     *
     * @param ex      exceção com os erros por campo
     * @param request requisição atual
     * @return 400 com {@code erros}
     */
    @ExceptionHandler(ValidacaoException.class)
    public ResponseEntity<ProblemDetail> validacao(ValidacaoException ex, WebRequest request) {
        ProblemDetail problema = problema(HttpStatus.BAD_REQUEST, TITULO_DADOS_INVALIDOS,
                "Um ou mais campos são inválidos.", request);
        problema.setProperty(ERROS, ex.getErros());
        return resposta(problema);
    }

    /**
     * Registro inexistente ou excluído.
     *
     * @param ex      exceção
     * @param request requisição atual
     * @return 404
     */
    @ExceptionHandler(EntidadeNaoEncontradaException.class)
    public ResponseEntity<ProblemDetail> naoEncontrada(EntidadeNaoEncontradaException ex, WebRequest request) {
        ProblemDetail problema = problema(HttpStatus.NOT_FOUND, "Recurso não encontrado", ex.getMessage(), request);
        problema.setProperty("entidade", ex.getEntidade());
        problema.setProperty("id", ex.getId());
        return resposta(problema);
    }

    /**
     * Regra de negócio violada (transição inválida, sobreposição, duplicidade detectada pelo serviço etc.).
     *
     * @param ex      exceção
     * @param request requisição atual
     * @return 422
     */
    @ExceptionHandler(RegraDeNegocioException.class)
    public ResponseEntity<ProblemDetail> regraDeNegocio(RegraDeNegocioException ex, WebRequest request) {
        return resposta(problema(HttpStatus.UNPROCESSABLE_CONTENT, "Regra de negócio violada", ex.getMessage(),
                request));
    }

    /**
     * Violação de índice único que escapou da verificação prévia do serviço (ex.: gravações concorrentes ou
     * {@code id} enviado pelo cliente já existente).
     *
     * @param ex      exceção
     * @param request requisição atual
     * @return 409
     */
    @ExceptionHandler(DuplicateKeyException.class)
    public ResponseEntity<ProblemDetail> chaveDuplicada(DuplicateKeyException ex, WebRequest request) {
        LOG.info("Chave duplicada: {}", ex.getMessage());
        return resposta(problema(HttpStatus.CONFLICT, "Conflito",
                "Já existe um registro com o mesmo valor único (id, CPF, número do alvará ou ordem da etapa).",
                request));
    }

    /**
     * MongoDB indisponível.
     *
     * @param ex      exceção
     * @param request requisição atual
     * @return 503
     */
    @ExceptionHandler(DataAccessResourceFailureException.class)
    public ResponseEntity<ProblemDetail> bancoIndisponivel(DataAccessResourceFailureException ex,
                                                           WebRequest request) {
        LOG.error("MongoDB indisponível: {}", ex.getMessage());
        return resposta(problema(HttpStatus.SERVICE_UNAVAILABLE, "Banco de dados indisponível",
                "Não foi possível acessar o MongoDB. Tente novamente em instantes.", request));
    }

    /**
     * Erros de Bean Validation nos registros de requisição.
     *
     * @param ex      exceção com os erros de campo
     * @param headers cabeçalhos
     * @param status  status sugerido (400)
     * @param request requisição atual
     * @return 400 com {@code erros}
     */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
                                                                  HttpHeaders headers, HttpStatusCode status,
                                                                  WebRequest request) {
        Map<String, String> erros = ex.getBindingResult().getFieldErrors().stream()
                .collect(Collectors.toMap(FieldError::getField,
                        e -> e.getDefaultMessage() == null ? "inválido" : e.getDefaultMessage(),
                        (primeiro, outro) -> primeiro, LinkedHashMap::new));
        ex.getBindingResult().getGlobalErrors()
                .forEach(e -> erros.putIfAbsent(e.getObjectName(), e.getDefaultMessage()));
        ProblemDetail problema = problema(HttpStatus.BAD_REQUEST, TITULO_DADOS_INVALIDOS,
                "Um ou mais campos são inválidos.", request);
        problema.setProperty(ERROS, erros);
        return new ResponseEntity<>(problema, headers, HttpStatus.BAD_REQUEST);
    }

    /**
     * JSON malformado ou valor com formato inválido (data, enum, número).
     *
     * @param ex      exceção
     * @param headers cabeçalhos
     * @param status  status sugerido (400)
     * @param request requisição atual
     * @return 400, com {@code erros} quando o campo puder ser identificado
     */
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException ex,
                                                                  HttpHeaders headers, HttpStatusCode status,
                                                                  WebRequest request) {
        ProblemDetail problema = problema(HttpStatus.BAD_REQUEST, "Corpo da requisição inválido",
                "JSON malformado ou valor em formato inválido (datas em ISO-8601, enums em maiúsculas, "
                        + "decimais como número).", request);
        if (ex.getCause() instanceof JacksonException jackson && !jackson.getPath().isEmpty()) {
            String campo = jackson.getPath().stream()
                    .map(r -> r.getPropertyName() != null ? r.getPropertyName() : "[" + r.getIndex() + "]")
                    .collect(Collectors.joining("."));
            problema.setProperty(ERROS, Map.of(campo, "valor em formato inválido"));
        }
        return new ResponseEntity<>(problema, headers, HttpStatus.BAD_REQUEST);
    }

    /**
     * Parâmetro de rota ou de consulta com tipo inválido (ex.: {@code ?status=XYZ}).
     *
     * @param ex      exceção
     * @param headers cabeçalhos
     * @param status  status sugerido (400)
     * @param request requisição atual
     * @return 400 com {@code erros}
     */
    @Override
    protected ResponseEntity<Object> handleTypeMismatch(TypeMismatchException ex, HttpHeaders headers,
                                                        HttpStatusCode status, WebRequest request) {
        String campo = ex.getPropertyName() != null ? ex.getPropertyName() : "parametro";
        ProblemDetail problema = problema(HttpStatus.BAD_REQUEST, TITULO_DADOS_INVALIDOS,
                "Parâmetro com valor inválido: " + campo + "=" + ex.getValue(), request);
        problema.setProperty(ERROS, Map.of(campo, "valor inválido"));
        return new ResponseEntity<>(problema, headers, HttpStatus.BAD_REQUEST);
    }

    private static ProblemDetail problema(HttpStatus status, String titulo, String detalhe, WebRequest request) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(status, detalhe);
        problema.setTitle(titulo);
        if (request instanceof ServletWebRequest servlet) {
            problema.setInstance(URI.create(servlet.getRequest().getRequestURI()));
        }
        return problema;
    }

    private static ResponseEntity<ProblemDetail> resposta(ProblemDetail problema) {
        return ResponseEntity.status(problema.getStatus()).body(problema);
    }
}
