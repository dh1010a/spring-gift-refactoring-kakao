# 코드 스멜 (Bad Smell) 분석 보고서 — 유형별 분류

---

## 1. 안티 패턴 (Anti-Pattern)

> 소프트웨어 설계 원칙(SRP, DIP 등)에 위배되는 구조적 문제. 리팩토링 시 우선적으로 해결해야 한다.

### 1-1. Fat Controller / Missing Service Layer — 전체 도메인
모든 도메인에 Service 계층이 없다. 비즈니스 로직이 Controller에 직접 작성되어 있어 SRP(단일 책임 원칙)를 위반한다.

| 도메인 | 파일 | 비즈니스 로직 내용 |
|--------|------|-------------------|
| auth | `KakaoAuthController.java:55~68` | OAuth 토큰 교환 → 회원 조회/생성 → JWT 발급 |
| category | `CategoryController.java` | CRUD 전체 |
| member | `MemberController.java` | 회원가입, 로그인 검증, JWT 발급 |
| option | `OptionController.java` | 중복 옵션명 검증, 최소 1개 보장, 이름 유효성 검사 |
| **order** | **`OrderController.java:69~102`** | **인증 → 재고 차감 → 포인트 차감 → 주문 저장 → 카카오 알림 (7가지 책임, 가장 심각)** |
| product | `ProductController.java`, `AdminProductController.java` | CRUD + 이름 검증 |
| wish | `WishController.java` | 인증 확인, 중복 체크, 소유권 검증 |

### 1-2. Tight Coupling — 도메인 간 Repository 직접 참조
Controller가 자기 도메인이 아닌 다른 도메인의 Repository를 직접 의존한다. 도메인 경계가 무너져 있다.

| 파일 | 참조하는 외부 Repository |
|------|------------------------|
| `KakaoAuthController.java:25` | `MemberRepository` (auth → member) |
| `ProductController.java:26` | `CategoryRepository` (product → category) |
| `AdminProductController.java:20` | `CategoryRepository` (product → category) |
| `OptionController.java:28` | `ProductRepository` (option → product) |
| `OrderController.java:24~29` | `OptionRepository`, `WishRepository`, `MemberRepository` (order → 3개 도메인) |
| `WishController.java:24` | `ProductRepository` (wish → product) |

### 1-3. 트랜잭션 관리 누락 — auth, order, option
여러 DB 조작이 `@Transactional` 없이 실행되어 데이터 정합성이 깨질 수 있다.

**[order — 가장 심각]** `OrderController.java:86~96`
```java
option.subtractQuantity(request.quantity());   // 재고 차감
optionRepository.save(option);

var price = option.getProduct().getPrice() * request.quantity();
member.deductPoint(price);                     // 포인트 차감
memberRepository.save(member);

var saved = orderRepository.save(...);         // 주문 저장
```
- 포인트 차감 후 주문 저장에 실패하면, 포인트만 빠져나가고 주문은 생성되지 않는다.

**[auth]** `KakaoAuthController.java:61~64`
- `findByEmail` → `updateKakaoAccessToken` → `save` 과정이 트랜잭션으로 묶이지 않는다.

**[option]** `OptionController.java:69~91`
- 옵션 개수 확인 → 삭제가 원자적이지 않아 동시 요청 시 race condition 가능성이 있다.

### 1-4. 예외를 삼키고 null 반환 — auth
**파일:** `AuthenticationResolver.java:25~32`
```java
public Member extractMember(String authorization) {
    try {
        final String token = authorization.replace("Bearer ", "");
        final String email = jwtProvider.getEmail(token);
        return memberRepository.findByEmail(email).orElse(null);
    } catch (Exception e) {
        return null;   // 모든 예외 무시
    }
}
```
- 토큰 위변조, 만료, 형식 오류 등 원인이 전혀 구분되지 않는다. 디버깅이 불가능하다.
- 호출하는 쪽에서 매번 `if (member == null)` 보일러플레이트가 필요하다.

### 1-5. 카카오 메시지 전송 실패 무시 — order
**파일:** `OrderController.java:108~113`
```java
try {
    kakaoMessageClient.sendToMe(member.getKakaoAccessToken(), order, product);
} catch (Exception ignored) {
}
```
- 모든 예외를 삼키고 로깅조차 없다. 알림 전송 실패를 전혀 추적할 수 없다.

