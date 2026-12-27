package io.github.alfredorueda.hexastock;

import io.restassured.RestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.http.ContentType;
import io.restassured.http.Cookie;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import java.util.UUID;

/**
 * A person who uses the running application through its API.
 *
 * <p>Tests create one with {@link #signUp()}: it registers a new account and signs in,
 * exactly as a browser does.</p>
 */
public record ApiUser(String email, String password, String accessToken, Cookie refreshCookie) {

    public static final String PASSWORD = "correct horse battery";

    /** Registers a new user with a unique e-mail address and signs in. */
    public static ApiUser signUp() {
        String email = "user-" + UUID.randomUUID() + "@example.com";
        anonymous().body("""
                        {"email": "%s", "displayName": "Test User", "password": "%s"}""".formatted(email, PASSWORD))
                .post("/api/auth/register")
                .then().statusCode(201);
        return signIn(email, PASSWORD);
    }

    public static ApiUser signIn(String email, String password) {
        Response response = trySignIn(email, password);
        response.then().statusCode(200);
        return new ApiUser(email, password, response.path("accessToken"),
                response.getDetailedCookie("hexastock_refresh"));
    }

    public static Response trySignIn(String email, String password) {
        return anonymous().body("""
                        {"email": "%s", "password": "%s"}""".formatted(email, password))
                .post("/api/auth/sign-in");
    }

    /** Starts a request that carries this user's access token. */
    public RequestSpecification request() {
        return anonymous().header("Authorization", "Bearer " + accessToken);
    }

    /** Starts a request that carries no token, whatever the default of the test is. */
    public static RequestSpecification anonymous() {
        RequestSpecification before = RestAssured.requestSpecification;
        try {
            RestAssured.requestSpecification = null;
            return RestAssured.given().contentType(ContentType.JSON);
        } finally {
            RestAssured.requestSpecification = before;
        }
    }

    /** From now on, every {@code RestAssured.given()} is a request from this user. */
    public void useForEveryRequest() {
        RestAssured.requestSpecification = new RequestSpecBuilder()
                .addHeader("Authorization", "Bearer " + accessToken)
                .build();
    }

    /** Undoes {@link #useForEveryRequest()}: the setting is global, so it must not reach other tests. */
    public static void stopUsingAnyUser() {
        RestAssured.requestSpecification = null;
    }
}
