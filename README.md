# spring-gift-refactoring

## 리팩토링 기능 목록

### 0단계: 인수 테스트 작성 (리팩토링 전 현재 동작 고정)

리팩토링 전에 현재 동작을 검증하는 인수 테스트를 먼저 작성한다.
리팩토링 후에도 같은 테스트가 통과해야 작동이 보존된 것으로 판단한다.
상세 테스트 시나리오는 TEST_STRATEGY.md 참고.

#### 구현할 기능 목록

- [ ] 단위 테스트: MemberTest, OptionTest
- [ ] 단위 테스트: ProductNameValidatorTest, OptionNameValidatorTest
- [ ] 단위 테스트: JwtProviderTest
- [ ] 인수 테스트: CategoryAcceptanceTest
- [ ] 인수 테스트: MemberAcceptanceTest
- [ ] 인수 테스트: ProductAcceptanceTest
- [ ] 인수 테스트: OptionAcceptanceTest
- [ ] 인수 테스트: WishAcceptanceTest
- [ ] 인수 테스트: OrderAcceptanceTest

---

### 1단계: 코드 스타일 정리 (작동 변경 없음)

프로젝트 전반의 스타일 불일치를 찾아 일관되게 정리한다. 스타일 정리로 인해 작동이 바뀌지 않아야 한다.

#### 구현할 기능 목록

- [ ] **에러 메시지 언어 통일 → 한국어**
  - 현재 상태: 같은 프로젝트 내에서 영어/한국어 메시지가 혼용됨
  - 한국어로 통일하는 대상 (영어 → 한국어):
    - `Member.java:51` — `"Amount must be greater than zero."` → `"충전 금액은 1 이상이어야 합니다."`
    - `MemberController.java:36` — `"Email is already registered."` → `"이미 등록된 이메일입니다."`
    - `MemberController.java:47` — `"Invalid email or password."` → `"이메일 또는 비밀번호가 올바르지 않습니다."`
    - `MemberController.java:50` — `"Invalid email or password."` → `"이메일 또는 비밀번호가 올바르지 않습니다."`
    - `AdminMemberController.java:46` — `"Email is already registered."` → `"이미 등록된 이메일입니다."`
    - `AdminMemberController.java:57, 69, 81` — `"Member not found. id="` → `"회원을 찾을 수 없습니다. id="`
  - 이미 한국어인 메시지는 변경하지 않음 (14건)

- [ ] **HTTP 상태 코드 매직 넘버 → `HttpStatus` 상수로 통일**
  - 현재 상태: 일부는 `ResponseEntity.status(401)`, 일부는 `HttpStatus.CREATED` 사용
  - 변경 대상:
    - `OrderController.java:55, 77` — `status(401)` → `status(HttpStatus.UNAUTHORIZED)`
    - `WishController.java:45, 59, 87` — `status(401)` → `status(HttpStatus.UNAUTHORIZED)`
    - `WishController.java:96` — `status(403)` → `status(HttpStatus.FORBIDDEN)`
  - 총 6건, 2개 파일

- [ ] **가변 컬렉션 노출 방어적 복사 적용**
  - 현재 상태: Entity의 getter가 내부 컬렉션을 그대로 반환하여 외부에서 수정 가능
  - 변경 대상:
    - `Product.java` — `getOptions()`가 내부 `ArrayList`를 직접 반환
  - 변경 내용: `return options;` → `return Collections.unmodifiableList(options);`
  - 총 1건, 1개 파일

