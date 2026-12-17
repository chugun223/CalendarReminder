package ru.Knyazev.NauJava.api;

import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.equalTo;

class AuthApiTest extends ApiTestBase {
    @Test
    void meWithoutAuthenticationReturns401Json() {
        given()
        .when()
                .get("/api/auth/me")
        .then()
                .statusCode(401)
                .contentType(ContentType.JSON)
                .body("status", equalTo(401))
                .body("message", equalTo("Требуется авторизация"));
    }

    @Test
    void loginAndCurrentUserWorks() {
        String username = uniqueUsername("login");
        registerUser(username);

        String sessionId = login(username);

        given()
                .cookie("JSESSIONID", sessionId)
        .when()
                .get("/api/auth/me")
        .then()
                .statusCode(200)
                .body("username", equalTo(username))
                .body("email", equalTo(emailFor(username)))
                .body("timezone", equalTo("UTC"));
    }

    @Test
    void userCanChangeTimezone() {
        String username = uniqueUsername("timezone");
        registerUser(username);
        String sessionId = login(username);

        given()
                .cookie("JSESSIONID", sessionId)
                .redirects().follow(false)
                .contentType(ContentType.URLENC)
                .formParam("timezone", "Asia/Yekaterinburg")
        .when()
                .post("/calendar/timezone")
        .then()
                .statusCode(302)
                .header("Location", endsWith("/calendar"));

        given()
                .cookie("JSESSIONID", sessionId)
        .when()
                .get("/api/auth/me")
        .then()
                .statusCode(200)
                .body("timezone", equalTo("Asia/Yekaterinburg"));
    }

    @Test
    void loginWithWrongPasswordRedirectsToError() {
        String username = uniqueUsername("wrongpass");
        registerUser(username);

        given()
                .redirects().follow(false)
                .contentType(ContentType.URLENC)
                .formParam("username", username)
                .formParam("password", "wrong-password")
        .when()
                .post("/login")
        .then()
                .statusCode(302)
                .header("Location", endsWith("/login?error"));

        given()
        .when()
                .get("/api/auth/me")
        .then()
                .statusCode(401);
    }

    @Test
    void logoutInvalidatesSession() {
        String username = uniqueUsername("logout");
        registerUser(username);
        String sessionId = login(username);

        given()
                .cookie("JSESSIONID", sessionId)
                .redirects().follow(false)
        .when()
                .post("/logout")
        .then()
                .statusCode(302)
                .header("Location", endsWith("/login?logout"));

        given()
                .cookie("JSESSIONID", sessionId)
        .when()
                .get("/api/auth/me")
        .then()
                .statusCode(401);
    }

    @Test
    void publicPagesAvailableAndCalendarRequiresLogin() {
        given()
        .when()
                .get("/login")
        .then()
                .statusCode(200)
                .body(containsString("Вход"));

        given()
        .when()
                .get("/registration")
        .then()
                .statusCode(200)
                .body(containsString("Регистрация"));

        given()
                .redirects().follow(false)
        .when()
                .get("/calendar")
        .then()
                .statusCode(302)
                .header("Location", endsWith("/login"));
    }

    @Test
    void registeredUserCanLogin() {
        String username = uniqueUsername("user");
        registerUser(username);

        String sessionId = login(username);

        given()
                .cookie("JSESSIONID", sessionId)
        .when()
                .get("/api/auth/me")
        .then()
                .statusCode(200)
                .body("username", equalTo(username))
                .body("email", equalTo(emailFor(username)));
    }
}
