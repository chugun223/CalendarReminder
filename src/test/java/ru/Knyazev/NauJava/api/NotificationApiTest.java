package ru.Knyazev.NauJava.api;

import io.restassured.response.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NotificationApiTest extends ApiTestBase {
    private static final ZoneId APP_ZONE = ZoneId.of("Asia/Yekaterinburg");

    private String sessionId;
    private long eventId;

    @BeforeEach
    void setUpUserAndEvent() {
        String username = uniqueUsername("notify");
        registerUser(username);
        sessionId = login(username);
        eventId = createEvent(sessionId, "Event for notification", LocalDateTime.now(APP_ZONE).plusHours(2));
    }

    @Test
    void pendingContainsDueRemindersAndSkipsFutureOnes() {
        long dueReminderId = createReminder(sessionId, eventId,
                LocalDateTime.now(APP_ZONE).minusMinutes(5), "Due reminder");
        long futureReminderId = createReminder(sessionId, eventId,
                LocalDateTime.now(APP_ZONE).plusHours(1), "Future reminder");

        Response pending = given()
                .cookie("JSESSIONID", sessionId)
        .when()
                .get("/api/notifications/pending");

        pending.then()
                .statusCode(200)
                .body("eventTitle", org.hamcrest.Matchers.hasItem("Event for notification"));

        List<Long> pendingIds = extractIds(pending, "reminderId");
        assertTrue(pendingIds.contains(dueReminderId));
        assertFalse(pendingIds.contains(futureReminderId));
    }

    @Test
    void acknowledgeRemovesReminderFromPending() {
        long reminderId = createReminder(sessionId, eventId,
                LocalDateTime.now(APP_ZONE).minusMinutes(5), "Due reminder");

        List<Long> beforeAck = extractIds(given()
                .cookie("JSESSIONID", sessionId)
                .get("/api/notifications/pending")
                .then()
                .statusCode(200)
                .extract()
                .response(), "reminderId");
        assertTrue(beforeAck.contains(reminderId));

        given()
                .cookie("JSESSIONID", sessionId)
        .when()
                .post("/api/notifications/{id}/ack", reminderId)
        .then()
                .statusCode(204);

        List<Long> afterAck = extractIds(given()
                .cookie("JSESSIONID", sessionId)
                .get("/api/notifications/pending")
                .then()
                .statusCode(200)
                .extract()
                .response(), "reminderId");
        assertFalse(afterAck.contains(reminderId));
        assertTrue(reminderRepository.findById(reminderId).orElseThrow().isBrowserNotified());
    }

    @Test
    void acknowledgeUnknownReminderReturns404() {
        given()
                .cookie("JSESSIONID", sessionId)
        .when()
                .post("/api/notifications/{id}/ack", 999_999_999L)
        .then()
                .statusCode(404);
    }

    @Test
    void ackWithInvalidIdReturns400() {
        given()
                .cookie("JSESSIONID", sessionId)
        .when()
                .post("/api/notifications/0/ack")
        .then()
                .statusCode(400);
    }
}