- [ ] **생성자 접근제어자 축소 (`public` → package-private)**
  - 현재 상태: 모든 Controller/Component 생성자가 `public`이나, 같은 패키지 내에서만 Spring이 인스턴스를 생성하므로 `public`이 불필요
  - 변경 대상 (11개 파일):
    - `AuthenticationResolver.java` — `public` → package-private
    - `JwtProvider.java` — `public` → package-private
    - `KakaoAuthController.java` — `public` → package-private
    - `KakaoLoginClient.java` — `public` → package-private
    - `CategoryController.java` — `public` → package-private
    - `MemberController.java` — `public` → package-private
    - `AdminMemberController.java` — `public` → package-private
    - `ProductController.java` — `public` → package-private
    - `AdminProductController.java` — `public` → package-private
    - `OptionController.java` — `public` → package-private
    - `OrderController.java` — `public` → package-private
    - `WishController.java` — `public` → package-private

#### 제외 항목 (이 단계에서 변경하지 않는 것)

- **엔티티 조회 패턴** (`orElse(null)` vs `orElseThrow()`)
  - 패턴 변경 시 예외 흐름이 달라져 작동이 바뀔 수 있음 → Service 추출 단계에서 함께 정리
- **FK 매핑 방식** (primitive `Long memberId` vs `@ManyToOne`)
  - 엔티티 관계 변경은 구조 변경에 해당 → 별도 단계에서 진행
- **JPA `@Column` 어노테이션 추가**
  - Flyway로 DDL 관리 중이라 실질 영향은 없으나, 엔티티 메타데이터 변경은 구조 변경으로 분류
- **NameValidator 코드 중복 통합**
  - 클래스 구조 변경이 필요 → Service 추출 단계에서 함께 정리

#### 구현 전략

1. 에러 메시지 언어 통일을 먼저 진행하고 커밋한다
2. HTTP 상태 코드 통일을 진행하고 커밋한다
3. 가변 컬렉션 노출 방어적 복사를 적용하고 커밋한다
4. 생성자 접근제어자를 축소하고 커밋한다
5. 각 커밋 후 `./gradlew build`로 컴파일 통과를 확인한다

#### 검증 방법

- `./gradlew build` 컴파일 통과
- 문자열 값, import만 변경되었는지 `git diff`로 확인 — 로직 변경이 포함되어 있으면 즉시 되돌린다

#### AI 도구 활용

- Claude Code를 활용하여 전체 소스 파일에서 에러 메시지와 HTTP 상태 코드 사용 패턴을 전수 조사함
- 각 변경이 작동에 영향을 주지 않는지 확인 (문자열 값만 변경, 반환 상태 코드 동일)

---

### 2단계: 불필요한 코드 제거 (작동 변경 없음)

> **원칙: 원작자의 설계 의도 보존**
> 미사용 코드라도 주석·TODO·설계 흔적이 있으면 원작자의 의도가 있는 것이다.
> 의도가 확인된 코드는 삭제하지 않고, 해당 기능을 구현할 단계에서 함께 정리한다.

#### 구현할 기능 목록

- ~~**OrderController — 미사용 WishRepository 제거**~~ → **제거하지 않음**
  - 원작자가 "주문 후 위시리스트 정리" 기능을 설계해둔 의도적 코드 (`// 6. cleanup wish`)
  - WishRepository와 주석을 원본 그대로 보존한다
  - 3단계 OrderService 추출 시 WishRepository도 함께 이동

- [ ] **불필요한 @Autowired 어노테이션 제거 (4개 파일)**
  - Spring 4.3+ 에서 생성자가 1개인 클래스는 `@Autowired` 없이 자동 주입됨
  - 대상 파일:
    - `AuthenticationResolver.java` — 생성자 1개
    - `JwtProvider.java` — 생성자 1개
    - `AdminMemberController.java` — 생성자 1개
    - `MemberController.java` — 생성자 1개
  - `@Autowired` 어노테이션과 미사용 import 함께 제거

#### 제외 항목 (삭제하지 않는 것)

- `MemberController.login()`의 `member.getPassword() == null` 체크
  - 카카오 OAuth 로그인 회원은 password가 null일 수 있어 방어 로직으로 유효함

#### 구현 전략

1. 불필요한 @Autowired를 제거하고 커밋한다
3. 각 커밋 후 `./gradlew build`로 컴파일 통과를 확인한다

