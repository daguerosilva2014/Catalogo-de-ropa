package com.catalogoropa;

import com.catalogoropa.seguridad.CrearAdministradorComando;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
// Permite ejecutar métodos @Async en segundo plano (envío del enlace de recuperación).
@EnableAsync
public class CatalogoRopaApplication {
    public static void main(String[] args) {
        if (args.length > 0 && args[0].equals(CrearAdministradorComando.NOMBRE)) {
            System.exit(CrearAdministradorComando.ejecutar(args));
        }
        SpringApplication.run(CatalogoRopaApplication.class, args);
    }
}
