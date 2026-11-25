package com.capgemini.test.code.adapter.in.web;

import java.net.URI;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.capgemini.test.code.application.CreateUserUseCase;
import com.capgemini.test.code.application.GetUserUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/users")
@Tag(name = "Usuarios", description = "Creación y consulta de usuarios de la sala 1")
public class UserController {
  private static final Logger LOGGER = LoggerFactory.getLogger(UserController.class);

  // La prueba fija la sala 1; sustituir esta constante por un roomId de ruta al permitir seleccionar sala.
  private static final long DEFAULT_ROOM = 1L;

  private final CreateUserUseCase createUserUseCase;
  private final GetUserUseCase getUserUseCase;
  private final UserApiMapper mapper;

  public UserController(
      CreateUserUseCase createUserUseCase,
      GetUserUseCase getUserUseCase,
      UserApiMapper mapper) {
    this.createUserUseCase = createUserUseCase;
    this.getUserUseCase = getUserUseCase;
    this.mapper = mapper;
  }

  @PostMapping
  @Operation(summary = "Crear usuario", description = "Valida el DNI y crea el usuario en la sala 1")
  @ApiResponses({
    @ApiResponse(responseCode = "201", description = "Usuario creado",
        content = @Content(schema = @Schema(implementation = UserIdResponse.class))),
    @ApiResponse(responseCode = "409", description = "Datos inválidos o duplicados",
        content = @Content(schema = @Schema(implementation = ApiError.class))),
    @ApiResponse(responseCode = "502", description = "Servicio externo no disponible",
        content = @Content(schema = @Schema(implementation = ApiError.class)))
  })
  public ResponseEntity<UserIdResponse> create(@RequestBody CreateUserRequest request) {
    LOGGER.debug("Creating user request received: role={}", request.role());
    Long id = createUserUseCase.create(mapper.toCommand(request), DEFAULT_ROOM);
    URI location =
        ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(id)
            .toUri();
    ResponseEntity<UserIdResponse> response =
        ResponseEntity.created(location).body(new UserIdResponse(id));
    LOGGER.debug("Returning created-user response: status={}", response.getStatusCode().value());
    return response;
  }

  @GetMapping("/{userId}")
  @Operation(summary = "Consultar usuario", description = "Obtiene un usuario por ID dentro de la sala 1")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "Usuario encontrado",
        content = @Content(schema = @Schema(implementation = UserResponse.class))),
    @ApiResponse(responseCode = "404", description = "Usuario o sala no encontrados",
        content = @Content(schema = @Schema(implementation = ApiError.class)))
  })
  public UserResponse get(@PathVariable Long userId) {
    LOGGER.debug("Getting user: userId={}", userId);
    UserResponse response = mapper.toResponse(getUserUseCase.get(userId, DEFAULT_ROOM));
    LOGGER.debug("Returning user response");
    return response;
  }
}
