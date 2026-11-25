package com.capgemini.test.code.adapter.in.web;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Datos necesarios para crear un usuario en la sala 1")
public record CreateUserRequest(
    @Schema(example = "pablo", description = "Nombre de usuario, máximo 6 caracteres")
    String name,
    @Schema(example = "email@email.com", description = "Email único que contiene @ y punto")
    String email,
    @Schema(example = "677998899", description = "Número de teléfono único")
    String phone,
    @Schema(example = "admin", description = "Rol admitido", allowableValues = {"admin", "superadmin"})
    @JsonProperty("rol") String role,
    @Schema(example = "23454234W", description = "DNI válido según el servicio externo")
    String dni) {}
