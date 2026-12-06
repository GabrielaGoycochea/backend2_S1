package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.dto.AuthRequest;
import com.petsalud.backendpetsalud.dto.AuthResponse;
import com.petsalud.backendpetsalud.dto.ErrorRespuesta;
import com.petsalud.backendpetsalud.security.ActividadSospechosaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.petsalud.backendpetsalud.security.JwtUtil;
import com.petsalud.backendpetsalud.security.LoginAttemptService;
import com.petsalud.backendpetsalud.security.ReglasAcceso;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Locale;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Autenticacion", description = "Inicio de sesion y obtencion del token JWT")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final LoginAttemptService loginAttemptService;
    private final ActividadSospechosaService actividad;

    public AuthController(AuthenticationManager authenticationManager, JwtUtil jwtUtil,
                          LoginAttemptService loginAttemptService, ActividadSospechosaService actividad) {
        this.authenticationManager = authenticationManager;
        this.jwtUtil = jwtUtil;
        this.loginAttemptService = loginAttemptService;
        this.actividad = actividad;
    }

    // Autenticacion: valida email y contrasena y, si son correctos, devuelve un JWT.
    // Tras 5 intentos fallidos el email se bloquea 5 minutos (429 Too Many Requests).
    // Semana 3: cada intento queda en el log de seguridad con IP y fallos seguidos (nunca la contrasena).
    @PreAuthorize(ReglasAcceso.PUBLICO)
    @PostMapping("/login")
    @Operation(summary = "Iniciar sesion",
        description = "Valida el email y la contrasena y devuelve un token JWT para usar en el resto de la API (boton Authorize de Swagger UI). Es un endpoint publico. Tras 5 intentos fallidos el email se bloquea 5 minutos.",
        requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true, content = @Content(mediaType = "application/json", schema = @Schema(implementation = AuthRequest.class), examples = @ExampleObject(name = "Cliente de prueba", value = "{\"email\":\"cliente@petsalud.cl\",\"password\":\"su-contrasena\"}"))))
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Autenticacion correcta: devuelve el token JWT", content = @Content(mediaType = "application/json", schema = @Schema(implementation = AuthResponse.class))),
        @ApiResponse(responseCode = "400", description = "Cuerpo ausente o JSON mal formado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(name = "JSON mal formado", value = "{\"timestamp\":\"2026-12-04T20:29:41.346+00:00\",\"status\":400,\"error\":\"Bad Request\",\"path\":\"/api/auth/login\"}"))),
        @ApiResponse(responseCode = "401", description = "Credenciales invalidas. Tambien se devuelve cuando falta el email o la contrasena", content = @Content(mediaType = "text/plain", schema = @Schema(type = "string"), examples = @ExampleObject(name = "Credenciales invalidas", value = "Credenciales invalidas"))),
        @ApiResponse(responseCode = "429", description = "Email bloqueado temporalmente por 5 intentos fallidos. El header Retry-After indica los segundos de espera", headers = @Header(name = "Retry-After", description = "Segundos hasta poder reintentar", schema = @Schema(type = "integer", example = "300")), content = @Content(mediaType = "text/plain", schema = @Schema(type = "string"), examples = @ExampleObject(name = "Cuenta bloqueada", value = "Cuenta bloqueada temporalmente por demasiados intentos fallidos. Intente nuevamente en 5 minuto(s).")))
    })
    public ResponseEntity<?> login(@RequestBody AuthRequest request, HttpServletRequest http) {
        if (request == null || request.email() == null || request.email().isBlank()
                || request.password() == null) {
            actividad.loginFallido(http, null, 0);
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Credenciales invalidas");
        }
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        String claveIntentos = email + "|" + http.getRemoteAddr();

        long espera = loginAttemptService.segundosRestantes(claveIntentos);
        if (espera > 0) {
            long minutos = (espera + 59) / 60;
            actividad.loginDuranteBloqueo(http, email);
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .header(HttpHeaders.RETRY_AFTER, String.valueOf(espera))
                    .body("Cuenta bloqueada temporalmente por demasiados intentos fallidos. "
                            + "Intente nuevamente en " + minutos + " minuto(s).");
        }

        try {
            Authentication auth = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(email, request.password()));
            loginAttemptService.registrarExito(claveIntentos);
            actividad.loginExitoso(http, email);
            String token = jwtUtil.generarToken((UserDetails) auth.getPrincipal());
            return ResponseEntity.ok(new AuthResponse(token));
        } catch (AuthenticationException e) {
            boolean bloqueada = loginAttemptService.registrarFallo(claveIntentos);
            actividad.loginFallido(http, email, loginAttemptService.fallosRegistrados(claveIntentos));
            if (bloqueada) {
                actividad.cuentaBloqueada(http, email, loginAttemptService.minutosBloqueo());
            }
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Credenciales invalidas");
        }
    }
}
