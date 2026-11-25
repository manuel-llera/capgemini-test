package com.capgemini.test.code.adapter.in.web;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Identificador del usuario creado")
public record UserIdResponse(
    @Schema(example = "123", description = "ID generado y persistido") Long id) {}
