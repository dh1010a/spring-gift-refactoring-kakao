package gift.category;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.util.Map;

import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CategoryAcceptanceTest {

    @LocalServerPort
    int port;

    @BeforeEach
    void setUp() {
        RestAssured.port = port;
    }

    @Test
    @DisplayName("카테고리를 생성한다")
    void 카테고리를_생성한다() {
        // when: 카테고리 생성
        var id = RestAssured.given()
            .contentType(ContentType.JSON)
            .body(Map.of(
                "name", "테스트카테고리",
                "color", "#FF0000",
                "imageUrl", "http://img.com/test.jpg",
                "description", "테스트용"
            ))
            .when().post("/api/categories")
            .then()
            .statusCode(201)
            .body("id", notNullValue())
            .body("name", equalTo("테스트카테고리"))
            .extract().jsonPath().getLong("id");

        // then: 목록에서 확인
        RestAssured.given()
            .when().get("/api/categories")
            .then()
            .statusCode(200)
            .body("findAll { it.id == " + id + " }.name", hasSize(1));
    }

    @Test
    @DisplayName("카테고리를 수정한다")
    void 카테고리를_수정한다() {
        // given: 카테고리 생성
        var id = createCategory("수정전", "#000000", "http://img.com/before.jpg");

        // when: 수정
        RestAssured.given()
            .contentType(ContentType.JSON)
            .body(Map.of(
                "name", "수정후",
                "color", "#FFFFFF",
                "imageUrl", "http://img.com/after.jpg",
                "description", "수정됨"
            ))
            .when().put("/api/categories/" + id)
            .then()
            .statusCode(200)
            .body("name", equalTo("수정후"))
            .body("color", equalTo("#FFFFFF"));
    }

    @Test
    @DisplayName("카테고리를 삭제한다")
    void 카테고리를_삭제한다() {
        // given: 카테고리 생성
        var id = createCategory("삭제대상", "#000000", "http://img.com/del.jpg");

        // when: 삭제
        RestAssured.given()
            .when().delete("/api/categories/" + id)
            .then()
            .statusCode(204);
    }

    @Test
    @DisplayName("카테고리 생성 시 이름이 비어있으면 실패한다")
    void 카테고리_생성시_이름이_비어있으면_실패한다() {
        RestAssured.given()
            .contentType(ContentType.JSON)
            .body(Map.of(
                "name", "",
                "color", "#000000",
                "imageUrl", "http://img.com/test.jpg"
            ))
            .when().post("/api/categories")
            .then()
            .statusCode(400);
    }

    @Test
    @DisplayName("존재하지 않는 카테고리를 수정하면 실패한다")
    void 존재하지_않는_카테고리를_수정하면_실패한다() {
        RestAssured.given()
            .contentType(ContentType.JSON)
            .body(Map.of(
                "name", "없는카테고리",
                "color", "#000000",
                "imageUrl", "http://img.com/test.jpg"
            ))
            .when().put("/api/categories/999999")
            .then()
            .statusCode(404);
    }

    @Test
    @DisplayName("카테고리 목록을 조회한다")
    void 카테고리_목록을_조회한다() {
        // Flyway 초기 데이터에 카테고리 3개가 있음
        RestAssured.given()
            .when().get("/api/categories")
            .then()
            .statusCode(200)
            .body("$", hasSize(greaterThan(0)));
    }

    private Long createCategory(String name, String color, String imageUrl) {
        return RestAssured.given()
            .contentType(ContentType.JSON)
            .body(Map.of(
                "name", name,
                "color", color,
                "imageUrl", imageUrl,
                "description", ""
            ))
            .when().post("/api/categories")
            .then()
            .statusCode(201)
            .extract().jsonPath().getLong("id");
    }
}
