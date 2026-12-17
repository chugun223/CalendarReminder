package ru.Knyazev.NauJava.api;

import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EventApiTest extends ApiTestBase {
    private String sessionId;

    @BeforeEach
    void setUpUser() {
        String username = uniqueUsername("event");
        registerUser(username);
        sessionId = login(username);
    }

    @Test
    void eventCrudWorks() {
        LocalDateTime eventDateTime = LocalDateTime.of(2026, 12, 20, 10, 0);

        Response createResponse = given()
                .cookie("JSESSIONID", sessionId)
                .contentType(ContentType.JSON)
                .body(eventJson("Test event", "Test description", eventDateTime))
        .when()
                .post("/api/events");

        createResponse.then()
                .statusCode(201)
                .body("title", equalTo("Test event"))
                .body("description", equalTo("Test description"));

        long eventId = createResponse.jsonPath().getLong("id");
        assertEquals(eventDateTime, LocalDateTime.parse(createResponse.jsonPath().getString("eventDateTime")));

        Response autoReminderResponse = given()
                .cookie("JSESSIONID", sessionId)
        .when()
                .get("/api/events/{eventId}/reminders", eventId);

        autoReminderResponse.then()
                .statusCode(200)
                .body("$", hasSize(1))
                .body("[0].message", equalTo("Test event"));
        assertEquals(eventDateTime,
                LocalDateTime.parse(autoReminderResponse.jsonPath().getString("[0].remindAt")));

        given()
                .cookie("JSESSIONID", sessionId)
        .when()
                .get("/api/events/{id}", eventId)
        .then()
                .statusCode(200)
                .body("title", equalTo("Test event"));

        given()
                .cookie("JSESSIONID", sessionId)
        .when()
                .get("/api/events")
        .then()
                .statusCode(200)
                .body("title", hasItem("Test event"));

        LocalDateTime updatedDateTime = LocalDateTime.of(2026, 12, 22, 15, 30);

        given()
                .cookie("JSESSIONID", sessionId)
                .contentType(ContentType.JSON)
                .body(eventJson("Updated event", "Updated description", updatedDateTime))
        .when()
                .put("/api/events/{id}", eventId)
        .then()
                .statusCode(200)
                .body("title", equalTo("Updated event"))
                .body("description", equalTo("Updated description"));

        given()
                .cookie("JSESSIONID", sessionId)
        .when()
                .delete("/api/events/{id}", eventId)
        .then()
                .statusCode(204);

        given()
                .cookie("JSESSIONID", sessionId)
        .when()
                .get("/api/events/{id}", eventId)
        .then()
                .statusCode(404)
                .body("message", equalTo("Событие не найдено"));
    }

    @Test
    void searchFiltersByTitleAndDateRange() {
        createEvent(sessionId, "Team Meeting", LocalDateTime.of(2026, 12, 10, 10, 0));
        createEvent(sessionId, "Birthday", LocalDateTime.of(2027, 1, 15, 9, 0));

        given()
                .cookie("JSESSIONID", sessionId)
                .queryParam("title", "meeting")
        .when()
                .get("/api/events")
        .then()
                .statusCode(200)
                .body("title", hasItem("Team Meeting"))
                .body("title", not(hasItem("Birthday")));

        given()
                .cookie("JSESSIONID", sessionId)
                .queryParam("from", "2027-01-01T00:00:00")
                .queryParam("to", "2027-01-31T23:59:59")
        .when()
                .get("/api/events")
        .then()
                .statusCode(200)
                .body("title", hasItem("Birthday"))
                .body("title", not(hasItem("Team Meeting")));
    }

    @Test
    void invalidDateRangeReturns400() {
        given()
                .cookie("JSESSIONID", sessionId)
                .queryParam("from", "2027-01-31T23:59:59")
                .queryParam("to", "2026-12-01T00:00:00")
        .when()
                .get("/api/events")
        .then()
                .statusCode(400)
                .body("status", equalTo(400))
                .body("message", equalTo("Начальная дата не может быть позже конечной"));
    }

    @Test
    void invalidEventDataReturns400() {
        given()
                .cookie("JSESSIONID", sessionId)
                .contentType(ContentType.JSON)
                .body("""
                        {
                          "title": "",
                          "description": "Описание",
                          "eventDateTime": null
                        }
                        """)
        .when()
                .post("/api/events")
        .then()
                .statusCode(400)
                .body("status", equalTo(400));

        given()
                .cookie("JSESSIONID", sessionId)
        .when()
                .get("/api/events/0")
        .then()
                .statusCode(400)
                .body("status", equalTo(400));
    }

    private String eventJson(String title, String description, LocalDateTime eventDateTime) {
        return """
                {
                  "title": "%s",
                  "description": "%s",
                  "eventDateTime": "%s"
                }
                """.formatted(title, description, eventDateTime);
    }
}
