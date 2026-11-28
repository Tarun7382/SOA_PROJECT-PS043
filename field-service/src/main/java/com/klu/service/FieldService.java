package com.klu.service;

import com.klu.entity.Field;
import com.klu.repository.FieldRepository;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class FieldService {

    private final FieldRepository repository;

    public FieldService(FieldRepository repository) {
        this.repository = repository;
    }

    // Get only the logged-in user's fields
    public List<Field> getAllFields(String userPhone) {
        return repository.findByUserPhone(userPhone);
    }

    // Get one field only if it belongs to the user
    public Field getFieldById(Long id, String userPhone) {
        return repository.findByFieldIdAndUserPhone(id, userPhone)
                .orElseThrow(() ->
                        new RuntimeException("Field not found"));
    }

    // Create a field for the logged-in user
    public Field createField(Field field, String userPhone) {
        field.setFieldId(null);
        field.setUserPhone(userPhone);

        return repository.save(field);
    }

    // Update only the user's own field
    public Field updateField(
            Long id,
            Field updatedField,
            String userPhone) {

        Field field = getFieldById(id, userPhone);

        field.setFieldName(updatedField.getFieldName());
        field.setCrop(updatedField.getCrop());
        field.setArea(updatedField.getArea());
        field.setMoistureThreshold(
                updatedField.getMoistureThreshold());
        field.setTargetMoisture(
                updatedField.getTargetMoisture());

        return repository.save(field);
    }

    // Delete only the user's own field
    public void deleteField(Long id, String userPhone) {
        Field field = getFieldById(id, userPhone);
        repository.delete(field);
    }
}