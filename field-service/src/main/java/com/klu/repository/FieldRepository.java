package com.klu.repository;

import com.klu.entity.Field;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FieldRepository extends JpaRepository<Field, Long> {

    List<Field> findByUserPhone(String userPhone);

    Optional<Field> findByFieldIdAndUserPhone(
            Long fieldId,
            String userPhone
    );
}