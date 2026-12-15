package com.catalogoropa.seguridad;

import java.io.IOException;
import java.net.CookieManager;
import java.net.HttpCookie;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.springframework.boot.test.web.server.LocalServerPort;

/**
 * Base de las pruebas que necesitan un servidor Tomcat real: la IP del cliente detrás de un proxy la resuelve una
 * válvula de Tomcat, que MockMvc no ejecuta. Los pedidos salen desde 127.0.0.1, como si fuera el proxy.
 */
abstract class PedidosHttpReales {

    @LocalServerPort
    private int puerto;

    private final CookieManager cookies = new CookieManager();
    private final HttpClient cliente = HttpClient.newBuilder().cookieHandler(cookies).build();

    /** Pide la recuperación de contraseña declarando, con X-Forwarded-For, la IP del cliente original. */
    int solicitarRecuperacion(String correo, String ipDeclarada) throws IOException, InterruptedException {
        HttpRequest pedido = HttpRequest.newBuilder(uri("/api/acceso/recuperacion"))
                .header("Content-Type", "application/json")
                .header("X-XSRF-TOKEN", tokenCsrf())
                .header("X-Forwarded-For", ipDeclarada)
                .POST(HttpRequest.BodyPublishers.ofString("{\"correo\":\"" + correo + "\"}"))
                .build();
        return cliente.send(pedido, HttpResponse.BodyHandlers.discarding()).statusCode();
    }

    // Consultar la sesión genera la cookie XSRF-TOKEN; el pedido la devuelve en el header, como hace React.
    private String tokenCsrf() throws IOException, InterruptedException {
        cliente.send(HttpRequest.newBuilder(uri("/api/acceso/sesion")).GET().build(),
                HttpResponse.BodyHandlers.discarding());
        return cookies.getCookieStore().getCookies().stream()
                .filter(c -> c.getName().equals("XSRF-TOKEN"))
                .map(HttpCookie::getValue)
                .findFirst()
                .orElseThrow();
    }

    private URI uri(String ruta) {
        return URI.create("http://localhost:" + puerto + ruta);
    }
}
