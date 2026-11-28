package com.klu.controller;

import com.klu.entity.Field;
import com.klu.service.FieldService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/fields")
public class FieldController {

    private final FieldService service;

    public FieldController(FieldService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<List<Field>> getAllFields(
            @RequestHeader("X-User-Phone") String userPhone) {

        return ResponseEntity.ok(
                service.getAllFields(userPhone));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Field> getField(
            @PathVariable Long id,
            @RequestHeader("X-User-Phone") String userPhone) {

        return ResponseEntity.ok(
                service.getFieldById(id, userPhone));
    }

    @PostMapping
    public ResponseEntity<Field> createField(
            @RequestBody Field field,
            @RequestHeader("X-User-Phone") String userPhone) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.createField(field, userPhone));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Field> updateField(
            @PathVariable Long id,
            @RequestBody Field field,
            @RequestHeader("X-User-Phone") String userPhone) {

        return ResponseEntity.ok(
                service.updateField(id, field, userPhone));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteField(
            @PathVariable Long id,
            @RequestHeader("X-User-Phone") String userPhone) {

        service.deleteField(id, userPhone);

        return ResponseEntity.noContent().build();
    }
}