#### 검증 방법

- `./gradlew build` 컴파일 통과
- `git diff`로 삭제만 발생했는지 확인 — 새로운 코드 추가가 포함되어 있으면 즉시 되돌린다

#### AI 도구 활용

- Claude Code를 활용하여 전체 소스 파일에서 미사용 코드를 탐색함
- 각 항목에 대해 실제 참조 여부를 grep으로 확인 후 삭제 대상 확정
- 삭제 전 근거 확인: 주변 주석/TODO 의도, 이후 단계와의 충돌 여부 검토

---

### 3단계: 서비스 계층 추출 (구조 변경, 작동 변경 없음)

Controller의 비즈니스 로직을 Service로 이동한다. Controller는 요청 검증과 위임만 담당하도록 얇게 만든다.
이 단계에서는 신규 기능을 추가하지 않는다.

#### 구현할 기능 목록

##### 3-1. 공통 인프라 구성

- [x] **커스텀 예외 클래스 생성** (`gift/common/`)
  - `NotFoundException` — 엔티티 조회 실패 시 (현재 `orElse(null)` + null 체크 → `orElseThrow()` 전환 기반)
  - `UnauthorizedException` — 인증 실패 시 (현재 `status(401)` 반환 패턴 대체)
  - `ForbiddenException` — 권한 없음 시 (현재 `status(403)` 반환 패턴 대체)
  - 모두 `RuntimeException` 상속, 메시지 파라미터 포함

- [x] **GlobalExceptionHandler 생성** (`gift/common/GlobalExceptionHandler.java`)
  - `@RestControllerAdvice`로 전역 예외 처리
  - `IllegalArgumentException` → `400 Bad Request` (기존 3개 컨트롤러의 `@ExceptionHandler` 통합)
  - `NotFoundException` → `404 Not Found`
  - `UnauthorizedException` → `401 Unauthorized`
  - `ForbiddenException` → `403 Forbidden`
  - 기존 컨트롤러별 `@ExceptionHandler` 메서드 제거: `ProductController`, `MemberController`, `OptionController`

- [x] **LoginMember 어노테이션 + ArgumentResolver 생성** (`gift/auth/`)
  - `@LoginMember` 어노테이션 — 컨트롤러 메서드 파라미터에 사용
  - `LoginMemberArgumentResolver` — `Authorization` 헤더에서 Member 추출, 실패 시 `UnauthorizedException` 던짐
  - `WebMvcConfigurer` 구현 클래스에 ArgumentResolver 등록
  - 적용 대상: `OrderController`, `WishController`의 인증 보일러플레이트 5회 제거

##### 3-2. CategoryService 추출

- [x] **CategoryService 생성** (`gift/category/CategoryService.java`)
  - 의존성: `CategoryRepository`
  - 메서드:
    - `List<CategoryResponse> getCategories()` — `@Transactional(readOnly = true)`
    - `CategoryResponse createCategory(CategoryRequest request)` — `@Transactional`
    - `CategoryResponse updateCategory(Long id, CategoryRequest request)` — `@Transactional`
    - `void deleteCategory(Long id)` — `@Transactional`
  - `CategoryController` 수정: Repository 의존 제거 → Service 의존으로 교체

##### 3-3. ProductService 추출

- [x] **ProductService 생성** (`gift/product/ProductService.java`)
  - 의존성: `ProductRepository`, `CategoryRepository`
  - 메서드:
    - `Page<ProductResponse> getProducts(Pageable pageable)` — `@Transactional(readOnly = true)`
    - `ProductResponse getProduct(Long id)` — `@Transactional(readOnly = true)`
    - `ProductResponse createProduct(ProductRequest request)` — `@Transactional`
      - 이름 검증 (`ProductNameValidator.validate`) 포함
      - 카테고리 조회 + 없으면 `NotFoundException`
    - `ProductResponse updateProduct(Long id, ProductRequest request)` — `@Transactional`
    - `void deleteProduct(Long id)` — `@Transactional`
  - `ProductController` 수정: Repository 의존 제거, `validateName()` 메서드 제거 → Service 위임
  - `AdminProductController` 수정: Repository 의존 제거 → Service 재사용
    - Admin 전용 메서드 필요 시 Service에 추가 (예: `getAllProducts()`, `getAllCategories()`)
    - 이름 검증은 Admin에서는 `allowKakao=true`이므로, Service에 별도 메서드 또는 파라미터로 구분

