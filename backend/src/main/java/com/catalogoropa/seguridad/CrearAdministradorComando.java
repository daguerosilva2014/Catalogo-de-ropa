package com.catalogoropa.seguridad;

import com.catalogoropa.CatalogoRopaApplication;
import java.io.Console;
import java.util.Arrays;
import org.springframework.boot.Banner;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

/**
 * Modo de ejecución del backend para crear la cuenta inicial: {@code java -jar <jar> crear-admin}.
 * Pide los datos por consola, sin mostrar la contraseña, y termina sin levantar el servidor web.
 */
public final class CrearAdministradorComando {

    public static final String NOMBRE = "crear-admin";

    private CrearAdministradorComando() {
    }

    /** Devuelve el código de salida del proceso: 0 si creó la cuenta, 1 si no. */
    public static int ejecutar(String[] args) {
        Console consola = System.console();
        if (consola == null) {
            System.err.println("Este comando necesita una terminal interactiva. "
                    + "Ejecutalo con: java -jar target/<jar> " + NOMBRE);
            return 1;
        }

        String correo = consola.readLine("Correo del administrador: ");
        char[] contrasena = consola.readPassword("Contraseña: ");
        char[] confirmacion = consola.readPassword("Repetí la contraseña: ");
        try {
            if (contrasena == null || !Arrays.equals(contrasena, confirmacion)) {
                consola.printf("No se pudo crear la cuenta: las contraseñas no coinciden.%n");
                return 1;
            }
            try (ConfigurableApplicationContext contexto = iniciarSinServidorWeb(args)) {
                Administrador creado = contexto.getBean(AltaAdministrador.class).crear(correo, new String(contrasena));
                consola.printf("Cuenta de administrador creada para %s.%n", creado.getCorreo());
                return 0;
            } catch (AltaAdministradorRechazadaException e) {
                consola.printf("No se pudo crear la cuenta:%n");
                e.getMotivos().forEach(motivo -> consola.printf("- %s%n", motivo));
                return 1;
            } catch (RuntimeException e) {
                // No se muestra el detalle: podría incluir datos de la operación. La causa típica es la base de datos.
                consola.printf("No se pudo crear la cuenta por un error inesperado (%s). "
                        + "Comprobá que la base de datos esté disponible.%n", e.getClass().getSimpleName());
                return 1;
            }
        } finally {
            // Borra la contraseña de memoria apenas deja de usarse.
            if (contrasena != null) Arrays.fill(contrasena, '\0');
            if (confirmacion != null) Arrays.fill(confirmacion, '\0');
        }
    }

    private static ConfigurableApplicationContext iniciarSinServidorWeb(String[] args) {
        return new SpringApplicationBuilder(CatalogoRopaApplication.class)
                .web(WebApplicationType.NONE)
                .bannerMode(Banner.Mode.OFF)
                .properties("logging.level.root=WARN")
                .run(args);
    }
}
