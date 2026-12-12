package dev.reqcover.api;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ForRequirementJavaTest {
    @ForRequirement("#short-form")
    void annotatedWithShortForm() {
    }

    @Test
    void javaCanWriteTheRequirementIdWithoutNamingTheAttribute() throws NoSuchMethodException {
        ForRequirement annotation = ForRequirementJavaTest.class
                .getDeclaredMethod("annotatedWithShortForm")
                .getAnnotation(ForRequirement.class);

        assertEquals("#short-form", annotation.value());
    }
}
