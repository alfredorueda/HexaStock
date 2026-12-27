package io.github.alfredorueda.hexastock;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Main Spring Boot application class for the HexaStock financial portfolio management system.
 *
 * <p>It stays in the root package so that component scanning, JPA entity scanning and
 * Spring Data repository scanning cover every feature ({@code portfolio},
 * {@code marketdata}, {@code identity}) and the {@code shared} and {@code bootstrap} packages. The
 * explicit wiring of the application services lives in
 * {@link io.github.alfredorueda.hexastock.bootstrap.SpringAppConfig}.</p>
 *
 * @see org.springframework.boot.autoconfigure.SpringBootApplication
 */
@SpringBootApplication(scanBasePackages = "io.github.alfredorueda.hexastock")
public class HexaStockApplication {

    public static void main(String[] args) {
        SpringApplication.run(HexaStockApplication.class, args);
    }
}
