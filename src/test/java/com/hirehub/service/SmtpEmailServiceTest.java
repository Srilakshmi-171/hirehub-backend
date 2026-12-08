package com.hirehub.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Locale;
import java.util.Properties;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import jakarta.mail.Address;
import jakarta.mail.BodyPart;
import jakarta.mail.Multipart;
import jakarta.mail.Session;
import jakarta.mail.internet.ContentType;
import jakarta.mail.internet.MimeMessage;

@ExtendWith(MockitoExtension.class)
class SmtpEmailServiceTest {

    @Mock
    private JavaMailSender mailSender;

    @InjectMocks
    private SmtpEmailService smtpEmailService;

    private static final String FROM_EMAIL =
            "noreply@hirehub.com";

    private static final String TO_EMAIL =
            "candidate@example.com";

    private static final String SUBJECT =
            "Application Confirmation";

    private static final String HTML_BODY =
            "<html><body><h1>Welcome to HireHub</h1></body></html>";

    @BeforeEach
    void setUp() {

        ReflectionTestUtils.setField(
                smtpEmailService,
                "fromEmail",
                FROM_EMAIL
        );
    }

    private MimeMessage createMimeMessage() {

        return new MimeMessage(
                Session.getInstance(new Properties())
        );
    }

    @Test
    void sendHtmlEmail_shouldSendEmailSuccessfully()
            throws Exception {

        MimeMessage message = createMimeMessage();

        when(mailSender.createMimeMessage())
                .thenReturn(message);

        smtpEmailService.sendHtmlEmail(
                TO_EMAIL,
                SUBJECT,
                HTML_BODY
        );

        verify(mailSender).createMimeMessage();
        verify(mailSender).send(message);

        assertEquals(
                FROM_EMAIL,
                message.getFrom()[0].toString()
        );

        assertEquals(
                TO_EMAIL,
                message.getAllRecipients()[0].toString()
        );

        assertEquals(
                SUBJECT,
                message.getSubject()
        );
    }

    @Test
    void sendHtmlEmail_shouldConfigureHtmlContentAndUtf8Encoding()
            throws Exception {

        MimeMessage message = createMimeMessage();

        when(mailSender.createMimeMessage())
                .thenReturn(message);

        smtpEmailService.sendHtmlEmail(
                TO_EMAIL,
                SUBJECT,
                HTML_BODY
        );

        // Finalize MIME headers before inspecting the message.
        message.saveChanges();

        // Root MIME structure.
        Object content = message.getContent();

        assertInstanceOf(Multipart.class, content);

        Multipart rootMultipart = (Multipart) content;

        assertTrue(rootMultipart.getCount() > 0);

        // First level: multipart/related.
        BodyPart outerPart = rootMultipart.getBodyPart(0);

        assertInstanceOf(
                Multipart.class,
                outerPart.getContent()
        );

        Multipart nestedMultipart =
                (Multipart) outerPart.getContent();

        assertTrue(nestedMultipart.getCount() > 0);

        // Inner level: HTML body.
        BodyPart htmlPart = nestedMultipart.getBodyPart(0);

        ContentType contentType =
                new ContentType(htmlPart.getContentType());

        assertEquals(
                "text/html",
                contentType.getBaseType().toLowerCase(Locale.ROOT)
        );

        String charset = contentType.getParameter("charset");

        assertNotNull(charset);

        assertTrue(
                "UTF-8".equalsIgnoreCase(charset),
                "Expected UTF-8 charset but got: " + charset
        );

        assertEquals(
                HTML_BODY,
                htmlPart.getContent()
        );
    }

    @Test
    void sendHtmlEmail_shouldHandleMessagingException()
            throws Exception {

        MimeMessage message = mock(MimeMessage.class);

        jakarta.mail.MessagingException messagingException =
                new jakarta.mail.MessagingException(
                        "Unable to configure email message"
                );

        doThrow(messagingException)
                .when(message)
                .setFrom(any(Address.class));

        when(mailSender.createMimeMessage())
                .thenReturn(message);

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> smtpEmailService.sendHtmlEmail(
                        TO_EMAIL,
                        SUBJECT,
                        HTML_BODY
                )
        );

        assertEquals(
                "Failed to send email",
                exception.getMessage()
        );

        assertSame(
                messagingException,
                exception.getCause()
        );

        verify(mailSender, never())
                .send(any(MimeMessage.class));
    }

    @Test
    void sendHtmlEmail_shouldHandleMailException() {

        MimeMessage message = createMimeMessage();

        MailSendException mailException =
                new MailSendException("SMTP server unavailable");

        when(mailSender.createMimeMessage())
                .thenReturn(message);

        doThrow(mailException)
                .when(mailSender)
                .send(message);

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> smtpEmailService.sendHtmlEmail(
                        TO_EMAIL,
                        SUBJECT,
                        HTML_BODY
                )
        );

        assertEquals(
                "Failed to send email",
                exception.getMessage()
        );

        assertSame(
                mailException,
                exception.getCause()
        );

        verify(mailSender).send(message);
    }
}