##### 3-4. MemberService 추출

- [x] **MemberService 생성** (`gift/member/MemberService.java`)
  - 의존성: `MemberRepository`, `JwtProvider`
  - 메서드:
    - `TokenResponse register(MemberRequest request)` — `@Transactional`
      - 이메일 중복 체크 + 회원 저장 + JWT 발급
    - `TokenResponse login(MemberRequest request)` — `@Transactional(readOnly = true)`
      - 회원 조회 + 비밀번호 검증 + JWT 발급
    - `List<Member> getAllMembers()` — `@Transactional(readOnly = true)`
    - `Member getMember(Long id)` — `@Transactional(readOnly = true)`
    - `void createMember(String email, String password)` — `@Transactional`
    - `void updateMember(Long id, String email, String password)` — `@Transactional`
    - `void chargePoint(Long id, int amount)` — `@Transactional`
    - `void deleteMember(Long id)` — `@Transactional`
  - `MemberController` 수정: Repository, JwtProvider 의존 제거 → Service 위임
  - `AdminMemberController` 수정: Repository 의존 제거 → Service 재사용

##### 3-5. OptionService 추출

- [x] **OptionService 생성** (`gift/option/OptionService.java`)
  - 의존성: `OptionRepository`, `ProductRepository`
  - 메서드:
    - `List<OptionResponse> getOptions(Long productId)` — `@Transactional(readOnly = true)`
      - 상품 존재 확인 + 옵션 목록 조회
    - `OptionResponse createOption(Long productId, OptionRequest request)` — `@Transactional`
      - 이름 검증 (`OptionNameValidator.validate`) + 상품 조회 + 중복 옵션명 체크 + 저장
    - `void deleteOption(Long productId, Long optionId)` — `@Transactional`
      - 상품 조회 + 최소 1개 옵션 보장 규칙 + 소속 확인 + 삭제
  - `OptionController` 수정: Repository 의존 제거, `validateName()` 제거 → Service 위임

##### 3-6. WishService 추출

- [x] **WishService 생성** (`gift/wish/WishService.java`)
  - 의존성: `WishRepository`, `ProductRepository`
  - 메서드:
    - `Page<WishResponse> getWishes(Long memberId, Pageable pageable)` — `@Transactional(readOnly = true)`
    - `WishResponse addWish(Long memberId, WishRequest request)` — `@Transactional`
      - 상품 조회 + 중복 위시 확인 (이미 존재 시 기존 반환) + 저장
    - `void removeWish(Long memberId, Long wishId)` — `@Transactional`
      - 위시 조회 + 소유권 검증 (`ForbiddenException`) + 삭제
  - `WishController` 수정: Repository 의존 제거, 인증 보일러플레이트 제거 (`@LoginMember` 적용)

##### 3-7. OrderService 추출 (가장 복잡)

- [x] **OrderService 생성** (`gift/order/OrderService.java`)
  - 의존성: `OrderRepository`, `OptionRepository`, `MemberRepository`, `WishRepository`, `KakaoMessageClient`
  - 메서드:
    - `Page<OrderResponse> getOrders(Long memberId, Pageable pageable)` — `@Transactional(readOnly = true)`
    - `OrderResponse createOrder(Member member, OrderRequest request)` — `@Transactional`
      - 옵션 조회 + 재고 차감 + 포인트 차감 + 주문 저장 — **반드시 하나의 트랜잭션**
      - `// TODO: 주문 완료 후 위시리스트에서 해당 상품 제거 (미구현)` — 원작자 설계 의도를 TODO로 보존, 이번 리팩토링에서는 구현하지 않음
      - 카카오 알림 전송은 트랜잭션 커밋 후 best-effort로 호출 (Service 내 private 메서드)
  - `OrderController` 수정: 6개 의존성 → Service + ArgumentResolver 2개로 축소, 인증 보일러플레이트 제거

