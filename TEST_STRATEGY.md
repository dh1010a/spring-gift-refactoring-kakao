# 테스트 전략

## 목적

리팩토링의 안전망으로서 테스트를 **리팩토링 전에 먼저** 작성한다.
현재 테스트가 0건이므로, 인수 테스트로 현재 동작을 고정하고,
리팩토링 후에도 같은 테스트가 통과해야 작동이 보존된 것으로 판단한다.

## 테스트 작성 순서

```
0단계: 인수 테스트 작성 (리팩토링 전, 현재 동작 고정)
  ↓
1단계: 코드 스타일 정리 → 인수 테스트 Green 확인
  ↓
2단계: 불필요한 코드 제거 → 인수 테스트 Green 확인
  ↓
3단계: Service 추출 → 인수 테스트 Green 확인 + Service 단위 테스트 추가
```

---

## 0단계: 인수 테스트

`@SpringBootTest` + `MockMvc`로 실제 HTTP 요청/응답을 검증한다.
사용자 시나리오 흐름대로 작성하며, 외부 API(Kakao)만 Mock 처리한다.

### 공통 설정

- `@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)`
- **RestAssured** 기반 HTTP 요청/응답 검증 (실제 서버 기동)
- DB: H2 인메모리 (실제 JPA + Flyway 마이그레이션 사용)
- Mock 대상: `KakaoMessageClient`, `KakaoLoginClient` (`@MockBean`)
- 테스트 격리: `@Transactional` 사용하지 않음 (RestAssured는 별도 스레드에서 요청하므로 롤백 불가)
  → 각 테스트에서 필요한 데이터를 API 호출로 직접 생성하고, `@BeforeEach`에서 DB 초기화

### 인증 헬퍼

인증이 필요한 테스트에서 반복되는 회원가입 + 토큰 발급을 헬퍼 메서드로 추출한다.

```java
// 회원가입 후 JWT 토큰 반환
private String registerAndGetToken(String email, String password) {
    return RestAssured.given()
        .contentType(ContentType.JSON)
        .body(Map.of("email", email, "password", password))
        .when().post("/api/members/register")
        .then().extract().jsonPath().getString("token");
}
```

---

### 시나리오 1: 카테고리 관리

| 테스트 파일 | `CategoryAcceptanceTest.java` |
|-----------|------------------------------|
| 패키지 | `gift.category` |

| 테스트 케이스 | 시나리오 | 검증 |
|-------------|---------|------|
| `카테고리를_생성한다` | POST로 카테고리 생성 → GET 목록에서 확인 | 201, 목록에 포함 |
| `카테고리를_수정한다` | 카테고리 생성 → PUT으로 이름 변경 → GET 목록에서 변경 확인 | 200, 이름 변경 반영 |
| `카테고리를_삭제한다` | 카테고리 생성 → DELETE → GET 목록에서 제외 확인 | 204, 목록에서 제거 |
| `카테고리_생성시_이름이_비어있으면_실패한다` | name 빈 값으로 POST | 400 |
| `존재하지_않는_카테고리를_수정하면_실패한다` | 없는 ID로 PUT | 404 |

---

### 시나리오 2: 회원 인증

| 테스트 파일 | `MemberAcceptanceTest.java` |
|-----------|----------------------------|
| 패키지 | `gift.member` |

| 테스트 케이스 | 시나리오 | 검증 |
|-------------|---------|------|
| `회원가입하고_로그인한다` | 회원가입 → 같은 이메일/비밀번호로 로그인 | 201 + 토큰, 200 + 토큰 |
| `회원가입시_이메일이_중복이면_실패한다` | 회원가입 → 같은 이메일로 재가입 | 400 |
| `회원가입시_이메일_형식이_잘못되면_실패한다` | 잘못된 이메일 형식으로 가입 | 400 |
| `로그인시_존재하지_않는_이메일이면_실패한다` | 미등록 이메일로 로그인 | 400 |
| `로그인시_비밀번호가_틀리면_실패한다` | 회원가입 → 틀린 비밀번호로 로그인 | 400 |

---

### 시나리오 3: 상품 관리

| 테스트 파일 | `ProductAcceptanceTest.java` |
|-----------|------------------------------|
| 패키지 | `gift.product` |

| 테스트 케이스 | 시나리오 | 검증 |
|-------------|---------|------|
| `상품을_생성하고_조회한다` | 카테고리 생성 → 상품 생성 → 단건 조회 | 201, 200 + 상품 정보 |
| `상품_목록을_페이지네이션으로_조회한다` | 카테고리 생성 → 상품 3개 생성 → 목록 조회 | 200 + page 응답 |
| `상품을_수정한다` | 카테고리 + 상품 생성 → PUT으로 이름/가격 변경 → 단건 조회 확인 | 200, 변경 반영 |
| `상품을_삭제한다` | 카테고리 + 상품 생성 → DELETE → 단건 조회 시 404 | 204, 404 |
| `상품_이름에_카카오가_포함되면_실패한다` | 카테고리 생성 → 이름에 "카카오" 포함 상품 생성 | 400 |
| `상품_이름이_15자를_초과하면_실패한다` | 카테고리 생성 → 16자 이름으로 상품 생성 | 400 |
| `존재하지_않는_카테고리로_상품을_생성하면_실패한다` | 없는 categoryId로 상품 생성 | 404 |
| `존재하지_않는_상품을_조회하면_실패한다` | 없는 ID로 단건 조회 | 404 |

