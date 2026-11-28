package com.klu;

import com.klu.service.FieldService;
import com.klu.entity.Field;
import com.klu.repository.FieldRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FieldServiceTest {

    @Mock
    private FieldRepository repository;

    @InjectMocks
    private FieldService fieldService;

    private Field field;

    @BeforeEach
    void setUp() {
        field = new Field();
        field.setFieldName("Green Valley");
        field.setCrop("Rice");
        field.setArea(12.5);
        field.setMoistureThreshold(35.0);
        field.setTargetMoisture(60.0);
    }

    @Test
    void testGetAllFields() {
        when(repository.findAll())
                .thenReturn(Arrays.asList(field));

        List<Field> result = fieldService.getAllFields();

        assertEquals(1, result.size());
        assertEquals("Green Valley",
                result.get(0).getFieldName());

        verify(repository).findAll();
    }

    @Test
    void testGetFieldById() {
        when(repository.findById(1L))
                .thenReturn(Optional.of(field));

        Field result = fieldService.getFieldById(1L);

        assertNotNull(result);
        assertEquals("Green Valley", result.getFieldName());

        verify(repository).findById(1L);
    }

    @Test
    void testGetFieldByIdNotFound() {
        when(repository.findById(999L))
                .thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> fieldService.getFieldById(999L)
        );

        assertEquals("Field not found", exception.getMessage());
    }

    @Test
    void testCreateField() {
        when(repository.save(field)).thenReturn(field);

        Field result = fieldService.createField(field);

        assertNotNull(result);
        assertEquals("Green Valley", result.getFieldName());

        verify(repository).save(field);
    }

    @Test
    void testUpdateField() {
        Field updatedField = new Field();
        updatedField.setFieldName("Updated Farm");
        updatedField.setCrop("Wheat");
        updatedField.setArea(15.0);
        updatedField.setMoistureThreshold(30.0);
        updatedField.setTargetMoisture(65.0);

        when(repository.findById(1L))
                .thenReturn(Optional.of(field));

        when(repository.save(any(Field.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Field result = fieldService.updateField(1L, updatedField);

        assertEquals("Updated Farm", result.getFieldName());
        assertEquals("Wheat", result.getCrop());
        assertEquals(15.0, result.getArea());
        assertEquals(30.0, result.getMoistureThreshold());
        assertEquals(65.0, result.getTargetMoisture());

        verify(repository).findById(1L);
        verify(repository).save(field);
    }

    @Test
    void testDeleteField() {
        doNothing().when(repository).deleteById(1L);

        fieldService.deleteField(1L);

        verify(repository).deleteById(1L);
    }
}