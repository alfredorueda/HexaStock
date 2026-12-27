package io.github.alfredorueda.hexastock;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Main Spring Boot application class for the HexaStock financial portfolio management system.
 *
 * <p>It stays in the root package so that component scanning, JPA entity scanning and
 * Spring Data repository scanning cover every feature ({@code portfolio},
 * {@code marketdata}) and the {@code shared} and {@code configuration} packages. Inside each
 * feature the code is organised in layers, as in the Internet
 * Applications Laboratory course (IAL in English, LAI in Catalan): {@code web}, {@code application},
 * {@code domain} and {@code persistence}. Spring finds and wires the controllers,
 * services and repositories by their annotations.</p>
 *
 * @see org.springframework.boot.autoconfigure.SpringBootApplication
 */
@SpringBootApplication(scanBasePackages = "io.github.alfredorueda.hexastock")
public class HexaStockApplication {

    public static void main(String[] args) {
        SpringApplication.run(HexaStockApplication.class, args);
    }
}