---

### 시나리오 4: 옵션 관리

| 테스트 파일 | `OptionAcceptanceTest.java` |
|-----------|----------------------------|
| 패키지 | `gift.option` |

**사전 조건:** 카테고리 + 상품이 미리 생성되어 있어야 함.

| 테스트 케이스 | 시나리오 | 검증 |
|-------------|---------|------|
| `옵션을_추가하고_목록을_조회한다` | 옵션 생성 → 목록 조회에서 확인 | 201, 목록에 포함 |
| `옵션을_삭제한다` | 옵션 2개 생성 → 1개 삭제 → 목록에서 제외 확인 | 204, 목록에서 제거 |
| `마지막_옵션은_삭제할_수_없다` | 옵션 1개만 존재 → 삭제 시도 | 400 |
| `같은_상품에_동일한_옵션명을_추가하면_실패한다` | 옵션 생성 → 같은 이름으로 재생성 | 400 |
| `존재하지_않는_상품에_옵션을_추가하면_실패한다` | 없는 productId로 옵션 생성 | 404 |

---

### 시나리오 5: 위시리스트

| 테스트 파일 | `WishAcceptanceTest.java` |
|-----------|--------------------------|
| 패키지 | `gift.wish` |

**사전 조건:** 회원가입 + 토큰 발급, 카테고리 + 상품 생성.

| 테스트 케이스 | 시나리오 | 검증 |
|-------------|---------|------|
| `위시리스트에_상품을_추가하고_조회한다` | 상품 추가 → 목록 조회에서 확인 | 201, 목록에 포함 |
| `같은_상품을_다시_추가하면_기존_위시를_반환한다` | 상품 추가 → 같은 상품 재추가 | 200 + 기존 위시 (id 동일) |
| `위시리스트에서_삭제한다` | 상품 추가 → 삭제 → 목록에서 제외 확인 | 204, 목록에서 제거 |
| `다른_회원의_위시를_삭제하면_실패한다` | 회원A가 추가 → 회원B가 삭제 시도 | 403 |
| `존재하지_않는_상품을_추가하면_실패한다` | 없는 productId로 추가 | 404 |
| `인증_없이_위시리스트를_조회하면_실패한다` | Authorization 헤더 없이 GET | 401 |
| `잘못된_토큰으로_요청하면_실패한다` | 변조된 토큰으로 GET | 401 |

---

### 시나리오 6: 주문

| 테스트 파일 | `OrderAcceptanceTest.java` |
|-----------|---------------------------|
| 패키지 | `gift.order` |

**사전 조건:** 회원가입 + 포인트 충전, 카테고리 + 상품 + 옵션 생성.
`KakaoMessageClient`는 `@MockBean`으로 Mock 처리.

| 테스트 케이스 | 시나리오 | 검증 |
|-------------|---------|------|
| `주문을_생성하고_조회한다` | 주문 생성 → 주문 목록 조회에서 확인 | 201, 목록에 포함 |
| `주문_생성시_재고가_차감된다` | 재고 10 옵션 → 3개 주문 → 옵션 조회 시 재고 7 확인 | 재고 10→7 |
| `주문_생성시_포인트가_차감된다` | 포인트 10000 회원 → 3000원 주문 → 포인트 7000 확인 | 포인트 10000→7000 |
| `재고보다_많은_수량을_주문하면_실패한다` | 재고 5 옵션 → 10개 주문 | 예외 발생 |
| `포인트가_부족하면_주문에_실패한다` | 포인트 1000 회원 → 5000원 주문 | 예외 발생 |
| `존재하지_않는_옵션으로_주문하면_실패한다` | 없는 optionId로 주문 | 404 |
| `인증_없이_주문하면_실패한다` | Authorization 헤더 없이 POST | 401 |

---

## 단위 테스트 (인수 테스트와 함께 작성)

인수 테스트에서 커버하기 어려운 엔티티 내부 로직, Validator, JWT 처리를 별도로 검증한다.

### Member 엔티티 (`MemberTest.java`)

| 테스트 케이스 | 검증 |
|-------------|------|
| `chargePoint_양수금액_포인트증가` | 양수 충전 시 포인트 증가 |
| `chargePoint_0이하_예외` | 0 또는 음수 시 IllegalArgumentException |
| `deductPoint_정상_차감` | 잔액 충분할 때 차감 |
| `deductPoint_잔액부족_예외` | 잔액 초과 시 IllegalArgumentException |
| `deductPoint_0이하_예외` | 0 또는 음수 시 IllegalArgumentException |