---

## 2. 코드 중복 (Duplication)

> 동일하거나 거의 동일한 코드가 여러 곳에 반복되는 문제. Service 추출 또는 공통 모듈로 해결한다.

### 2-1. 인증 체크 보일러플레이트 — order, wish (총 5회)
```java
var member = authenticationResolver.extractMember(authorization);
if (member == null) {
    return ResponseEntity.status(401).build();
}
```
| 파일 | 위치 |
|------|------|
| `OrderController.java` | 53~56, 75~78 |
| `WishController.java` | 43~46, 57~60, 85~88 |

**제안:** `HandlerMethodArgumentResolver` 또는 인터셉터/필터로 공통화한다.

### 2-2. @ExceptionHandler 중복 — member, product, option (총 3회)
```java
@ExceptionHandler(IllegalArgumentException.class)
public ResponseEntity<String> handleIllegalArgument(IllegalArgumentException e) {
    return ResponseEntity.badRequest().body(e.getMessage());
}
```
| 파일 |
|------|
| `MemberController.java:57~60` |
| `ProductController.java:97~100` |
| `OptionController.java:100~103` |

**제안:** `@ControllerAdvice` 클래스로 통합한다.

### 2-3. orElse(null) + null 체크 반복 — category, product, option, wish
```java
Xxx xxx = xxxRepository.findById(id).orElse(null);
if (xxx == null) {
    return ResponseEntity.notFound().build();
}
```
| 파일 | 반복 횟수 |
|------|----------|
| `CategoryController.java` | 1회 (46~48) |
| `ProductController.java` | 3회 (41~43, 52~54, 74~76) |
| `OptionController.java` | 4회 (37~39, 54~56, 74~76, 84~86) |
| `WishController.java` | 2회 (63~65, 90~92) |

**제안:** `orElseThrow()` + 커스텀 예외로 통일한다.

### 2-4. findById + orElseThrow 반복 — member
**파일:** `AdminMemberController.java:56~57, 68~69, 80~81`
```java
final Member member = memberRepository.findById(id)
    .orElseThrow(() -> new IllegalArgumentException("Member not found. id=" + id));
```
- 동일한 코드가 3번 반복된다. private 메서드 또는 Service로 추출해야 한다.

### 2-5. NameValidator 코드 중복 — option, product
**파일:** `OptionNameValidator.java`, `ProductNameValidator.java`
- 구조가 거의 동일하고, 허용 문자 정규식도 완전히 같다:
```java
// 두 파일 모두 동일한 패턴
Pattern.compile("^[a-zA-Z0-9가-힣ㄱ-ㅎㅏ-ㅣ ()\\[\\]+\\-&/_]*$");
```
- 차이점은 최대 길이(50 vs 15)와 "카카오" 제한 여부뿐이다.

**제안:** 공통 `NameValidator` 유틸리티로 통합하고, 최대 길이와 추가 규칙을 파라미터로 받는다.

### 2-6. AdminProductController의 폼 데이터 세팅 중복 — product
**파일:** `AdminProductController.java:100~132`
- `populateNewForm()`과 `populateEditForm()`이 거의 동일한 `model.addAttribute` 호출을 반복한다.

---

## 3. 보안 취약점 (Security Issue)

> 운영 환경에서 반드시 해결해야 하는 보안 관련 문제.

### 3-1. 비밀번호 평문 저장 — member [치명적]
**파일:** `Member.java:31~33`, `MemberController.java:39`, `AdminMemberController.java:50, 70`
```java
// 회원가입 시 평문 그대로 저장
final Member member = memberRepository.save(new Member(request.email(), request.password()));

// 관리자 페이지에서도 동일
memberRepository.save(new Member(email, password));
member.update(email, password);
```
- BCrypt 등 해싱이 전혀 없다.

### 3-2. 비밀번호 평문 비교 — member [치명적]
**파일:** `MemberController.java:49`
```java
if (member.getPassword() == null || !member.getPassword().equals(request.password())) {
```
- `String.equals()`로 평문 비교한다.

