package ru.Knyazev.NauJava.api;

import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;

class OpenApiApiTest extends ApiTestBase {
    @Test
    void openApiDocsAvailable() {
        given()
        .when()
                .get("/v3/api-docs")
        .then()
                .statusCode(200)
                .body(containsString("\"openapi\""))
                .body(containsString("\"paths\""));
    }

    @Test
    void swaggerUiAvailable() {
        given()
        .when()
                .get("/swagger-ui/index.html")
        .then()
                .statusCode(200)
                .body(containsString("Swagger UI"));
    }
}
