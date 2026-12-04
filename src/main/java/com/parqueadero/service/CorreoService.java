package com.parqueadero.service;

import jakarta.mail.*;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeBodyPart;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;

import java.util.Properties;

public class CorreoService {

    private final String remitente;    // ej: servercms0@gmail.com
    private final String appPassword;  // App Password de Gmail (16 chars)

    public CorreoService(String remitente, String appPassword) {
        this.remitente = remitente;
        this.appPassword = appPassword;
    }

    private Session crearSesion() {
        Properties props = new Properties();
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true"); // TLS
        props.put("mail.smtp.host", "smtp.gmail.com");
        props.put("mail.smtp.port", "587");

        return Session.getInstance(props, new Authenticator() {
            @Override protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(remitente, appPassword);
            }
        });
    }

    public void enviarTextoPlano(String destino, String asunto, String mensaje) throws MessagingException {
        Session session = crearSesion();
        MimeMessage msg = new MimeMessage(session);
        msg.setFrom(new InternetAddress(remitente));
        msg.setRecipients(Message.RecipientType.TO, InternetAddress.parse(destino));
        msg.setSubject(asunto);
        msg.setText(mensaje, "UTF-8");
        Transport.send(msg);
    }

    public void enviarHtml(String destino, String asunto, String html) throws MessagingException {
        Session session = crearSesion();
        MimeMessage msg = new MimeMessage(session);
        msg.setFrom(new InternetAddress(remitente));
        msg.setRecipients(Message.RecipientType.TO, InternetAddress.parse(destino));
        msg.setSubject(asunto);

        MimeBodyPart body = new MimeBodyPart();
        body.setContent(html, "text/html; charset=UTF-8");

        MimeMultipart mp = new MimeMultipart();
        mp.addBodyPart(body);
        msg.setContent(mp);

        Transport.send(msg);
    }

    public void enviarConAdjunto(String destino, String asunto, String html, java.io.File archivo) throws MessagingException {
        Session session = crearSesion();
        MimeMessage msg = new MimeMessage(session);
        msg.setFrom(new InternetAddress(remitente));
        msg.setRecipients(Message.RecipientType.TO, InternetAddress.parse(destino));
        msg.setSubject(asunto);

        MimeBodyPart bodyHtml = new MimeBodyPart();
        bodyHtml.setContent(html, "text/html; charset=UTF-8");

        MimeBodyPart adjunto = new MimeBodyPart();
        try { adjunto.attachFile(archivo); }
        catch (Exception e) { throw new MessagingException("No se pudo adjuntar archivo.", e); }

        MimeMultipart mp = new MimeMultipart();
        mp.addBodyPart(bodyHtml);
        mp.addBodyPart(adjunto);
        msg.setContent(mp);

        Transport.send(msg);
    }

    /** Enviar HTML con imagen inline (Content-ID) y además adjunta el mismo archivo por respaldo. */
    public void enviarHtmlConImagenInlineYAdjunto(String destino, String asunto, String htmlConCid,
                                                  java.io.File imagen, String contentId) throws MessagingException {
        Session session = crearSesion();
        MimeMessage msg = new MimeMessage(session);
        msg.setFrom(new InternetAddress(remitente));
        msg.setRecipients(Message.RecipientType.TO, InternetAddress.parse(destino));
        msg.setSubject(asunto);

        // Parte HTML
        MimeBodyPart htmlPart = new MimeBodyPart();
        htmlPart.setContent(htmlConCid, "text/html; charset=UTF-8");

        // Imagen inline (related)
        MimeBodyPart imgInline = new MimeBodyPart();
        try { imgInline.attachFile(imagen); }
        catch (Exception e) { throw new MessagingException("No se pudo adjuntar la imagen inline.", e); }
        imgInline.setHeader("Content-ID", "<" + contentId + ">");
        imgInline.setDisposition(MimeBodyPart.INLINE);

        MimeMultipart related = new MimeMultipart("related");
        related.addBodyPart(htmlPart);
        related.addBodyPart(imgInline);

        // Adjuntar el mismo archivo además (mixed)
        MimeBodyPart relatedWrapper = new MimeBodyPart();
        relatedWrapper.setContent(related);

        MimeBodyPart adjunto = new MimeBodyPart();
        try { adjunto.attachFile(imagen); }
        catch (Exception e) { throw new MessagingException("No se pudo adjuntar el archivo.", e); }

        MimeMultipart mixed = new MimeMultipart("mixed");
        mixed.addBodyPart(relatedWrapper);
        mixed.addBodyPart(adjunto);

        msg.setContent(mixed);
        Transport.send(msg);
    }
}