### 3-3. 카카오 액세스 토큰 평문 저장 — member
**파일:** `Member.java:24, 45~47`
```java
private String kakaoAccessToken;

public void updateKakaoAccessToken(String kakaoAccessToken) {
    this.kakaoAccessToken = kakaoAccessToken;
}
```
- 외부 OAuth 액세스 토큰이 암호화 없이 DB에 평문 저장된다.

---

## 4. 불필요한 코드 (Dead Code / Redundant Code)

> 실제로 사용되지 않거나, 이미 다른 곳에서 처리되어 불필요한 코드.

### 4-1. 사용되지 않는 WishRepository 주입 — order
**파일:** `OrderController.java:26, 8`
```java
private final WishRepository wishRepository;       // 주입만 받고 사용하지 않음
```
- 주석 `// 6. cleanup wish`만 있고 실제 구현이 없다. Dead dependency이다.

### 4-2. 이중 유효성 검사 — option
**파일:** `OptionRequest.java:8` + `OptionController.java:52`
- `OptionRequest`에 `@NotBlank`가 있는데, `OptionNameValidator.validate()`에서 null/blank 검사를 또 수행한다.
- Jakarta Validation이 먼저 실행되므로 Validator의 null/blank 체크는 불필요하다.

---

## 5. 스타일 불일치 (Inconsistency)

> 프로젝트 내에서 동일한 패턴이 일관적이지 않은 문제. 가독성과 유지보수성을 떨어뜨린다.

### 5-1. 엔티티 조회 패턴 불일치 — 전체
같은 프로젝트 내에서 두 가지 패턴이 혼용된다:

| 패턴 | 사용 위치 |
|------|-----------|
| `orElse(null)` + `if (x == null)` | `CategoryController`, `ProductController`, `OptionController`, `WishController` |
| `orElseThrow(() -> ...)` | `AdminMemberController` |

### 5-2. 에러 메시지 언어 혼용 — member
**파일:** `Member.java`
```java
// chargePoint() — 영어
"Amount must be greater than zero."

// deductPoint() — 한국어
"차감 금액은 1 이상이어야 합니다."
```
- 같은 엔티티 내에서 에러 메시지 언어가 섞여 있다.

### 5-3. FK 매핑 방식 불일치 — order, wish
같은 엔티티 내에서 연관 관계 매핑 방식이 다르다:

| 엔티티 | `@ManyToOne` 참조 | primitive FK |
|--------|-------------------|-------------|
| `Order.java` | `Option option` | `Long memberId` |
| `Wish.java` | `Product product` | `Long memberId` |

### 5-4. API vs Admin 검증 규칙 불일치 — product
**파일:** `ProductController.java:91` vs `AdminProductController.java:47`
```java
// API — "카카오" 금지
ProductNameValidator.validate(name);           // allowKakao = false

// Admin — "카카오" 허용
ProductNameValidator.validate(name, true);     // allowKakao = true
```
- 의도적일 수 있으나, Service 계층 없이 컨트롤러에 흩어져 있어 파악이 어렵다.

### 5-5. HTTP 상태 코드 표기 불일치 — order, wish
```java
// 매직 넘버 사용
return ResponseEntity.status(401).build();     // OrderController, WishController

// enum 사용
ResponseEntity.status(HttpStatus.CREATED)      // MemberController
```

### 5-6. Entity JPA 제약 조건 불일치 — product vs option
| 엔티티 | `@Column` 제약 |
|--------|---------------|
| `Option.java` | `@Column(name = "name", length = 50, nullable = false)` 명시 |
| `Product.java` | `@Column` 없음, 제약 미지정 |
| `Category.java` | `@Column` 없음, 제약 미지정 |

---

## 6. 매직 값 (Magic Value)

> 의미를 알 수 없는 하드코딩된 문자열이나 숫자.

### 6-1. "Bearer " 문자열 하드코딩
| 파일 | 위치 |
|------|------|
| `AuthenticationResolver.java:27` | `authorization.replace("Bearer ", "")` |
| `KakaoLoginClient.java:24` | (동일 패턴) |

