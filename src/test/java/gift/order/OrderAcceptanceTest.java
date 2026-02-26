package gift.order;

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
import static org.hamcrest.Matchers.notNullValue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class OrderAcceptanceTest {

    @LocalServerPort
    int port;

    @BeforeEach
    void setUp() {
        RestAssured.port = port;
    }

    @Test
    @DisplayName("주문을 생성하고 조회한다")
    void 주문을_생성하고_조회한다() {
        // given: 기존 회원(포인트 보유)으로 로그인 + 상품/옵션 생성
        var token = loginExistingMember("user1@example.com", "password1");
        var optionId = createProductAndOption(1, 100);

        // when: 주문 생성
        RestAssured.given()
            .header("Authorization", "Bearer " + token)
            .contentType(ContentType.JSON)
            .body(Map.of("optionId", optionId, "quantity", 1, "message", "선물입니다"))
            .when().post("/api/orders")
            .then()
            .statusCode(201)
            .body("id", notNullValue())
            .body("optionId", equalTo(optionId.intValue()))
            .body("quantity", equalTo(1))
            .body("message", equalTo("선물입니다"));

        // then: 주문 목록 조회
        RestAssured.given()
            .header("Authorization", "Bearer " + token)
            .when().get("/api/orders")
            .then()
            .statusCode(200)
            .body("content.size()", greaterThanOrEqualTo(1));
    }

    @Test
    @DisplayName("주문 생성 시 재고가 차감된다")
    void 주문_생성시_재고가_차감된다() {
        var token = loginExistingMember("user1@example.com", "password1");
        var ids = createProductAndOptionWithProductId(1, 10);
        var productId = ids[0];
        var optionId = ids[1];

        // when: 3개 주문
        RestAssured.given()
            .header("Authorization", "Bearer " + token)
            .contentType(ContentType.JSON)
            .body(Map.of("optionId", optionId, "quantity", 3, "message", ""))
            .when().post("/api/orders")
            .then()
            .statusCode(201);

        // then: 옵션 재고 7 확인
        RestAssured.given()
            .when().get("/api/products/" + productId + "/options")
            .then()
            .statusCode(200)
            .body("find { it.id == " + optionId + " }.quantity", equalTo(7));
    }

    @Test
    @DisplayName("포인트가 부족하면 주문에 실패한다")
    void 포인트가_부족하면_주문에_실패한다() {
        // given: 신규 회원 (포인트 0)
        var token = registerAndGetToken("order-nopoint@test.com");
        var optionId = createProductAndOption(1000, 10);

        // when: 주문 시도 (가격 1000 * 수량 1 = 1000원 필요, 포인트 0)
        RestAssured.given()
            .header("Authorization", "Bearer " + token)
            .contentType(ContentType.JSON)
            .body(Map.of("optionId", optionId, "quantity", 1, "message", ""))
            .when().post("/api/orders")
            .then()
            .statusCode(500);
    }

    @Test
    @DisplayName("재고보다 많은 수량을 주문하면 실패한다")
    void 재고보다_많은_수량을_주문하면_실패한다() {
        var token = loginExistingMember("user1@example.com", "password1");
        var optionId = createProductAndOption(1, 5);

        // when: 재고 5인데 10개 주문
        RestAssured.given()
            .header("Authorization", "Bearer " + token)
            .contentType(ContentType.JSON)
            .body(Map.of("optionId", optionId, "quantity", 10, "message", ""))
            .when().post("/api/orders")
            .then()
            .statusCode(500);
    }

    @Test
    @DisplayName("존재하지 않는 옵션으로 주문하면 실패한다")
    void 존재하지_않는_옵션으로_주문하면_실패한다() {
        var token = loginExistingMember("user1@example.com", "password1");

        RestAssured.given()
            .header("Authorization", "Bearer " + token)
            .contentType(ContentType.JSON)
            .body(Map.of("optionId", 999999, "quantity", 1, "message", ""))
            .when().post("/api/orders")
            .then()
            .statusCode(404);
    }

    @Test
    @DisplayName("인증 없이 주문하면 실패한다")
    void 인증_없이_주문하면_실패한다() {
        RestAssured.given()
            .contentType(ContentType.JSON)
            .body(Map.of("optionId", 1, "quantity", 1, "message", ""))
            .when().post("/api/orders")
            .then()
            .statusCode(400);
    }

    private String loginExistingMember(String email, String password) {
        return RestAssured.given()
            .contentType(ContentType.JSON)
            .body(Map.of("email", email, "password", password))
            .when().post("/api/members/login")
            .then()
            .statusCode(200)
            .extract().jsonPath().getString("token");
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

    private Long createProductAndOption(int price, int quantity) {
        return createProductAndOptionWithProductId(price, quantity)[1];
    }

    private Long[] createProductAndOptionWithProductId(int price, int quantity) {
        var suffix = UUID.randomUUID().toString().substring(0, 8);

        var categoryId = RestAssured.given()
            .contentType(ContentType.JSON)
            .body(Map.of(
                "name", "주문카테고리" + suffix,
                "color", "#000000",
                "imageUrl", "http://img.com/cat.jpg",
                "description", ""
            ))
            .when().post("/api/categories")
            .then()
            .statusCode(201)
            .extract().jsonPath().getLong("id");

        var productId = RestAssured.given()
            .contentType(ContentType.JSON)
            .body(Map.of(
                "name", "주문상품" + suffix,
                "price", price,
                "imageUrl", "http://img.com/prod.jpg",
                "categoryId", categoryId
            ))
            .when().post("/api/products")
            .then()
            .statusCode(201)
            .extract().jsonPath().getLong("id");

        var optionId = RestAssured.given()
            .contentType(ContentType.JSON)
            .body(Map.of("name", "주문옵션" + suffix, "quantity", quantity))
            .when().post("/api/products/" + productId + "/options")
            .then()
            .statusCode(201)
            .extract().jsonPath().getLong("id");

        return new Long[]{productId, optionId};
    }
}
