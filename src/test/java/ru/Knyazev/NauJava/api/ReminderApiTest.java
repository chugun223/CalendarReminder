package ru.Knyazev.NauJava.api;

import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.Knyazev.NauJava.entity.Reminder;

import java.time.LocalDateTime;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReminderApiTest extends ApiTestBase {
    private String sessionId;
    private long eventId;

    @BeforeEach
    void setUpUserAndEvent() {
        String username = uniqueUsername("reminder");
        registerUser(username);
        sessionId = login(username);
        eventId = createEvent(sessionId, "Event for reminders", LocalDateTime.of(2026, 12, 20, 10, 0));
    }

    @Test
    void reminderCrudWorks() {
        Response earlierResponse = given()
                .cookie("JSESSIONID", sessionId)
                .contentType(ContentType.JSON)
                .body(reminderJson(LocalDateTime.of(2026, 12, 20, 8, 30), "Earlier reminder"))
        .when()
                .post("/api/events/{eventId}/reminders", eventId);

        earlierResponse.then()
                .statusCode(201)
                .body("message", equalTo("Earlier reminder"))
                .body("emailSent", equalTo(false))
                .body("browserNotified", equalTo(false));
        assertEquals(eventId, earlierResponse.jsonPath().getLong("eventId"));

        Response laterResponse = given()
                .cookie("JSESSIONID", sessionId)
                .contentType(ContentType.JSON)
                .body(reminderJson(LocalDateTime.of(2026, 12, 20, 9, 30), "Later reminder"))
        .when()
                .post("/api/events/{eventId}/reminders", eventId);

        laterResponse.then().statusCode(201);
        long reminderId = laterResponse.jsonPath().getLong("id");

        given()
                .cookie("JSESSIONID", sessionId)
        .when()
                .get("/api/events/{eventId}/reminders", eventId)
        .then()
                .statusCode(200)
                .body("message[0]", equalTo("Earlier reminder"))
                .body("message[1]", equalTo("Later reminder"));

        LocalDateTime updatedRemindAt = LocalDateTime.of(2026, 12, 20, 9, 45);

        given()
                .cookie("JSESSIONID", sessionId)
                .contentType(ContentType.JSON)
                .body(reminderJson(updatedRemindAt, "Updated reminder"))
        .when()
                .put("/api/events/{eventId}/reminders/{reminderId}", eventId, reminderId)
        .then()
                .statusCode(200)
                .body("message", equalTo("Updated reminder"));

        given()
                .cookie("JSESSIONID", sessionId)
        .when()
                .delete("/api/events/{eventId}/reminders/{reminderId}", eventId, reminderId)
        .then()
                .statusCode(204);

        assertTrue(reminderRepository.findById(reminderId).isEmpty());
    }

    @Test
    void updateReminderResetsNotificationFlags() {
        long reminderId = createReminder(sessionId, eventId,
                LocalDateTime.of(2026, 12, 20, 9, 30), "Initial reminder");

        Reminder reminder = reminderRepository.findById(reminderId).orElseThrow();
        reminder.setEmailSent(true);
        reminder.setBrowserNotified(true);
        reminderRepository.save(reminder);

        given()
                .cookie("JSESSIONID", sessionId)
                .contentType(ContentType.JSON)
                .body(reminderJson(LocalDateTime.of(2026, 12, 20, 9, 0), "Updated reminder"))
        .when()
                .put("/api/events/{eventId}/reminders/{reminderId}", eventId, reminderId)
        .then()
                .statusCode(200)
                .body("message", equalTo("Updated reminder"))
                .body("emailSent", equalTo(false))
                .body("browserNotified", equalTo(false));

        Reminder updated = reminderRepository.findById(reminderId).orElseThrow();
        assertFalse(updated.isEmailSent());
        assertFalse(updated.isBrowserNotified());
    }

    @Test
    void deletingEventCascadesReminders() {
        long reminderId = createReminder(sessionId, eventId,
                LocalDateTime.of(2026, 12, 20, 9, 30), "Reminder to delete");

        given()
                .cookie("JSESSIONID", sessionId)
        .when()
                .delete("/api/events/{id}", eventId)
        .then()
                .statusCode(204);

        assertTrue(reminderRepository.findById(reminderId).isEmpty());
    }

    @Test
    void invalidReminderDataReturns400() {
        given()
                .cookie("JSESSIONID", sessionId)
                .contentType(ContentType.JSON)
                .body("""
                        {
                          "remindAt": null,
                          "message": ""
                        }
                        """)
        .when()
                .post("/api/events/{eventId}/reminders", eventId)
        .then()
                .statusCode(400)
                .body("status", equalTo(400));

        given()
                .cookie("JSESSIONID", sessionId)
        .when()
                .get("/api/events/0/reminders")
        .then()
                .statusCode(400)
                .body("status", equalTo(400));
    }

    private String reminderJson(LocalDateTime remindAt, String message) {
        return """
                {
                  "remindAt": "%s",
                  "message": "%s"
                }
                """.formatted(remindAt, message);
    }
}
