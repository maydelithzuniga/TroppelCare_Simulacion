package com.tuckersoft.tropelcare.service;

import com.tuckersoft.tropelcare.exception.BadRequestException;

public final class EnumParser {
    private EnumParser() {}

    public static <E extends Enum<E>> E parse(Class<E> enumClass, String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new BadRequestException("El campo " + fieldName + " es obligatorio");
        }
        try {
            return Enum.valueOf(enumClass, value.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Valor inválido para " + fieldName + ": " + value);
        }
    }

    public static <E extends Enum<E>> E parseOptional(Class<E> enumClass, String value, String fieldName) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return parse(enumClass, value, fieldName);
    }
}
