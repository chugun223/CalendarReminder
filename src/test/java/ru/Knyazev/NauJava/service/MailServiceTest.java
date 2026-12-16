package ru.Knyazev.NauJava.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import ru.Knyazev.NauJava.entity.Event;
import ru.Knyazev.NauJava.entity.Reminder;
import ru.Knyazev.NauJava.entity.User;
import ru.Knyazev.NauJava.repository.ReminderRepository;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MailServiceTest {
    @Mock
    private JavaMailSender mailSender;

    @Mock
    private ReminderRepository reminderRepository;

    private MailService mailService;

    @BeforeEach
    void setUp() {
        mailService = new MailService(mailSender, reminderRepository, "noreply@test.local");
    }

    @Test
    void sendsEmailAndMarksReminder() {
        Reminder reminder = createReminder(false);
        when(reminderRepository.findById(1L)).thenReturn(Optional.of(reminder));

        mailService.sendReminderEmail(1L);

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());

        SimpleMailMessage message = captor.getValue();
        assertEquals("noreply@test.local", message.getFrom());
        assertArrayEquals(new String[]{"ivanov@example.com"}, message.getTo());
        assertEquals("Напоминание: Встреча с командой", message.getSubject());
        assertTrue(message.getText().contains("Пора на встречу"));
        assertTrue(message.getText().contains("Встреча с командой"));

        assertTrue(reminder.isEmailSent());
        verify(reminderRepository).save(reminder);
    }

    @Test
    void doesNotSendAlreadySentReminder() {
        Reminder reminder = createReminder(true);
        when(reminderRepository.findById(1L)).thenReturn(Optional.of(reminder));

        mailService.sendReminderEmail(1L);

        verifyNoInteractions(mailSender);
        verify(reminderRepository, never()).save(any(Reminder.class));
    }

    @Test
    void doesNothingWhenReminderNotFound() {
        when(reminderRepository.findById(999L)).thenReturn(Optional.empty());

        mailService.sendReminderEmail(999L);

        verifyNoInteractions(mailSender);
        verify(reminderRepository, never()).save(any(Reminder.class));
    }

    @Test
    void doesNotMarkReminderWhenMailFails() {
        Reminder reminder = createReminder(false);
        when(reminderRepository.findById(1L)).thenReturn(Optional.of(reminder));
        doThrow(new MailSendException("smtp down"))
                .when(mailSender).send(any(SimpleMailMessage.class));

        mailService.sendReminderEmail(1L);

        assertFalse(reminder.isEmailSent());
        verify(reminderRepository, never()).save(any(Reminder.class));
    }

    private Reminder createReminder(boolean emailSent) {
        User user = User.builder()
                .username("ivanov")
                .email("ivanov@example.com")
                .build();

        Event event = Event.builder()
                .title("Встреча с командой")
                .user(user)
                .eventDateTime(LocalDateTime.of(2026, 12, 15, 10, 0))
                .build();

        Reminder reminder = Reminder.builder()
                .id(1L)
                .event(event)
                .remindAt(LocalDateTime.of(2026, 12, 15, 9, 30))
                .message("Пора на встречу")
                .build();

        reminder.setEmailSent(emailSent);
        return reminder;
    }
}
