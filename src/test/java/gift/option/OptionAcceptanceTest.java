package gift.option;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class OptionAcceptanceTest {

    @LocalServerPort
    int port;

    @BeforeEach
    void setUp() {
        RestAssured.port = port;
    }

    @Test
    @DisplayName("옵션을 추가하고 목록을 조회한다")
    void 옵션을_추가하고_목록을_조회한다() {
        // given: 카테고리 + 상품 생성
        var productId = createProductWithCategory();

        // when: 옵션 생성
        RestAssured.given()
            .contentType(ContentType.JSON)
            .body(Map.of("name", "옵션A", "quantity", 100))
            .when().post("/api/products/" + productId + "/options")
            .then()
            .statusCode(201)
            .body("id", notNullValue())
            .body("name", equalTo("옵션A"))
            .body("quantity", equalTo(100));

        // then: 목록 조회에서 확인
        RestAssured.given()
            .when().get("/api/products/" + productId + "/options")
            .then()
            .statusCode(200)
            .body("findAll { it.name == '옵션A' }", hasSize(1));
    }

    @Test
    @DisplayName("옵션을 삭제한다")
    void 옵션을_삭제한다() {
        // given: 옵션 2개 생성
        var productId = createProductWithCategory();
        var optionId1 = createOption(productId, "삭제옵션1", 10);
        createOption(productId, "삭제옵션2", 20);

        // when: 1개 삭제
        RestAssured.given()
            .when().delete("/api/products/" + productId + "/options/" + optionId1)
            .then()
            .statusCode(204);

        // then: 목록에서 제외 확인
        RestAssured.given()
            .when().get("/api/products/" + productId + "/options")
            .then()
            .statusCode(200)
            .body("findAll { it.name == '삭제옵션1' }", hasSize(0));
    }

    @Test
    @DisplayName("마지막 옵션은 삭제할 수 없다")
    void 마지막_옵션은_삭제할_수_없다() {
        // given: 옵션 1개만 존재
        var productId = createProductWithCategory();
        var optionId = createOption(productId, "유일한옵션", 10);

        // when: 삭제 시도
        RestAssured.given()
            .when().delete("/api/products/" + productId + "/options/" + optionId)
            .then()
            .statusCode(400);
    }

    @Test
    @DisplayName("같은 상품에 동일한 옵션명을 추가하면 실패한다")
    void 같은_상품에_동일한_옵션명을_추가하면_실패한다() {
        // given: 옵션 생성
        var productId = createProductWithCategory();
        createOption(productId, "중복옵션", 10);

        // when: 같은 이름으로 재생성
        RestAssured.given()
            .contentType(ContentType.JSON)
            .body(Map.of("name", "중복옵션", "quantity", 20))
            .when().post("/api/products/" + productId + "/options")
            .then()
            .statusCode(400);
    }

    @Test
    @DisplayName("존재하지 않는 상품에 옵션을 추가하면 실패한다")
    void 존재하지_않는_상품에_옵션을_추가하면_실패한다() {
        RestAssured.given()
            .contentType(ContentType.JSON)
            .body(Map.of("name", "옵션X", "quantity", 10))
            .when().post("/api/products/999999/options")
            .then()
            .statusCode(404);
    }

    private Long createProductWithCategory() {
        var suffix = UUID.randomUUID().toString().substring(0, 8);

        var categoryId = RestAssured.given()
            .contentType(ContentType.JSON)
            .body(Map.of(
                "name", "옵션카테고리" + suffix,
                "color", "#000000",
                "imageUrl", "http://img.com/cat.jpg",
                "description", ""
            ))
            .when().post("/api/categories")
            .then()
            .statusCode(201)
            .extract().jsonPath().getLong("id");

        return RestAssured.given()
            .contentType(ContentType.JSON)
            .body(Map.of(
                "name", "옵션상품" + suffix,
                "price", 1000,
                "imageUrl", "http://img.com/prod.jpg",
                "categoryId", categoryId
            ))
            .when().post("/api/products")
            .then()
            .statusCode(201)
            .extract().jsonPath().getLong("id");
    }

    private Long createOption(Long productId, String name, int quantity) {
        return RestAssured.given()
            .contentType(ContentType.JSON)
            .body(Map.of("name", name, "quantity", quantity))
            .when().post("/api/products/" + productId + "/options")
            .then()
            .statusCode(201)
            .extract().jsonPath().getLong("id");
    }
}
