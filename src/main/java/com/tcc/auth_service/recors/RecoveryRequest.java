package com.prueba.tareas.dto;

import jakarta.validation.constraints.NotBlank;

public record RecoveryRequest(@NotBlank
                               String username, String email) {}