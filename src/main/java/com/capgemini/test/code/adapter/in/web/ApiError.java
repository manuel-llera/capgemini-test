package com.capgemini.test.code.adapter.in.web;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Error HTTP devuelto por la API")
public record ApiError(
    @Schema(example = "409", description = "Código HTTP") int code,
    @Schema(example = "error validation email", description = "Mensaje de validación")
        String message) {}
