package ru.etu.hotel.controller;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import ru.etu.hotel.service.CrudService;

/**
 * Базовый REST-контроллер со стандартными CRUD-операциями.
 * Наследник задаёт только адрес ({@code @RequestMapping}) и конкретный сервис.
 *
 * <pre>
 * GET    /            — список
 * GET    /{id}        — один объект
 * POST   /            — создать (201 Created)
 * PUT    /{id}        — изменить
 * DELETE /{id}        — удалить (204 No Content)
 * </pre>
 */
public abstract class AbstractCrudController<RQ, RS> {

    protected final CrudService<RQ, RS> service;

    protected AbstractCrudController(CrudService<RQ, RS> service) {
        this.service = service;
    }

    @GetMapping
    public List<RS> findAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public RS findById(@PathVariable Long id) {
        return service.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RS create(@Valid @RequestBody RQ request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public RS update(@PathVariable Long id, @Valid @RequestBody RQ request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