##### 3-8. KakaoAuthService 추출

- [x] **KakaoAuthService 생성** (`gift/auth/KakaoAuthService.java`)
  - 의존성: `MemberRepository`, `JwtProvider`, `KakaoLoginClient`, `KakaoLoginProperties`
  - 메서드:
    - `String buildKakaoLoginUrl()` — 트랜잭션 불필요
    - `TokenResponse processCallback(String code)` — `@Transactional`
      - 카카오 토큰 교환 + 사용자 정보 조회 + 회원 생성/갱신 + JWT 발급
  - `KakaoAuthController` 수정: 4개 의존성 → Service 1개로 축소

#### 제외 항목 (이 단계에서 변경하지 않는 것)

- 비밀번호 해싱 (BCrypt 도입) — 작동이 변경됨
- FK 매핑 방식 변경 (`Long memberId` → `@ManyToOne`) — 엔티티 구조 변경
- NameValidator 통합 — 기능 변경 없이 그대로 Service에서 호출
- 옵션 수정(PUT) API 추가 — 신규 기능

#### 구현 전략

각 커밋은 독립적으로 빌드 가능해야 한다. 한 커밋에 구조 변경과 작동 변경을 섞지 않는다.

```
커밋 1:  커스텀 예외 클래스 3개 생성 (NotFoundException, UnauthorizedException, ForbiddenException)
커밋 2:  GlobalExceptionHandler 생성 + 기존 컨트롤러별 @ExceptionHandler 제거
커밋 3:  LoginMember 어노테이션 + ArgumentResolver + WebConfig 등록
커밋 4:  CategoryService 추출 + CategoryController 수정
커밋 5:  ProductService 추출 + ProductController 수정
커밋 6:  AdminProductController → ProductService 재사용으로 수정
커밋 7:  MemberService 추출 + MemberController 수정
커밋 8:  AdminMemberController → MemberService 재사용으로 수정
커밋 9:  OptionService 추출 + OptionController 수정
커밋 10: WishService 추출 + WishController 수정 (@LoginMember 적용)
커밋 11: OrderService 추출 + OrderController 수정 (@LoginMember 적용, @Transactional 적용)
커밋 12: KakaoAuthService 추출 + KakaoAuthController 수정
```

#### 검증 방법

각 커밋마다 아래를 반드시 수행한다.

1. **빌드 확인**: `./gradlew build` 컴파일 통과
2. **테스트 작성 및 통과**: 각 Service에 대해 단위 테스트를 작성한다
   - Service 추출 시, 해당 Service의 핵심 비즈니스 로직을 검증하는 테스트를 함께 작성한다
   - 최소 요구 사항: "변경 후 전체 테스트 통과"
   - 테스트 순서: Red (실패하는 테스트 작성) → Green (Service 구현으로 통과) → Refactor (Controller 정리)
3. **diff 확인**: `git diff`를 보고 커밋 의도를 30초 안에 설명할 수 없으면 더 쪼갠다
4. **의도하지 않은 변경 확인**: 신규 기능 추가, 작동 변경이 포함되어 있으면 즉시 되돌린다

#### 테스트 전략

현재 테스트가 0건이므로, Service 추출과 함께 테스트를 작성한다.

