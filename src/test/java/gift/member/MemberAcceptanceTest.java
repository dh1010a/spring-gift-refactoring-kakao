package gift.member;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.util.Map;

import static org.hamcrest.Matchers.notNullValue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class MemberAcceptanceTest {

    @LocalServerPort
    int port;

    @BeforeEach
    void setUp() {
        RestAssured.port = port;
    }

    @Test
    @DisplayName("회원가입하고 로그인한다")
    void 회원가입하고_로그인한다() {
        // when: 회원가입
        RestAssured.given()
            .contentType(ContentType.JSON)
            .body(Map.of("email", "test@example.com", "password", "password123"))
            .when().post("/api/members/register")
            .then()
            .statusCode(201)
            .body("token", notNullValue());

        // then: 같은 정보로 로그인
        RestAssured.given()
            .contentType(ContentType.JSON)
            .body(Map.of("email", "test@example.com", "password", "password123"))
            .when().post("/api/members/login")
            .then()
            .statusCode(200)
            .body("token", notNullValue());
    }

    @Test
    @DisplayName("회원가입 시 이메일이 중복이면 실패한다")
    void 회원가입시_이메일이_중복이면_실패한다() {
        // given: 회원가입
        RestAssured.given()
            .contentType(ContentType.JSON)
            .body(Map.of("email", "dup@example.com", "password", "password123"))
            .when().post("/api/members/register")
            .then()
            .statusCode(201);

        // when: 같은 이메일로 재가입
        RestAssured.given()
            .contentType(ContentType.JSON)
            .body(Map.of("email", "dup@example.com", "password", "other456"))
            .when().post("/api/members/register")
            .then()
            .statusCode(400);
    }

    @Test
    @DisplayName("회원가입 시 이메일 형식이 잘못되면 실패한다")
    void 회원가입시_이메일_형식이_잘못되면_실패한다() {
        RestAssured.given()
            .contentType(ContentType.JSON)
            .body(Map.of("email", "not-an-email", "password", "password123"))
            .when().post("/api/members/register")
            .then()
            .statusCode(400);
    }

    @Test
    @DisplayName("로그인 시 존재하지 않는 이메일이면 실패한다")
    void 로그인시_존재하지_않는_이메일이면_실패한다() {
        RestAssured.given()
            .contentType(ContentType.JSON)
            .body(Map.of("email", "nobody@example.com", "password", "password123"))
            .when().post("/api/members/login")
            .then()
            .statusCode(400);
    }

    @Test
    @DisplayName("로그인 시 비밀번호가 틀리면 실패한다")
    void 로그인시_비밀번호가_틀리면_실패한다() {
        // given: 회원가입
        RestAssured.given()
            .contentType(ContentType.JSON)
            .body(Map.of("email", "wrong-pw@example.com", "password", "correct123"))
            .when().post("/api/members/register")
            .then()
            .statusCode(201);

        // when: 틀린 비밀번호로 로그인
        RestAssured.given()
            .contentType(ContentType.JSON)
            .body(Map.of("email", "wrong-pw@example.com", "password", "wrong456"))
            .when().post("/api/members/login")
            .then()
            .statusCode(400);
    }
}
