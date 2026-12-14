package com.catalogoropa.catalogo;

/** Falta configurar el número de WhatsApp del negocio (app.whatsapp.numero). */
class WhatsappNoConfiguradoException extends RuntimeException {

    WhatsappNoConfiguradoException() {
        super("No está configurado el número de WhatsApp del negocio");
    }
}