### Option 엔티티 (`OptionTest.java`)

| 테스트 케이스 | 검증 |
|-------------|------|
| `subtractQuantity_정상_차감` | 재고 충분할 때 차감 |
| `subtractQuantity_재고부족_예외` | 재고 초과 시 IllegalArgumentException |

### ProductNameValidator (`ProductNameValidatorTest.java`)

| 테스트 케이스 | 검증 |
|-------------|------|
| `정상_이름_통과` | 허용 문자 조합 통과 |
| `15자_초과_실패` | 16자 이상 에러 |
| `허용되지_않은_특수문자_실패` | `!`, `@`, `#` 등 에러 |
| `카카오_포함_기본_실패` | "카카오상품" 에러 |
| `카카오_포함_allowKakao_통과` | allowKakao=true 시 통과 |
| `빈_문자열_실패` | `""` 또는 `null` 에러 |

### OptionNameValidator (`OptionNameValidatorTest.java`)

| 테스트 케이스 | 검증 |
|-------------|------|
| `정상_이름_통과` | 허용 문자 조합 통과 |
| `50자_초과_실패` | 51자 이상 에러 |
| `허용되지_않은_특수문자_실패` | 사용 불가 문자 에러 |
| `빈_문자열_실패` | `""` 또는 `null` 에러 |

### JwtProvider (`JwtProviderTest.java`)

| 테스트 케이스 | 검증 |
|-------------|------|
| `토큰_생성_및_이메일_추출` | 생성한 토큰에서 이메일 추출 |
| `만료된_토큰_예외` | 만료 토큰 파싱 시 예외 |
| `잘못된_토큰_예외` | 변조 토큰 파싱 시 예외 |

---

## 커밋 순서 (0단계)

```
커밋 1: 단위 테스트 — MemberTest, OptionTest
커밋 2: 단위 테스트 — ProductNameValidatorTest, OptionNameValidatorTest
커밋 3: 단위 테스트 — JwtProviderTest
커밋 4: 인수 테스트 — CategoryAcceptanceTest
커밋 5: 인수 테스트 — MemberAcceptanceTest
커밋 6: 인수 테스트 — ProductAcceptanceTest
커밋 7: 인수 테스트 — OptionAcceptanceTest
커밋 8: 인수 테스트 — WishAcceptanceTest
커밋 9: 인수 테스트 — OrderAcceptanceTest
```

---

## Mock 처리 대상

| 대상 | Mock 방식 | 이유 |
|------|----------|------|
| `KakaoMessageClient` | `@MockBean` | 카카오 Talk API 호출 차단 |
| `KakaoLoginClient` | `@MockBean` | 카카오 OAuth API 호출 차단 |

---

## 테스트 파일 목록

### 0단계에서 생성

| 파일 경로 | 유형 |
|----------|------|
| `src/test/java/gift/member/MemberTest.java` | 단위 |
| `src/test/java/gift/option/OptionTest.java` | 단위 |
| `src/test/java/gift/product/ProductNameValidatorTest.java` | 단위 |
| `src/test/java/gift/option/OptionNameValidatorTest.java` | 단위 |
| `src/test/java/gift/auth/JwtProviderTest.java` | 단위 |
| `src/test/java/gift/category/CategoryAcceptanceTest.java` | 인수 |
| `src/test/java/gift/product/ProductAcceptanceTest.java` | 인수 |
| `src/test/java/gift/member/MemberAcceptanceTest.java` | 인수 |
| `src/test/java/gift/option/OptionAcceptanceTest.java` | 인수 |
| `src/test/java/gift/wish/WishAcceptanceTest.java` | 인수 |
| `src/test/java/gift/order/OrderAcceptanceTest.java` | 인수 |

### 3단계에서 생성

| 파일 경로 | 유형 |
|----------|------|
| `src/test/java/gift/category/CategoryServiceTest.java` | 단위 |
| `src/test/java/gift/product/ProductServiceTest.java` | 단위 |
| `src/test/java/gift/member/MemberServiceTest.java` | 단위 |
| `src/test/java/gift/option/OptionServiceTest.java` | 단위 |
| `src/test/java/gift/wish/WishServiceTest.java` | 단위 |
| `src/test/java/gift/order/OrderServiceTest.java` | 단위 |
| `src/test/java/gift/auth/KakaoAuthServiceTest.java` | 단위 |

---

## 검증 명령어

```bash
# 전체 테스트 실행
./gradlew test

# 특정 테스트 클래스 실행
./gradlew test --tests "gift.category.CategoryAcceptanceTest"

# 테스트 결과 리포트 확인
open build/reports/tests/test/index.html
```
