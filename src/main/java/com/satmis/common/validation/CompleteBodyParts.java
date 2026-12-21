package com.satmis.common.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

// A missing panel would be ambiguous (original or unknown?), so it is all panels or none
@Target({ElementType.FIELD, ElementType.METHOD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = CompleteBodyPartsValidator.class)
public @interface CompleteBodyParts {

    String message() default "Parça bilgisi verilecekse tüm parçaların durumu girilmelidir";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