### 6-2. 외부 API URL 하드코딩 — auth, order
| 파일 | URL |
|------|-----|
| `KakaoLoginClient.java:28` | `https://kauth.kakao.com/oauth/token` |
| `KakaoLoginClient.java:37` | `https://kapi.kakao.com/v2/user/me` |
| `KakaoMessageClient.java` | `https://kapi.kakao.com/v2/api/talk/memo/default/send` |

**제안:** `KakaoLoginProperties` 또는 별도 상수 클래스로 관리한다.

### 6-3. HTTP 상태 코드 매직 넘버 — order, wish
```java
return ResponseEntity.status(401).build();   // OrderController:55,77 / WishController
return ResponseEntity.status(403).build();   // WishController:97
```
**제안:** `HttpStatus.UNAUTHORIZED`, `HttpStatus.FORBIDDEN`을 사용한다.

---

## 7. 누락된 기능 / 방어 로직 부재 (Missing Logic)

> 있어야 하지만 빠져있는 로직.

### 7-1. 삭제 시 존재 여부 미확인 — category, product
**파일:** `CategoryController.java:57~60`, `ProductController.java:84~88`
```java
@DeleteMapping("/{id}")
public ResponseEntity<Void> deleteCategory(@PathVariable Long id) {
    categoryRepository.deleteById(id);       // 없는 ID여도 204 반환
    return ResponseEntity.noContent().build();
}
```
- 존재하지 않는 ID에 대해서도 예외 없이 204를 반환한다.
- 연관 데이터(카테고리 → 상품)가 있을 때 FK 제약 위반 가능성이 있다.

### 7-2. 옵션 수정(PUT) API 누락 — option
**파일:** `OptionController.java`
- GET, POST, DELETE는 있으나 PUT(수정)이 없다. 옵션 이름이나 수량 변경이 불가능하다.

### 7-3. Entity 도메인 검증 누락 — category, product
**파일:** `Category.java`, `Product.java`
- 엔티티 생성자와 `update()` 메서드에서 null/빈 값 검증이 없다. DTO의 `@Valid`에만 의존한다.

### 7-4. ProductResponse NPE 가능성 — product
**파일:** `ProductResponse.java:16`
```java
product.getCategory().getId()    // category가 null이면 NPE
```

### 7-5. 위시리스트 삭제 미구현 — order
**파일:** `OrderController.java:66`
- 주석 `// 6. cleanup wish`만 있고 실제 코드가 없다. 주문 완료 시 위시리스트에서 해당 상품을 제거하는 로직이 빠져 있다.

### 7-6. JSON 직접 문자열 생성 — order
**파일:** `KakaoMessageClient.java:36~49`
```java
return """
    {
        "object_type": "text",
        "text": "... %s (%s)\\n수량: %d개\\n금액: %s원%s",
        ...
    }
    """.formatted(...);
```
- `ObjectMapper`나 DTO 직렬화 대신 문자열 포맷팅으로 JSON을 생성한다. 이스케이프 오류 가능성이 있다.

### 7-7. MemberRequest를 등록/로그인에 공용 사용 — member
**파일:** `MemberRequest.java`
- 회원가입과 로그인의 요구사항이 다를 수 있는데, 하나의 DTO로 모두 처리한다.
- **제안:** `RegisterRequest`와 `LoginRequest`로 분리한다.

---

## 요약 매트릭스

| 유형 | 건수 | 심각도 | 해당 도메인 |
|------|------|--------|------------|
| **안티 패턴** | 5건 | 높음 | 전체 |
| **코드 중복** | 6건 | 중간 | 전체 |
| **보안 취약점** | 3건 | 치명적 | member, auth |
| **불필요한 코드** | 2건 | 낮음 | order, option |
| **스타일 불일치** | 6건 | 낮음 | 전체 |
| **매직 값** | 3건 | 낮음 | auth, order, wish |
| **누락된 기능** | 7건 | 중간 | category, product, option, order, member |

### 리팩토링 우선순위 제안

```
1순위 (구조 변경 없이 즉시 수정 가능)
  └─ 스타일 불일치 통일, 매직 값 상수화, 불필요한 코드 제거

2순위 (Service 계층 추출과 함께 해결)
  └─ 안티 패턴 해소, 코드 중복 제거, 누락 로직 추가

3순위 (별도 작업으로 진행)
  └─ 보안 취약점 (BCrypt 도입, 토큰 암호화)
```
