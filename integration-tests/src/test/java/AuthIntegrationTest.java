import io.restassured.RestAssured;
import io.restassured.response.Response;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.notNullValue;

public class AuthIntegrationTest {

    @BeforeAll
    static void setUp(){
        RestAssured.baseURI = "http://localhost:4004";
    }

    @Test
    public void shouldReturnOKWithValidToken(){
        //1. Arrange(data)
        String loginPayload = """
                {
                    "email": "testuser@test.com",
                    "password": "password123"
                }
                """;
        //2. Act(call functionality)
        Response response = given()
                .contentType("application/json")
                .body(loginPayload)
                .when()
                .post("/auth/login")
                .then()
                .statusCode(200)
                .body("token", notNullValue())
                .extract()
                .response();

        //3. Assert(results)
        System.out.println("Token generated "+ response.jsonPath().getString("token"));
    }

    @Test
    public void shouldReturnUNauthorizedOnInvalidLogin(){
        //1. Arrange(data)
        String loginPayload = """
                {
                    "email": "testuser@test.com",
                    "password": "wrongpassword"
                }
                """;
        //2. Act(call functionality)
        Response response = given()
                .contentType("application/json")
                .body(loginPayload)
                .when()
                .post("/auth/login")
                .then()
                .statusCode(401)
                .extract()
                .response();

        //3. Assert(results)
        System.out.println(response.getStatusCode());

    }
}
