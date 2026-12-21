package com.satmis.common.validation;

import com.satmis.enums.BodyPart;
import com.satmis.enums.BodyPartCondition;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.Map;

public class CompleteBodyPartsValidator
        implements ConstraintValidator<CompleteBodyParts, Map<BodyPart, BodyPartCondition>> {

    @Override
    public boolean isValid(Map<BodyPart, BodyPartCondition> bodyParts, ConstraintValidatorContext context) {
        if (bodyParts == null) {
            return true;
        }
        // Keys are enum values, so the size alone proves every panel is present
        return bodyParts.size() == BodyPart.values().length && !bodyParts.containsValue(null);
    }
}
