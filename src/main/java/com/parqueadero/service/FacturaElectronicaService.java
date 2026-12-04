package com.parqueadero.service;

import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfWriter;
import com.parqueadero.model.Ticket;
import com.parqueadero.model.Cupo;
import com.parqueadero.model.UsuarioVehiculo;
import com.parqueadero.model.Empleado;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.time.format.DateTimeFormatter;

/**
 * Servicio para generar facturas electrónicas en formato PDF
 */
public class FacturaElectronicaService {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter DATE_ONLY_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    /**
     * Genera un PDF de factura electrónica para un ticket de salida
     */
    public File generarFacturaSalida(Ticket ticket, Empleado empleado, Cupo cupo) throws IOException, DocumentException {
        File tempFile = Files.createTempFile("factura_salida_", ".pdf").toFile();
        tempFile.deleteOnExit();

        try (FileOutputStream fos = new FileOutputStream(tempFile)) {
            Document document = new Document(PageSize.A4);
            PdfWriter.getInstance(document, fos);
            document.open();

            // Título
            Font titleFont = new Font(Font.HELVETICA, 18, Font.BOLD);
            Paragraph title = new Paragraph("FACTURA ELECTRÓNICA DE SALIDA", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingAfter(20);
            document.add(title);

            // Información del parqueadero
            Font headerFont = new Font(Font.HELVETICA, 12, Font.BOLD);
            Paragraph parqueadero = new Paragraph("Parqueadero: " + empleado.getParqueadero(), headerFont);
            parqueadero.setSpacingAfter(10);
            document.add(parqueadero);

            // Línea separadora
            document.add(new Paragraph("_________________________________________________"));
            document.add(new Paragraph(" "));

            // Información del ticket
            Font normalFont = new Font(Font.HELVETICA, 11, Font.NORMAL);
            Font boldFont = new Font(Font.HELVETICA, 11, Font.BOLD);

            document.add(new Paragraph("Código Ticket: " + ticket.getCodigoTicket(), normalFont));
            document.add(new Paragraph("Placa: " + ticket.getPlaca(), normalFont));

            if (ticket.getFechaEntrada() != null) {
                document.add(new Paragraph("Fecha Entrada: " + ticket.getFechaEntrada().format(DATE_FORMATTER), normalFont));
            }
            if (ticket.getFechaSalida() != null) {
                document.add(new Paragraph("Fecha Salida: " + ticket.getFechaSalida().format(DATE_FORMATTER), normalFont));
            }

            if (cupo != null) {
                document.add(new Paragraph("Cupo: " + cupo.getCodigo(), normalFont));
            }

            long minutos = ticket.getMinutosEstacionado();
            long horas = minutos / 60;
            long minutosRestantes = minutos % 60;
            document.add(new Paragraph(String.format("Tiempo Estacionado: %d horas y %d minutos", horas, minutosRestantes), normalFont));
            document.add(new Paragraph(" "));

            // Detalle del pago
            document.add(new Paragraph("DETALLE DEL PAGO", boldFont));
            document.add(new Paragraph("_________________________________________________"));

            double montoAPagar = ticket.getMontoPagar();
            double valorPagado = ticket.getValorPagado();
            double cambio = valorPagado - montoAPagar;

            document.add(new Paragraph("Monto a Pagar: $" + String.format("%.2f", montoAPagar), normalFont));
            document.add(new Paragraph("Valor Pagado: $" + String.format("%.2f", valorPagado), normalFont));
            document.add(new Paragraph("Cambio: $" + String.format("%.2f", cambio), normalFont));
            document.add(new Paragraph(" "));

            // Pie de página
            document.add(new Paragraph("_________________________________________________"));
            Paragraph gracias = new Paragraph("¡Gracias por su visita!", normalFont);
            gracias.setAlignment(Element.ALIGN_CENTER);
            gracias.setSpacingBefore(20);
            document.add(gracias);

            document.close();
        }

        return tempFile;
    }

    /**
     * Genera un PDF de factura electrónica para una mensualidad
     */
    public File generarFacturaMensualidad(
            String placa,
            UsuarioVehiculo.TipoVehiculo tipo,
            Cupo cupo,
            java.time.LocalDate inicio,
            java.time.LocalDate fin,
            double precioMensual,
            double valorPagado,
            double cambio,
            Empleado empleado) throws IOException, DocumentException {

        File tempFile = Files.createTempFile("factura_mensualidad_", ".pdf").toFile();
        tempFile.deleteOnExit();

        try (FileOutputStream fos = new FileOutputStream(tempFile)) {
            Document document = new Document(PageSize.A4);
            PdfWriter.getInstance(document, fos);
            document.open();

            // Título
            Font titleFont = new Font(Font.HELVETICA, 18, Font.BOLD);
            Paragraph title = new Paragraph("FACTURA ELECTRÓNICA DE MENSUALIDAD", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingAfter(20);
            document.add(title);

            // Información del parqueadero
            Font headerFont = new Font(Font.HELVETICA, 12, Font.BOLD);
            Paragraph parqueadero = new Paragraph("Parqueadero: " + empleado.getParqueadero(), headerFont);
            parqueadero.setSpacingAfter(10);
            document.add(parqueadero);

            // Línea separadora
            document.add(new Paragraph("_________________________________________________"));
            document.add(new Paragraph(" "));

            // Información de la mensualidad
            Font normalFont = new Font(Font.HELVETICA, 11, Font.NORMAL);
            Font boldFont = new Font(Font.HELVETICA, 11, Font.BOLD);

            document.add(new Paragraph("Placa: " + placa, normalFont));
            document.add(new Paragraph("Tipo Vehículo: " + tipo.toString(), normalFont));

            if (cupo != null) {
                document.add(new Paragraph("Cupo Asignado: " + cupo.getCodigo(), normalFont));
            }

            if (inicio != null) {
                document.add(new Paragraph("Fecha Inicio: " + inicio.format(DATE_ONLY_FORMATTER), normalFont));
            }
            if (fin != null) {
                document.add(new Paragraph("Fecha Fin: " + fin.format(DATE_ONLY_FORMATTER), normalFont));
            }
            document.add(new Paragraph(" "));

            // Detalle del pago
            document.add(new Paragraph("DETALLE DEL PAGO", boldFont));
            document.add(new Paragraph("_________________________________________________"));

            document.add(new Paragraph("Precio Mensual: $" + String.format("%.2f", precioMensual), normalFont));
            document.add(new Paragraph("Valor Pagado: $" + String.format("%.2f", valorPagado), normalFont));
            document.add(new Paragraph("Cambio Devuelto: $" + String.format("%.2f", cambio), normalFont));
            document.add(new Paragraph(" "));

            // Pie de página
            document.add(new Paragraph("_________________________________________________"));
            Paragraph gracias = new Paragraph("¡Gracias por preferirnos!", normalFont);
            gracias.setAlignment(Element.ALIGN_CENTER);
            gracias.setSpacingBefore(20);
            document.add(gracias);

            document.close();
        }

        return tempFile;
    }
}

