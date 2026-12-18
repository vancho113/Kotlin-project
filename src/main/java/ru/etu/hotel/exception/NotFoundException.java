package ru.etu.hotel.exception;

/**
 * Сущность с указанным идентификатором не найдена (HTTP 404).
 */
public class NotFoundException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public NotFoundException(String entityName, Object id) {
        super(entityName + " с id=" + id + " не найден(а)");
    }
}
