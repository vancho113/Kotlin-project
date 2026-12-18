package ru.etu.hotel.exception;

/**
 * Нарушение бизнес-правила: номер занят, неверный переход статуса и т.п. (HTTP 409).
 */
public class BusinessRuleException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public BusinessRuleException(String message) {
        super(message);
    }
}
