package com.parqueadero.service;

/**
 * Servicio sencillo (en memoria) para manejar la configuración
 * del contenido del ticket: mensajes de pie, mensaje legal y
 * banderas para mostrar logo y QR.
 *
 * Más adelante, si quieres persistencia en base de datos, solo
 * tendrías que hacer que estos getters/setters lean y guarden
 * en una tabla de configuración.
 */
public class TicketConfigService {

    private static TicketConfigService instancia;

    // Valores por defecto
    private String mensajePie = "Gracias por usar Server CMS – conserve este ticket.";
    private String mensajeLegal = "El parqueadero no se hace responsable por objetos dejados dentro del vehículo.";
    private boolean mostrarLogo = true;
    private boolean mostrarQr = true;

    private TicketConfigService() {
    }

    public static TicketConfigService getInstancia() {
        if (instancia == null) {
            instancia = new TicketConfigService();
        }
        return instancia;
    }

    public String getMensajePie() {
        return mensajePie;
    }

    public void setMensajePie(String mensajePie) {
        this.mensajePie = mensajePie != null ? mensajePie : "";
    }

    public String getMensajeLegal() {
        return mensajeLegal;
    }

    public void setMensajeLegal(String mensajeLegal) {
        this.mensajeLegal = mensajeLegal != null ? mensajeLegal : "";
    }

    public boolean isMostrarLogo() {
        return mostrarLogo;
    }

    public void setMostrarLogo(boolean mostrarLogo) {
        this.mostrarLogo = mostrarLogo;
    }

    public boolean isMostrarQr() {
        return mostrarQr;
    }

    public void setMostrarQr(boolean mostrarQr) {
        this.mostrarQr = mostrarQr;
    }
}