| Service | 테스트 파일 | 핵심 테스트 케이스 |
|---------|------------|-------------------|
| CategoryService | `CategoryServiceTest.java` | 생성, 조회, 수정, 삭제 + 존재하지 않는 ID 예외 |
| ProductService | `ProductServiceTest.java` | 생성(이름 검증 포함), 조회, 수정, 삭제 + 카테고리 없음 예외 |
| MemberService | `MemberServiceTest.java` | 회원가입(중복 이메일 예외), 로그인(비밀번호 불일치 예외), 포인트 충전/차감 |
| OptionService | `OptionServiceTest.java` | 생성(중복 옵션명 예외), 삭제(최소 1개 보장 예외) |
| WishService | `WishServiceTest.java` | 추가(중복 시 기존 반환), 삭제(소유권 검증) |
| OrderService | `OrderServiceTest.java` | 주문 생성(재고 차감 + 포인트 차감 원자성), 포인트 부족 예외, 재고 부족 예외 |
| KakaoAuthService | `KakaoAuthServiceTest.java` | 콜백 처리(신규 회원 자동 가입, 기존 회원 토큰 갱신) |

#### 리팩토링 전후 의존 관계 비교

**리팩토링 전** (Controller → Repository 직접 참조)
```
OrderController → OrderRepository, OptionRepository, WishRepository,
                   MemberRepository, AuthenticationResolver, KakaoMessageClient
```

**리팩토링 후** (Controller → Service 위임)
```
OrderController → OrderService, (LoginMemberArgumentResolver가 인증 처리)
OrderService    → OrderRepository, OptionRepository, MemberRepository, WishRepository, KakaoMessageClient
```

#### 생성되는 파일 목록

| 파일 | 유형 |
|------|------|
| `gift/common/NotFoundException.java` | 커스텀 예외 |
| `gift/common/UnauthorizedException.java` | 커스텀 예외 |
| `gift/common/ForbiddenException.java` | 커스텀 예외 |
| `gift/common/GlobalExceptionHandler.java` | 전역 예외 처리 |
| `gift/auth/LoginMember.java` | 어노테이션 |
| `gift/auth/LoginMemberArgumentResolver.java` | 인증 처리 |
| `gift/config/WebConfig.java` | MVC 설정 |
| `gift/category/CategoryService.java` | 서비스 |
| `gift/product/ProductService.java` | 서비스 |
| `gift/member/MemberService.java` | 서비스 |
| `gift/option/OptionService.java` | 서비스 |
| `gift/wish/WishService.java` | 서비스 |
| `gift/order/OrderService.java` | 서비스 |
| `gift/auth/KakaoAuthService.java` | 서비스 |

#### 수정되는 파일 목록

| 파일 | 변경 내용 |
|------|-----------|
| `gift/product/ProductController.java` | Repository → Service 위임, `@ExceptionHandler` 제거, `validateName()` 제거 |
| `gift/product/AdminProductController.java` | Repository → Service 위임 |
| `gift/category/CategoryController.java` | Repository → Service 위임 |
| `gift/member/MemberController.java` | Repository/JwtProvider → Service 위임, `@ExceptionHandler` 제거 |
| `gift/member/AdminMemberController.java` | Repository → Service 위임 |
| `gift/option/OptionController.java` | Repository → Service 위임, `@ExceptionHandler` 제거, `validateName()` 제거 |
| `gift/order/OrderController.java` | 6개 의존성 → Service 1개, `@LoginMember` 적용 |
| `gift/wish/WishController.java` | Repository → Service 위임, `@LoginMember` 적용 |
| `gift/auth/KakaoAuthController.java` | 4개 의존성 → Service 1개 |

#### AI 도구 활용

- Claude Code를 활용하여 각 Controller의 비즈니스 로직을 분석하고 Service 메서드 시그니처를 설계함
- 각 Controller 메서드의 코드를 "Controller 역할"과 "Service 역할"로 분류하여 이동 대상 확정
- `@Transactional` 필요 여부를 트랜잭션 범위 분석으로 결정
- 횡단 관심사(인증 체크, 예외 처리) 패턴을 공통 인프라로 추출하는 설계를 수행