package io.github.alfredorueda.hexastock.bootstrap;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

/**
 * The {@code jpa} and {@code mongodb} profiles switch off the other database by
 * listing auto-configuration classes in {@code spring.autoconfigure.exclude}.
 *
 * <p>Spring Boot silently ignores a name that does not exist, so a typo or a
 * class renamed in a new Spring Boot version would quietly start the wrong
 * database. This test fails instead.</p>
 */
@Tag("fast")
@DisplayName("Profile auto-configuration exclusions")
class AutoConfigurationExclusionsTest {

    @ParameterizedTest(name = "{0} excludes classes that exist")
    @ValueSource(strings = {"application-jpa.properties", "application-mongodb.properties"})
    void excludedAutoConfigurationsExist(String file) throws IOException {
        List<String> excluded = excludedClasses(file);

        assertThat(excluded).isNotEmpty();
        for (String className : excluded) {
            assertThatCode(() -> Class.forName(className, false, getClass().getClassLoader()))
                    .as("%s in %s", className, file)
                    .doesNotThrowAnyException();
        }
    }

    private static List<String> excludedClasses(String file) throws IOException {
        Properties properties = new Properties();
        try (InputStream in = AutoConfigurationExclusionsTest.class.getClassLoader().getResourceAsStream(file)) {
            assertThat(in).as(file).isNotNull();
            properties.load(in);
        }
        return Arrays.stream(properties.getProperty("spring.autoconfigure.exclude", "").split(","))
                .map(String::trim)
                .filter(name -> !name.isEmpty())
                .toList();
    }
}
