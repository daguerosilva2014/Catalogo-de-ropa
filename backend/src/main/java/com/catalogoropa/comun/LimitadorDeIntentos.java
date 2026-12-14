package com.catalogoropa.comun;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Cuenta fallos por clave (un correo, una IP) en una ventana deslizante: una clave queda bloqueada
 * mientras tenga {@code maximo} fallos dentro de la última {@code ventana}.
 *
 * <p>Guarda el estado en memoria: se pierde al reiniciar y supone una sola instancia del backend (ADR 0001).
 */
public class LimitadorDeIntentos {

    // Por encima de esta cantidad de claves se borran las vencidas, para que la memoria no crezca sin límite.
    static final int CLAVES_ANTES_DE_LIMPIAR = 10_000;

    private final int maximo;
    private final Duration ventana;
    private final Clock clock;
    // Para cada clave, el momento de sus últimos fallos (como mucho "maximo"), del más antiguo al más reciente.
    private final ConcurrentHashMap<String, Deque<Instant>> fallos = new ConcurrentHashMap<>();

    public LimitadorDeIntentos(int maximo, Duration ventana, Clock clock) {
        this.maximo = maximo;
        this.ventana = ventana;
        this.clock = clock;
    }

    /** Devuelve cuánto falta para que la clave pueda volver a intentar, o cero si no está bloqueada. */
    public Duration tiempoDeEspera(String clave) {
        Instant ahora = clock.instant();
        Duration[] espera = {Duration.ZERO};
        // compute* ejecuta la función de forma atómica para esa clave, aunque lleguen solicitudes simultáneas.
        fallos.computeIfPresent(clave, (k, momentos) -> {
            descartarVencidos(momentos, ahora);
            if (momentos.size() >= maximo) {
                espera[0] = Duration.between(ahora, momentos.peekFirst().plus(ventana));
            }
            return momentos.isEmpty() ? null : momentos;
        });
        return espera[0];
    }

    public void registrarFallo(String clave) {
        if (fallos.size() > CLAVES_ANTES_DE_LIMPIAR) {
            limpiarVencidos();
        }
        Instant ahora = clock.instant();
        fallos.compute(clave, (k, existentes) -> {
            Deque<Instant> momentos = existentes == null ? new ArrayDeque<>() : existentes;
            descartarVencidos(momentos, ahora);
            momentos.addLast(ahora);
            // Solo importan los últimos "maximo" fallos: el más antiguo de ellos define cuándo se desbloquea.
            while (momentos.size() > maximo) {
                momentos.removeFirst();
            }
            return momentos;
        });
    }

    public void reiniciar(String clave) {
        fallos.remove(clave);
    }

    /** Borra todos los registros; lo usan las pruebas para empezar sin límites. */
    public void vaciar() {
        fallos.clear();
    }

    int clavesRegistradas() {
        return fallos.size();
    }

    private void limpiarVencidos() {
        Instant ahora = clock.instant();
        for (String clave : fallos.keySet()) {
            fallos.computeIfPresent(clave, (k, momentos) -> {
                descartarVencidos(momentos, ahora);
                return momentos.isEmpty() ? null : momentos;
            });
        }
    }

    private void descartarVencidos(Deque<Instant> momentos, Instant ahora) {
        Instant limite = ahora.minus(ventana);
        while (!momentos.isEmpty() && !momentos.peekFirst().isAfter(limite)) {
            momentos.removeFirst();
        }
    }
}
