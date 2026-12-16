package ru.Knyazev.NauJava.api;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import ru.Knyazev.NauJava.entity.User;
import ru.Knyazev.NauJava.repository.EventRepository;
import ru.Knyazev.NauJava.repository.ReminderRepository;
import ru.Knyazev.NauJava.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public abstract class ApiTestBase {
    protected static final String TEST_PASSWORD = "password123";

    @LocalServerPort
    protected int port;

    @Autowired
    protected UserRepository userRepository;

    @Autowired
    protected EventRepository eventRepository;

    @Autowired
    protected ReminderRepository reminderRepository;

    private final List<String> createdUsernames = new ArrayList<>();

    @BeforeEach
    void configureRestAssured() {
        RestAssured.port = port;
        RestAssured.baseURI = "http://localhost";
        RestAssured.enableLoggingOfRequestAndResponseIfValidationFails();
    }

    @AfterEach
    void deleteCreatedUsers() {
        for (String username : createdUsernames) {
            User user = userRepository.findByUsername(username);
            if (user != null) {
                userRepository.delete(user);
            }
        }
        createdUsernames.clear();
    }

    protected String uniqueUsername(String prefix) {
        return prefix + "_" + UUID.randomUUID().toString().replace("-", "").substring(0, 8);
    }

    protected String emailFor(String username) {
        return username + "@example.com";
    }

    protected void registerUser(String username) {
        createdUsernames.add(username);
        given()
                .redirects().follow(false)
                .contentType(ContentType.URLENC)
                .formParam("username", username)
                .formParam("email", emailFor(username))
                .formParam("password", TEST_PASSWORD)
        .when()
                .post("/registration")
        .then()
                .statusCode(302)
                .header("Location", containsString("/login?registered"));
    }

    protected String login(String username, String password) {
        Response response = given()
                .redirects().follow(false)
                .contentType(ContentType.URLENC)
                .formParam("username", username)
                .formParam("password", password)
        .when()
                .post("/login");

        assertEquals(302, response.statusCode());
        String sessionId = response.getCookie("JSESSIONID");
        assertNotNull(sessionId, "Ожидалась сессия JSESSIONID после входа");
        return sessionId;
    }

    protected String login(String username) {
        return login(username, TEST_PASSWORD);
    }

    protected long createEvent(String sessionId, String title, LocalDateTime eventDateTime) {
        return given()
                .cookie("JSESSIONID", sessionId)
                .contentType(ContentType.JSON)
                .body("""
                        {
                          "title": "%s",
                          "description": "Test description",
                          "eventDateTime": "%s"
                        }
                        """.formatted(title, eventDateTime))
        .when()
                .post("/api/events")
        .then()
                .statusCode(201)
                .extract()
                .jsonPath()
                .getLong("id");
    }

    protected long createReminder(String sessionId, long eventId, LocalDateTime remindAt, String message) {
        return given()
                .cookie("JSESSIONID", sessionId)
                .contentType(ContentType.JSON)
                .body("""
                        {
                          "remindAt": "%s",
                          "message": "%s"
                        }
                        """.formatted(remindAt, message))
        .when()
                .post("/api/events/{eventId}/reminders", eventId)
        .then()
                .statusCode(201)
                .extract()
                .jsonPath()
                .getLong("id");
    }

    protected List<Long> extractIds(Response response, String field) {
        List<Map<String, Object>> items = response.jsonPath().getList("$");
        return items.stream()
                .map(item -> ((Number) item.get(field)).longValue())
                .toList();
    }
}
