package ru.Knyazev.NauJava.api;

import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IsolationApiTest extends ApiTestBase {
    private static final ZoneOffset DEFAULT_ZONE = ZoneOffset.UTC;

    private String firstUserSession;
    private String secondUserSession;

    @BeforeEach
    void setUpUsers() {
        String firstUsername = uniqueUsername("isoa");
        String secondUsername = uniqueUsername("isob");
        registerUser(firstUsername);
        registerUser(secondUsername);
        firstUserSession = login(firstUsername);
        secondUserSession = login(secondUsername);
    }

    @Test
    void eventsAreIsolatedBetweenUsers() {
        createEvent(firstUserSession, "First user event", LocalDateTime.of(2026, 12, 20, 10, 0));
        createEvent(secondUserSession, "Second user event", LocalDateTime.of(2026, 12, 21, 11, 0));

        given()
                .cookie("JSESSIONID", firstUserSession)
        .when()
                .get("/api/events")
        .then()
                .statusCode(200)
                .body("title", hasItem("First user event"))
                .body("title", not(hasItem("Second user event")));
    }

    @Test
    void foreignEventAccessReturns404() {
        long eventId = createEvent(firstUserSession, "Private event", LocalDateTime.of(2026, 12, 20, 10, 0));

        given()
                .cookie("JSESSIONID", secondUserSession)
        .when()
                .get("/api/events/{id}", eventId)
        .then()
                .statusCode(404);

        given()
                .cookie("JSESSIONID", secondUserSession)
                .contentType(ContentType.JSON)
                .body("""
                        {
                          "title": "Hacked",
                          "description": "Hacked",
                          "eventDateTime": "2026-12-25T10:00:00"
                        }
                        """)
        .when()
                .put("/api/events/{id}", eventId)
        .then()
                .statusCode(404);

        given()
                .cookie("JSESSIONID", secondUserSession)
        .when()
                .delete("/api/events/{id}", eventId)
        .then()
                .statusCode(404);

        given()
                .cookie("JSESSIONID", firstUserSession)
        .when()
                .get("/api/events/{id}", eventId)
        .then()
                .statusCode(200)
                .body("title", org.hamcrest.Matchers.equalTo("Private event"));
    }

    @Test
    void foreignReminderAccessReturns404() {
        long eventId = createEvent(firstUserSession, "Private event with reminder",
                LocalDateTime.of(2026, 12, 20, 10, 0));
        long reminderId = createReminder(firstUserSession, eventId,
                LocalDateTime.now(DEFAULT_ZONE).minusMinutes(5), "Private reminder");

        given()
                .cookie("JSESSIONID", secondUserSession)
        .when()
                .get("/api/events/{eventId}/reminders", eventId)
        .then()
                .statusCode(404);

        given()
                .cookie("JSESSIONID", secondUserSession)
                .contentType(ContentType.JSON)
                .body("""
                        {
                          "remindAt": "2026-12-20T09:00:00",
                          "message": "Foreign reminder"
                        }
                        """)
        .when()
                .post("/api/events/{eventId}/reminders", eventId)
        .then()
                .statusCode(404);

        given()
                .cookie("JSESSIONID", secondUserSession)
                .contentType(ContentType.JSON)
                .body("""
                        {
                          "remindAt": "2026-12-20T09:00:00",
                          "message": "Updated by foreign user"
                        }
                        """)
        .when()
                .put("/api/events/{eventId}/reminders/{reminderId}", eventId, reminderId)
        .then()
                .statusCode(404);

        given()
                .cookie("JSESSIONID", secondUserSession)
        .when()
                .delete("/api/events/{eventId}/reminders/{reminderId}", eventId, reminderId)
        .then()
                .statusCode(404);

        given()
                .cookie("JSESSIONID", secondUserSession)
        .when()
                .post("/api/notifications/{id}/ack", reminderId)
        .then()
                .statusCode(404);
    }

    @Test
    void pendingNotificationsAreIsolatedBetweenUsers() {
        long eventId = createEvent(firstUserSession, "Private due event",
                LocalDateTime.now(DEFAULT_ZONE).plusHours(2));
        long reminderId = createReminder(firstUserSession, eventId,
                LocalDateTime.now(DEFAULT_ZONE).minusMinutes(5), "Private due reminder");

        List<Long> firstUserPending = extractIds(given()
                .cookie("JSESSIONID", firstUserSession)
                .get("/api/notifications/pending")
                .then()
                .statusCode(200)
                .extract()
                .response(), "reminderId");
        assertTrue(firstUserPending.contains(reminderId));

        List<Long> secondUserPending = extractIds(given()
                .cookie("JSESSIONID", secondUserSession)
                .get("/api/notifications/pending")
                .then()
                .statusCode(200)
                .extract()
                .response(), "reminderId");
        assertFalse(secondUserPending.contains(reminderId));
    }
}
