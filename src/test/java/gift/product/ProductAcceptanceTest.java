package gift.product;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.util.Map;

import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.notNullValue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ProductAcceptanceTest {

    @LocalServerPort
    int port;

    @BeforeEach
    void setUp() {
        RestAssured.port = port;
    }

    @Test
    @DisplayName("상품을 생성하고 조회한다")
    void 상품을_생성하고_조회한다() {
        // given: 카테고리 생성
        var categoryId = createCategory("상품테스트용");

        // when: 상품 생성
        var productId = RestAssured.given()
            .contentType(ContentType.JSON)
            .body(Map.of(
                "name", "테스트상품",
                "price", 1000,
                "imageUrl", "http://img.com/product.jpg",
                "categoryId", categoryId
            ))
            .when().post("/api/products")
            .then()
            .statusCode(201)
            .body("id", notNullValue())
            .body("name", equalTo("테스트상품"))
            .body("price", equalTo(1000))
            .extract().jsonPath().getLong("id");

        // then: 단건 조회
        RestAssured.given()
            .when().get("/api/products/" + productId)
            .then()
            .statusCode(200)
            .body("name", equalTo("테스트상품"))
            .body("price", equalTo(1000))
            .body("categoryId", equalTo(categoryId.intValue()));
    }

    @Test
    @DisplayName("상품 목록을 페이지네이션으로 조회한다")
    void 상품_목록을_페이지네이션으로_조회한다() {
        // Flyway 초기 데이터에 상품이 존재함
        RestAssured.given()
            .queryParam("page", 0)
            .queryParam("size", 10)
            .when().get("/api/products")
            .then()
            .statusCode(200)
            .body("content.size()", greaterThanOrEqualTo(1))
            .body("totalElements", greaterThanOrEqualTo(1))
            .body("number", equalTo(0));
    }

    @Test
    @DisplayName("상품을 수정한다")
    void 상품을_수정한다() {
        // given: 카테고리 + 상품 생성
        var categoryId = createCategory("수정테스트용");
        var productId = createProduct("수정전상품", 1000, categoryId);

        // when: 수정
        RestAssured.given()
            .contentType(ContentType.JSON)
            .body(Map.of(
                "name", "수정후상품",
                "price", 2000,
                "imageUrl", "http://img.com/updated.jpg",
                "categoryId", categoryId
            ))
            .when().put("/api/products/" + productId)
            .then()
            .statusCode(200)
            .body("name", equalTo("수정후상품"))
            .body("price", equalTo(2000));
    }

    @Test
    @DisplayName("상품을 삭제한다")
    void 상품을_삭제한다() {
        // given: 카테고리 + 상품 생성
        var categoryId = createCategory("삭제테스트용");
        var productId = createProduct("삭제대상", 1000, categoryId);

        // when: 삭제
        RestAssured.given()
            .when().delete("/api/products/" + productId)
            .then()
            .statusCode(204);

        // then: 조회 시 404
        RestAssured.given()
            .when().get("/api/products/" + productId)
            .then()
            .statusCode(404);
    }

    @Test
    @DisplayName("상품 이름에 카카오가 포함되면 실패한다")
    void 상품_이름에_카카오가_포함되면_실패한다() {
        var categoryId = createCategory("카카오테스트용");

        RestAssured.given()
            .contentType(ContentType.JSON)
            .body(Map.of(
                "name", "카카오상품",
                "price", 1000,
                "imageUrl", "http://img.com/kakao.jpg",
                "categoryId", categoryId
            ))
            .when().post("/api/products")
            .then()
            .statusCode(400);
    }

    private Long createCategory(String name) {
        return RestAssured.given()
            .contentType(ContentType.JSON)
            .body(Map.of(
                "name", name,
                "color", "#000000",
                "imageUrl", "http://img.com/cat.jpg",
                "description", ""
            ))
            .when().post("/api/categories")
            .then()
            .statusCode(201)
            .extract().jsonPath().getLong("id");
    }

    private Long createProduct(String name, int price, Long categoryId) {
        return RestAssured.given()
            .contentType(ContentType.JSON)
            .body(Map.of(
                "name", name,
                "price", price,
                "imageUrl", "http://img.com/product.jpg",
                "categoryId", categoryId
            ))
            .when().post("/api/products")
            .then()
            .statusCode(201)
            .extract().jsonPath().getLong("id");
    }
}
