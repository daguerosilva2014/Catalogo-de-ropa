package com.catalogoropa.catalogo;

import java.nio.file.Path;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Publica la carpeta de {@link AlmacenamientoLocal} en /imagenes/**. Spring sirve los archivos con su tipo
 * de contenido y rechaza las rutas que intentan salir de la carpeta (por ejemplo, con "../").
 */
@Configuration
class ConfiguracionImagenesLocales implements WebMvcConfigurer {

    private final Path directorio;

    ConfiguracionImagenesLocales(@Value("${app.imagenes.directorio}") Path directorio) {
        this.directorio = directorio;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registro) {
        String ubicacion = directorio.toAbsolutePath().toUri().toString();
        // La ubicación debe terminar en "/" para que Spring la trate como carpeta.
        if (!ubicacion.endsWith("/")) {
            ubicacion += "/";
        }
        registro.addResourceHandler("/imagenes/**").addResourceLocations(ubicacion);
    }
}
