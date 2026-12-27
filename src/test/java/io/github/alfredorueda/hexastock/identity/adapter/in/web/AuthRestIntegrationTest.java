package io.github.alfredorueda.hexastock.identity.adapter.in.web;

import io.github.alfredorueda.hexastock.ApiUser;
import io.github.alfredorueda.hexastock.SpecificationRef;
import io.github.alfredorueda.hexastock.TestLevel;
import io.restassured.RestAssured;
import io.restassured.http.Cookie;
import io.restassured.response.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;

/**
 * Accounts and sessions through the running API, as a browser uses them.
 *
 * <p>The configuration matches the portfolio REST integration tests, so Spring
 * reuses the same cached application context.</p>
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles({"test", "jpa", "mockfinhub"})
@DisplayName("Accounts and sessions through the API")
class AuthRestIntegrationTest {

    @LocalServerPort
    int port;

    ApiUser user;

    @BeforeEach
    void setUp() {
        RestAssured.port = port;
        RestAssured.baseURI = "http://localhost";
        user = ApiUser.signUp();
    }

    @Test
    @DisplayName("registering returns the user without any secret")
    @SpecificationRef(value = "US-13.AC-1", level = TestLevel.INTEGRATION, feature = "register-and-sign-in.feature")
    void registerReturnsTheUser() {
        register("new-" + user.email(), "Alice", ApiUser.PASSWORD).then()
                .statusCode(201)
                .body("id", notNullValue())
                .body("displayName", equalTo("Alice"))
                .body("email", equalTo("new-" + user.email()))
                .body("size()", equalTo(3));
    }

    @Test
    @DisplayName("registering an e-mail address twice returns 409")
    @SpecificationRef(value = "US-13.AC-2", level = TestLevel.INTEGRATION, feature = "register-and-sign-in.feature")
    void registerTwice() {
        register(user.email().toUpperCase(), "Somebody", ApiUser.PASSWORD).then()
                .statusCode(409)
                .body("title", equalTo("Email Already Registered"));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({
            "e-mail,   not-an-address,  Alice, correct horse battery, e-mail address",
            "password, ok@example.com,  Alice, short,                 at least 10 characters",
            "name,     ok@example.com,  '',    correct horse battery, name of 1 to 60"
    })
    @DisplayName("invalid data returns 400 and says how to fix it")
    @SpecificationRef(value = "US-13.AC-3", level = TestLevel.INTEGRATION, feature = "register-and-sign-in.feature")
    void registerInvalidData(String what, String email, String name, String password, String hint) {
        register(email, name, password).then()
                .statusCode(400)
                .body("title", equalTo("Invalid User Data"))
                .body("detail", containsString(hint));
    }

    @Test
    @DisplayName("wrong credentials return 401 and no cookie")
    @SpecificationRef(value = "US-13.AC-5", level = TestLevel.INTEGRATION, feature = "register-and-sign-in.feature")
    void wrongCredentials() {
        for (Response response : new Response[] {
                ApiUser.trySignIn(user.email(), "not the password"),
                ApiUser.trySignIn("nobody-" + user.email(), ApiUser.PASSWORD)}) {
            response.then().statusCode(401).body("title", equalTo("Invalid Credentials"));
            assertThat(response.getHeader("Set-Cookie")).isNull();
        }
    }

    @Test
    @DisplayName("the refresh token travels only in a cookie that scripts and other sites cannot use")
    @SpecificationRef(value = "US-13.AC-4", level = TestLevel.INTEGRATION, feature = "register-and-sign-in.feature")
    void theCookieIsProtected() {
        Response response = ApiUser.trySignIn(user.email(), user.password());

        Cookie cookie = response.getDetailedCookie("hexastock_refresh");
        assertThat(cookie.isHttpOnly()).isTrue();
        assertThat(cookie.isSecured()).isTrue();
        assertThat(cookie.getSameSite()).isEqualTo("Strict");
        assertThat(cookie.getPath()).isEqualTo("/api/auth");
        assertThat(cookie.getMaxAge()).isBetween(7 * 24 * 3600L - 60, 7 * 24 * 3600L);
        response.then().body("accessToken", notNullValue())
                .body("accessTokenExpiresAt", notNullValue())
                .body("sessionExpiresAt", notNullValue())
                .body("user.email", equalTo(user.email()))
                .body(not(containsString(cookie.getValue())))
                .header("Cache-Control", containsString("no-store"));
    }

    @Test
    @DisplayName("a refresh gives a new access token that works, and a new cookie")
    @SpecificationRef(value = "US-13.AC-6", level = TestLevel.INTEGRATION, feature = "register-and-sign-in.feature")
    void refresh() {
        Response response = refreshWith(user.refreshCookie());

        response.then().statusCode(200).body("user.email", equalTo(user.email()));
        assertThat(response.getCookie("hexastock_refresh")).isNotEqualTo(user.refreshCookie().getValue());
        ApiUser.anonymous().header("Authorization", "Bearer " + response.path("accessToken"))
                .get("/api/portfolios").then().statusCode(200);
    }

    @Test
    @DisplayName("an old refresh token closes the session, although the request itself fails")
    @SpecificationRef(value = "US-13.AC-7", level = TestLevel.INTEGRATION, feature = "register-and-sign-in.feature")
    void anOldTokenClosesTheSession() {
        Cookie second = refreshWith(user.refreshCookie()).getDetailedCookie("hexastock_refresh");
        Cookie third = refreshWith(second).getDetailedCookie("hexastock_refresh");

        refreshWith(user.refreshCookie()).then().statusCode(401).body("title", equalTo("Session Ended"));

        refreshWith(third).then().statusCode(401);
    }

    @Test
    @DisplayName("signing out closes the session and clears the cookie")
    @SpecificationRef(value = "US-13.AC-8", level = TestLevel.INTEGRATION, feature = "register-and-sign-in.feature")
    void signOut() {
        Response response = ApiUser.anonymous().cookie(user.refreshCookie()).post("/api/auth/sign-out");

        response.then().statusCode(204);
        assertThat(response.getDetailedCookie("hexastock_refresh").getMaxAge()).isZero();
        refreshWith(user.refreshCookie()).then().statusCode(401);
    }

    @Test
    @DisplayName("without a cookie there is nothing to refresh, and signing out is not an error")
    @SpecificationRef(value = "US-13.AC-7", level = TestLevel.INTEGRATION, feature = "register-and-sign-in.feature")
    @SpecificationRef(value = "US-13.AC-8", level = TestLevel.INTEGRATION, feature = "register-and-sign-in.feature")
    void noCookie() {
        ApiUser.anonymous().post("/api/auth/refresh").then().statusCode(401).body("title", equalTo("Session Ended"));
        ApiUser.anonymous().post("/api/auth/sign-out").then().statusCode(204).header("Set-Cookie", nullValue());
    }

    @ParameterizedTest
    @CsvSource({"Bearer not-a-token", "Bearer", "Basic YTpi", "''"})
    @DisplayName("a request with a wrong Authorization header returns 401 as a problem")
    @SpecificationRef(value = "US-13.AC-9", level = TestLevel.INTEGRATION, feature = "register-and-sign-in.feature")
    void wrongAuthorizationHeader(String header) {
        ApiUser.anonymous().header("Authorization", header).get("/api/portfolios").then()
                .statusCode(401)
                .contentType("application/problem+json")
                .body("title", equalTo("Sign In Required"));
    }

    @Test
    @DisplayName("the API documentation is open, and any other path is closed")
    void whatIsOpen() {
        ApiUser.anonymous().get("/api-docs").then().statusCode(200);
        ApiUser.anonymous().get("/api/something-new").then().statusCode(401);
        ApiUser.anonymous().post("/api/auth/something-new").then().statusCode(401);
        ApiUser.anonymous().get("/logout").then().statusCode(401);
        user.request().get("/api/something-new").then().statusCode(404);
    }

    private static Response register(String email, String name, String password) {
        return ApiUser.anonymous().body("""
                        {"email": "%s", "displayName": "%s", "password": "%s"}""".formatted(email, name, password))
                .post("/api/auth/register");
    }

    private static Response refreshWith(Cookie cookie) {
        return ApiUser.anonymous().cookie(cookie).post("/api/auth/refresh");
    }
}
