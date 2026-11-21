package com.aerialt.sparks.common.error;

import java.net.URI;
import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Traduce las excepciones a ProblemDetail (RFC 9457). Los controllers no capturan
 * errores: todo lo que sale del dominio termina acá con un formato uniforme.
 */
@RestControllerAdvice
public class ManejadorGlobalErrores extends ResponseEntityExceptionHandler {

    private static final String BASE_TIPO = "https://sparks.local/errores/";

    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ProblemDetail recursoNoEncontrado(RecursoNoEncontradoException ex) {
        return problema(HttpStatus.NOT_FOUND, "recurso-no-encontrado", "Recurso no encontrado", ex);
    }

    @ExceptionHandler(TransicionInvalidaException.class)
    public ProblemDetail transicionInvalida(TransicionInvalidaException ex) {
        return problema(HttpStatus.CONFLICT, "transicion-invalida", "Transición de estado inválida", ex);
    }

    @ExceptionHandler(ReglaNegocioException.class)
    public ProblemDetail reglaNegocio(ReglaNegocioException ex) {
        return problema(HttpStatus.CONFLICT, "regla-negocio", "Regla de negocio violada", ex);
    }

    @ExceptionHandler(CredencialesInvalidasException.class)
    public ProblemDetail credencialesInvalidas(CredencialesInvalidasException ex) {
        return problema(HttpStatus.UNAUTHORIZED, "credenciales-invalidas", "Credenciales inválidas", ex);
    }

    /** 403: el usuario está autenticado pero su rol no puede hacer esta acción (@PreAuthorize). */
    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail accesoDenegado(AccessDeniedException ex) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN,
                "Tu rol no tiene permiso para esta acción");
        pd.setType(URI.create(BASE_TIPO + "acceso-denegado"));
        pd.setTitle("Acceso denegado");
        pd.setProperty("codigo", "ACCESO_DENEGADO");
        return pd;
    }

    /** R7: dos modificaciones concurrentes sobre la misma versión de una entidad. */
    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ProblemDetail conflictoVersion(ObjectOptimisticLockingFailureException ex) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "El recurso fue modificado por otro usuario. Volvé a cargarlo e intentá de nuevo.");
        pd.setType(URI.create(BASE_TIPO + "conflicto-version"));
        pd.setTitle("Conflicto de versión");
        pd.setProperty("codigo", "CONFLICTO_VERSION");
        return pd;
    }

    /**
     * Red de seguridad: un UNIQUE o FK de la base rechazó la operación (ej. dos altas
     * simultáneas con el mismo código que pasaron el chequeo del service).
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail conflictoDatos(DataIntegrityViolationException ex) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "La operación viola una restricción de integridad de los datos");
        pd.setType(URI.create(BASE_TIPO + "conflicto-datos"));
        pd.setTitle("Conflicto de datos");
        pd.setProperty("codigo", "CONFLICTO_DATOS");
        return pd;
    }

    /** 400 por Bean Validation, con la lista de campos inválidos en {@code errors}. */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<ErrorCampo> errores = ex.getBindingResult().getFieldErrors().stream()
                .map(fe -> new ErrorCampo(fe.getField(), fe.getDefaultMessage()))
                .toList();
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                "La solicitud tiene campos inválidos");
        pd.setType(URI.create(BASE_TIPO + "validacion"));
        pd.setTitle("Error de validación");
        pd.setProperty("codigo", "VALIDACION");
        pd.setProperty("errors", errores);
        return ResponseEntity.badRequest().body(pd);
    }

    private ProblemDetail problema(HttpStatus status, String slug, String titulo, DominioException ex) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, ex.getMessage());
        pd.setType(URI.create(BASE_TIPO + slug));
        pd.setTitle(titulo);
        pd.setProperty("codigo", ex.getCodigo());
        return pd;
    }

    /** Un campo inválido dentro de un error 400. */
    public record ErrorCampo(String campo, String mensaje) {
    }
}
