package gift.wish;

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
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class WishAcceptanceTest {

    @LocalServerPort
    int port;

    @BeforeEach
    void setUp() {
        RestAssured.port = port;
    }

    @Test
    @DisplayName("위시리스트에 상품을 추가하고 조회한다")
    void 위시리스트에_상품을_추가하고_조회한다() {
        var token = registerAndGetToken("wish-add@test.com");
        var productId = createProduct();

        // when: 위시 추가
        RestAssured.given()
            .header("Authorization", "Bearer " + token)
            .contentType(ContentType.JSON)
            .body(Map.of("productId", productId))
            .when().post("/api/wishes")
            .then()
            .statusCode(201)
            .body("id", notNullValue())
            .body("productId", equalTo(productId.intValue()));

        // then: 목록 조회에서 확인
        RestAssured.given()
            .header("Authorization", "Bearer " + token)
            .when().get("/api/wishes")
            .then()
            .statusCode(200)
            .body("content.findAll { it.productId == " + productId + " }", hasSize(1));
    }

    @Test
    @DisplayName("같은 상품을 다시 추가하면 기존 위시를 반환한다")
    void 같은_상품을_다시_추가하면_기존_위시를_반환한다() {
        var token = registerAndGetToken("wish-dup@test.com");
        var productId = createProduct();

        // given: 위시 추가
        var wishId = RestAssured.given()
            .header("Authorization", "Bearer " + token)
            .contentType(ContentType.JSON)
            .body(Map.of("productId", productId))
            .when().post("/api/wishes")
            .then()
            .statusCode(201)
            .extract().jsonPath().getLong("id");

        // when: 같은 상품 재추가
        RestAssured.given()
            .header("Authorization", "Bearer " + token)
            .contentType(ContentType.JSON)
            .body(Map.of("productId", productId))
            .when().post("/api/wishes")
            .then()
            .statusCode(200)
            .body("id", equalTo((int) wishId));
    }

    @Test
    @DisplayName("위시리스트에서 삭제한다")
    void 위시리스트에서_삭제한다() {
        var token = registerAndGetToken("wish-del@test.com");
        var productId = createProduct();

        // given: 위시 추가
        var wishId = RestAssured.given()
            .header("Authorization", "Bearer " + token)
            .contentType(ContentType.JSON)
            .body(Map.of("productId", productId))
            .when().post("/api/wishes")
            .then()
            .statusCode(201)
            .extract().jsonPath().getLong("id");

        // when: 삭제
        RestAssured.given()
            .header("Authorization", "Bearer " + token)
            .when().delete("/api/wishes/" + wishId)
            .then()
            .statusCode(204);

        // then: 목록에서 제외
        RestAssured.given()
            .header("Authorization", "Bearer " + token)
            .when().get("/api/wishes")
            .then()
            .statusCode(200)
            .body("content.findAll { it.id == " + wishId + " }", hasSize(0));
    }

    @Test
    @DisplayName("다른 회원의 위시를 삭제하면 실패한다")
    void 다른_회원의_위시를_삭제하면_실패한다() {
        var tokenA = registerAndGetToken("wish-ownerA@test.com");
        var tokenB = registerAndGetToken("wish-ownerB@test.com");
        var productId = createProduct();

        // given: 회원A가 위시 추가
        var wishId = RestAssured.given()
            .header("Authorization", "Bearer " + tokenA)
            .contentType(ContentType.JSON)
            .body(Map.of("productId", productId))
            .when().post("/api/wishes")
            .then()
            .statusCode(201)
            .extract().jsonPath().getLong("id");

        // when: 회원B가 삭제 시도
        RestAssured.given()
            .header("Authorization", "Bearer " + tokenB)
            .when().delete("/api/wishes/" + wishId)
            .then()
            .statusCode(403);
    }

    @Test
    @DisplayName("존재하지 않는 상품을 추가하면 실패한다")
    void 존재하지_않는_상품을_추가하면_실패한다() {
        var token = registerAndGetToken("wish-noprod@test.com");

        RestAssured.given()
            .header("Authorization", "Bearer " + token)
            .contentType(ContentType.JSON)
            .body(Map.of("productId", 999999))
            .when().post("/api/wishes")
            .then()
            .statusCode(404);
    }

    @Test
    @DisplayName("인증 없이 위시리스트를 조회하면 실패한다")
    void 인증_없이_위시리스트를_조회하면_실패한다() {
        RestAssured.given()
            .when().get("/api/wishes")
            .then()
            .statusCode(401);
    }

    @Test
    @DisplayName("잘못된 토큰으로 요청하면 실패한다")
    void 잘못된_토큰으로_요청하면_실패한다() {
        RestAssured.given()
            .header("Authorization", "Bearer invalid.token.here")
            .when().get("/api/wishes")
            .then()
            .statusCode(401);
    }

    private String registerAndGetToken(String email) {
        return RestAssured.given()
            .contentType(ContentType.JSON)
            .body(Map.of("email", email, "password", "password123"))
            .when().post("/api/members/register")
            .then()
            .statusCode(201)
            .extract().jsonPath().getString("token");
    }

    private Long createProduct() {
        var suffix = UUID.randomUUID().toString().substring(0, 8);

        var categoryId = RestAssured.given()
            .contentType(ContentType.JSON)
            .body(Map.of(
                "name", "위시카테고리" + suffix,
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
                "name", "위시상품" + suffix,
                "price", 1000,
                "imageUrl", "http://img.com/prod.jpg",
                "categoryId", categoryId
            ))
            .when().post("/api/products")
            .then()
            .statusCode(201)
            .extract().jsonPath().getLong("id");
    }
}
