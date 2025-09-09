package com.prueba.tareas.dto;


public record PasswordResetRequest(String token, String password) {}