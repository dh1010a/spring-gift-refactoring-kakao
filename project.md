# Spring Gift Refactoring (Kakao) - 프로젝트 문서

## 1. 프로젝트 개요

| 항목 | 내용 |
|------|------|
| **프로젝트명** | spring-gift-refactoring-kakao |
| **유형** | Spring Boot 기반 선물 관리 및 주문 플랫폼 |
| **언어** | Java 21 (Gradle Kotlin DSL) |
| **프레임워크** | Spring Boot 3.5.9 |
| **빌드 도구** | Gradle (Kotlin DSL) |

카카오 OAuth2 소셜 로그인, 상품/카테고리 관리, 위시리스트, 포인트 기반 주문, 카카오톡 메시지 알림을 제공하는 선물 관리 플랫폼이다.

---

## 2. 기술 스택 & 주요 의존성

| 분류 | 기술 |
|------|------|
| **웹** | Spring Boot 3.5.9, Thymeleaf |
| **데이터** | Spring Data JPA, Flyway 12.0.1 |
| **DB** | H2 (dev/test), MySQL (prod) |
| **인증** | JWT (JJWT 0.13.0, HMAC-SHA256), 카카오 OAuth2 |
| **검증** | Jakarta Validation |
| **HTTP 클라이언트** | Spring RestClient |
| **코드 품질** | ktlint |

---

## 3. 프로젝트 구조

```
src/main/java/gift/
├── Application.java                  # 진입점 (@SpringBootApplication)
├── auth/                             # 인증 모듈
│   ├── AuthenticationResolver.java   # Bearer 토큰 → Member 추출
│   ├── JwtProvider.java              # JWT 생성/검증 (HMAC-SHA256)
│   ├── KakaoAuthController.java      # 카카오 OAuth2 로그인 콜백
│   ├── KakaoLoginClient.java         # 카카오 API 통신 (토큰/유저정보)
│   ├── KakaoLoginProperties.java     # 카카오 로그인 설정 (@ConfigurationProperties)
│   └── TokenResponse.java            # JWT 응답 DTO
├── category/                         # 카테고리 모듈
│   ├── Category.java                 # 엔티티
│   ├── CategoryController.java       # REST API
│   ├── CategoryRepository.java       # JPA Repository
│   ├── CategoryRequest.java          # 요청 DTO
│   └── CategoryResponse.java         # 응답 DTO
├── member/                           # 회원 모듈
│   ├── AdminMemberController.java    # 관리자 UI (Thymeleaf)
│   ├── Member.java                   # 엔티티 (포인트 관리 포함)
│   ├── MemberController.java         # 회원가입/로그인 REST API
│   ├── MemberRepository.java         # JPA Repository
│   └── MemberRequest.java            # 요청 DTO
├── option/                           # 상품 옵션 모듈
│   ├── Option.java                   # 엔티티 (재고 관리)
│   ├── OptionController.java         # REST API
│   ├── OptionNameValidator.java      # 이름 검증 (최대 50자)
│   ├── OptionRepository.java         # JPA Repository
│   ├── OptionRequest.java            # 요청 DTO
│   └── OptionResponse.java           # 응답 DTO
├── order/                            # 주문 모듈
│   ├── KakaoMessageClient.java       # 카카오톡 메시지 발송
│   ├── Order.java                    # 엔티티
│   ├── OrderController.java          # REST API (주문 생성/조회)
│   ├── OrderRepository.java          # JPA Repository
│   ├── OrderRequest.java             # 요청 DTO
│   └── OrderResponse.java            # 응답 DTO
├── product/                          # 상품 모듈
│   ├── AdminProductController.java   # 관리자 UI (Thymeleaf)
│   ├── Product.java                  # 엔티티
│   ├── ProductController.java        # REST API
│   ├── ProductNameValidator.java     # 이름 검증 (최대 15자, "카카오" 제한)
│   ├── ProductRepository.java        # JPA Repository
│   ├── ProductRequest.java           # 요청 DTO
│   └── ProductResponse.java          # 응답 DTO
└── wish/                             # 위시리스트 모듈
    ├── Wish.java                     # 엔티티
    ├── WishController.java           # REST API
    ├── WishRepository.java           # JPA Repository
    ├── WishRequest.java              # 요청 DTO
    └── WishResponse.java             # 응답 DTO

src/main/resources/
├── application.properties            # 앱 설정 (JWT, 카카오 OAuth2)
├── db/migration/
│   ├── V1__Initialize_project_tables.sql   # 테이블 생성
│   └── V2__Insert_default_data.sql         # 초기 데이터
└── templates/
    ├── member/   (list, new, edit)    # 관리자 회원 관리 화면
    └── product/  (list, new, edit)    # 관리자 상품 관리 화면
```

---

## 4. 데이터베이스 스키마

```
┌──────────────┐     ┌──────────────┐     ┌──────────────┐
│   category   │     │   product    │     │   options    │
├──────────────┤     ├──────────────┤     ├──────────────┤
│ id (PK)      │◄────│ category_id  │◄────│ product_id   │
│ name (UQ)    │     │ id (PK)      │     │ id (PK)      │
│ color        │     │ name         │     │ name         │
│ image_url    │     │ price        │     │ quantity     │
│ description  │     │ image_url    │     └──────────────┘
└──────────────┘     └──────────────┘            │
                                                  │
┌──────────────┐     ┌──────────────┐     ┌──────┴───────┐
│   member     │     │    wish      │     │   orders     │
├──────────────┤     ├──────────────┤     ├──────────────┤
│ id (PK)      │◄────│ member_id    │     │ id (PK)      │
│ email (UQ)   │     │ id (PK)      │     │ option_id    │
│ password     │     │ product_id   │     │ member_id    │
│ kakao_token  │     └──────────────┘     │ quantity     │
│ point        │                          │ message      │
└──────────────┘                          │ order_date   │
       │                                  └──────────────┘
       └──────────────────────────────────────────┘
```

### 주요 제약조건
- `category.name` — UNIQUE
- `member.email` — UNIQUE
- `product.category_id` → `category(id)` FK
- `options.product_id` → `product(id)` FK
- `wish.member_id` → `member(id)` FK, `wish.product_id` → `product(id)` FK
- `orders.option_id` → `options(id)` FK, `orders.member_id` → `member(id)` FK

---

## 5. API 엔드포인트

### 5.1 상품 API (`/api/products`)
| Method | Endpoint | 설명 |
|--------|----------|------|
| GET | `/api/products` | 상품 목록 조회 (페이지네이션) |
| GET | `/api/products/{id}` | 상품 상세 조회 |
| POST | `/api/products` | 상품 등록 |
| PUT | `/api/products/{id}` | 상품 수정 |
| DELETE | `/api/products/{id}` | 상품 삭제 |

### 5.2 카테고리 API (`/api/categories`)
| Method | Endpoint | 설명 |
|--------|----------|------|
| GET | `/api/categories` | 카테고리 목록 조회 |
| POST | `/api/categories` | 카테고리 등록 |
| PUT | `/api/categories/{id}` | 카테고리 수정 |
| DELETE | `/api/categories/{id}` | 카테고리 삭제 |

### 5.3 옵션 API (`/api/products/{productId}/options`)
| Method | Endpoint | 설명 |
|--------|----------|------|
| GET | `/api/products/{productId}/options` | 상품 옵션 목록 |
| POST | `/api/products/{productId}/options` | 옵션 추가 |
| DELETE | `/api/products/{productId}/options/{optionId}` | 옵션 삭제 (최소 1개 유지) |

### 5.4 회원 API (`/api/members`)
| Method | Endpoint | 설명 |
|--------|----------|------|
| POST | `/api/members/register` | 회원가입 → JWT 반환 |
| POST | `/api/members/login` | 로그인 → JWT 반환 |

### 5.5 위시리스트 API (`/api/wishes`) — 인증 필요
| Method | Endpoint | 설명 |
|--------|----------|------|
| GET | `/api/wishes` | 위시리스트 조회 (페이지네이션) |
| POST | `/api/wishes` | 위시리스트 추가 (중복 방지) |
| DELETE | `/api/wishes/{id}` | 위시리스트 삭제 (소유자 확인) |

### 5.6 주문 API (`/api/orders`) — 인증 필요
| Method | Endpoint | 설명 |
|--------|----------|------|
| GET | `/api/orders` | 주문 목록 조회 (페이지네이션) |
| POST | `/api/orders` | 주문 생성 (재고 차감 → 포인트 차감 → 카카오 알림) |

### 5.7 카카오 인증 (`/api/auth/kakao`)
| Method | Endpoint | 설명 |
|--------|----------|------|
| GET | `/api/auth/kakao/login` | 카카오 로그인 페이지 리다이렉트 |
| GET | `/api/auth/kakao/callback` | OAuth2 콜백 (자동 회원가입 + JWT 반환) |

### 5.8 관리자 UI (Thymeleaf)
| 경로 | 설명 |
|------|------|
| `/admin/products` | 상품 관리 (CRUD) |
| `/admin/members` | 회원 관리 (CRUD + 포인트 충전) |

---

## 6. API 요청/응답 형식 상세

> 인증이 필요한 API는 헤더에 `Authorization: Bearer {JWT토큰}`을 포함해야 한다.
> 페이지네이션 파라미터: `?page=0&size=20&sort=id,desc` (Spring Pageable)

### 6.1 상품 API

#### `GET /api/products?page=0&size=20` — 상품 목록 조회
- **응답** `200 OK`
```json
{
  "content": [
    { "id": 1, "name": "맥북 프로", "price": 3500000, "imageUrl": "https://example.com/macbook.jpg", "categoryId": 1 }
  ],
  "pageable": { "pageNumber": 0, "pageSize": 20 },
  "totalElements": 6,
  "totalPages": 1
}
```

#### `GET /api/products/{id}` — 상품 상세 조회
- **응답** `200 OK`
```json
{ "id": 1, "name": "맥북 프로", "price": 3500000, "imageUrl": "https://example.com/macbook.jpg", "categoryId": 1 }
```
- **실패** `404 Not Found` — 존재하지 않는 상품

#### `POST /api/products` — 상품 등록
- **요청**
```json
{
  "name": "맥북 프로",          // 필수, 최대 15자, "카카오" 포함 불가
  "price": 3500000,             // 필수, 양수
  "imageUrl": "https://...",    // 필수
  "categoryId": 1               // 필수
}
```
- **응답** `201 Created` (Location 헤더 포함)
```json
{ "id": 1, "name": "맥북 프로", "price": 3500000, "imageUrl": "https://...", "categoryId": 1 }
```
- **실패** `400 Bad Request` — 이름 검증 실패 / `404 Not Found` — 카테고리 없음

#### `PUT /api/products/{id}` — 상품 수정
- **요청** — POST와 동일한 형식
- **응답** `200 OK` — POST 응답과 동일한 형식
- **실패** `400 Bad Request` / `404 Not Found`

#### `DELETE /api/products/{id}` — 상품 삭제
- **응답** `204 No Content`

---

### 6.2 카테고리 API

#### `GET /api/categories` — 카테고리 목록 조회
- **응답** `200 OK`
```json
[
  { "id": 1, "name": "전자기기", "color": "#FF5733", "imageUrl": "https://...", "description": "전자제품 카테고리" }
]
```

#### `POST /api/categories` — 카테고리 등록
- **요청**
```json
{
  "name": "전자기기",           // 필수
  "color": "#FF5733",           // 필수, hex 색상코드
  "imageUrl": "https://...",    // 필수
  "description": "전자제품"     // 선택
}
```
- **응답** `201 Created` (Location 헤더 포함)
```json
{ "id": 1, "name": "전자기기", "color": "#FF5733", "imageUrl": "https://...", "description": "전자제품" }
```

#### `PUT /api/categories/{id}` — 카테고리 수정
- **요청** — POST와 동일한 형식
- **응답** `200 OK` — POST 응답과 동일한 형식
- **실패** `404 Not Found`

#### `DELETE /api/categories/{id}` — 카테고리 삭제
- **응답** `204 No Content`

---

### 6.3 옵션 API

#### `GET /api/products/{productId}/options` — 상품 옵션 목록
- **응답** `200 OK`
```json
[
  { "id": 1, "name": "16인치 실버", "quantity": 100 }
]
```
- **실패** `404 Not Found` — 상품 없음

#### `POST /api/products/{productId}/options` — 옵션 추가
- **요청**
```json
{
  "name": "16인치 실버",    // 필수, 최대 50자
  "quantity": 100            // 필수, 1 ~ 99,999,999
}
```
- **응답** `201 Created` (Location 헤더 포함)
```json
{ "id": 1, "name": "16인치 실버", "quantity": 100 }
```
- **실패** `400 Bad Request` — 이름 검증 실패 또는 중복 옵션명 / `404 Not Found` — 상품 없음

#### `DELETE /api/products/{productId}/options/{optionId}` — 옵션 삭제
- **응답** `204 No Content`
- **실패** `400 Bad Request` — 옵션 1개인 상품은 삭제 불가 / `404 Not Found`

---

### 6.4 회원 API

#### `POST /api/members/register` — 회원가입
- **요청**
```json
{
  "email": "user@example.com",   // 필수, 이메일 형식
  "password": "password123"       // 필수
}
```
- **응답** `201 Created`
```json
{ "token": "eyJhbGciOiJIUzI1NiJ9..." }
```
- **실패** `400 Bad Request` — 이메일 중복 ("Email is already registered.")

#### `POST /api/members/login` — 로그인
- **요청** — 회원가입과 동일한 형식
- **응답** `200 OK`
```json
{ "token": "eyJhbGciOiJIUzI1NiJ9..." }
```
- **실패** `400 Bad Request` — 이메일/비밀번호 불일치 ("Invalid email or password.")

---

### 6.5 위시리스트 API (인증 필요)

#### `GET /api/wishes?page=0&size=20` — 위시리스트 조회
- **헤더** `Authorization: Bearer {token}`
- **응답** `200 OK`
```json
{
  "content": [
    { "id": 1, "productId": 1, "name": "맥북 프로", "price": 3500000, "imageUrl": "https://..." }
  ],
  "pageable": { "pageNumber": 0, "pageSize": 20 },
  "totalElements": 1,
  "totalPages": 1
}
```
- **실패** `401 Unauthorized` — 인증 실패

#### `POST /api/wishes` — 위시리스트 추가
- **헤더** `Authorization: Bearer {token}`
- **요청**
```json
{ "productId": 1 }    // 필수
```
- **응답** `201 Created` (Location 헤더 포함) — 신규 추가 시
```json
{ "id": 1, "productId": 1, "name": "맥북 프로", "price": 3500000, "imageUrl": "https://..." }
```
- **응답** `200 OK` — 이미 존재하는 위시 (중복 시 기존 데이터 반환)
- **실패** `401 Unauthorized` / `404 Not Found` — 상품 없음

#### `DELETE /api/wishes/{id}` — 위시리스트 삭제
- **헤더** `Authorization: Bearer {token}`
- **응답** `204 No Content`
- **실패** `401 Unauthorized` / `403 Forbidden` — 다른 사용자의 위시 / `404 Not Found`

---

### 6.6 주문 API (인증 필요)

#### `GET /api/orders?page=0&size=20` — 주문 목록 조회
- **헤더** `Authorization: Bearer {token}`
- **응답** `200 OK`
```json
{
  "content": [
    {
      "id": 1,
      "optionId": 1,
      "quantity": 2,
      "orderDateTime": "2026-02-26T15:30:00",
      "message": "생일 축하해!"
    }
  ],
  "pageable": { "pageNumber": 0, "pageSize": 20 },
  "totalElements": 1,
  "totalPages": 1
}
```
- **실패** `401 Unauthorized`

#### `POST /api/orders` — 주문 생성
- **헤더** `Authorization: Bearer {token}`
- **요청**
```json
{
  "optionId": 1,            // 필수
  "quantity": 2,            // 필수, 최소 1
  "message": "생일 축하해!"  // 선택
}
```
- **응답** `201 Created` (Location 헤더 포함)
```json
{
  "id": 1,
  "optionId": 1,
  "quantity": 2,
  "orderDateTime": "2026-02-26T15:30:00",
  "message": "생일 축하해!"
}
```
- **실패** `401 Unauthorized` / `404 Not Found` — 옵션 없음
- **실패** `400 Bad Request` (IllegalArgumentException) — 재고 부족 또는 포인트 부족 시 (전역 핸들러 없으므로 500 가능)

---

### 6.7 카카오 인증 API

#### `GET /api/auth/kakao/login` — 카카오 로그인 리다이렉트
- **응답** `302 Found` — `Location` 헤더로 카카오 인가 페이지 리다이렉트

#### `GET /api/auth/kakao/callback?code={인가코드}` — OAuth2 콜백
- **응답** `200 OK`
```json
{ "token": "eyJhbGciOiJIUzI1NiJ9..." }
```

---

### 6.8 공통 에러 응답

| 상태 코드 | 설명 | 응답 본문 |
|-----------|------|-----------|
| `400 Bad Request` | 검증 실패, 비즈니스 규칙 위반 | `"에러 메시지 문자열"` (plain text) |
| `401 Unauthorized` | 인증 토큰 없음 또는 유효하지 않음 | 본문 없음 |
| `403 Forbidden` | 권한 없음 (타인 리소스 접근) | 본문 없음 |
| `404 Not Found` | 리소스 없음 | 본문 없음 |

---

## 7. 핵심 기능 상세

### 7.1 인증 시스템
- **JWT 인증**: HMAC-SHA256 서명, 이메일 기반 subject, 1시간 만료
- **카카오 OAuth2**: 인가 코드 → 액세스 토큰 → 사용자 정보 → 자동 회원가입/로그인 → 서비스 JWT 발급
- **인증 흐름**: `Authorization: Bearer {token}` → `AuthenticationResolver`가 Member 추출

### 7.2 주문 처리 플로우
```
1. 인증 확인 (Bearer 토큰 → Member)
2. 옵션 유효성 확인
3. 옵션 재고 차감 (Option.subtractQuantity)
4. 회원 포인트 차감 (Member.deductPoint)
5. 주문 저장
6. 카카오톡 메시지 발송 (best-effort, 실패 무시)
```

### 7.3 상품 이름 검증 규칙
- 최대 15자 (공백 포함)
- 허용 문자: 한글, 영문, 숫자, `()[]+-&/_`, 공백
- **"카카오"** 포함 불가 (관리자 허용 옵션 있음)

### 7.4 옵션 관리
- 상품당 최소 1개 옵션 유지 (삭제 시 검증)
- 옵션명 중복 불가 (같은 상품 내)
- 재고 수량: 1 ~ 99,999,999

### 7.5 포인트 시스템
- 관리자가 회원에게 포인트 충전
- 주문 시 `상품 가격 × 수량`만큼 포인트 차감
- 잔액 부족 시 주문 불가

---

## 8. 아키텍처 패턴

### 레이어 구조
```
Controller (REST API / Thymeleaf MVC)
    ↓
Repository (Spring Data JPA)
    ↓
Entity (도메인 모델)
```

> **참고**: 별도의 Service 레이어 없이 Controller에서 직접 Repository를 호출하는 구조이다.

### 설계 특징
- **DTO**: Java Record 사용 (불변 객체)
- **엔티티**: Setter 없음, update 메서드로 변경 관리
- **FK 처리**: Wish/Order는 `memberId`를 원시 타입으로 저장 (엔티티 참조 X)
- **Cascade**: Product → Option (CASCADE + ORPHAN_REMOVAL)
- **검증**: Jakarta Validation + 커스텀 Validator (정적 메서드)

---

## 9. 설정

```properties
# application.properties
spring.application.name=spring-gift

# JWT
jwt.secret=${JWT_SECRET:a-string-secret-at-least-256-bits-long}
jwt.expiration=${JWT_EXPIRATION:3600000}

# Kakao OAuth2
kakao.login.client-id=${KAKAO_CLIENT_ID:}
kakao.login.client-secret=${KAKAO_CLIENT_SECRET:}
kakao.login.redirect-uri=${KAKAO_REDIRECT_URI:http://localhost:8080/api/auth/kakao/callback}
```

---

## 10. 초기 데이터 (Seed)

| 테이블 | 데이터 |
|--------|--------|
| category | 전자기기, 패션, 식품 (3건) |
| product | 6건 (각 카테고리 2건) |
| member | 3명 (포인트: 1000만/500만/300만) |
| options | 8건 |
| wish | 4건 |
| orders | 4건 |

---

## 11. 알려진 개선 포인트

| 항목 | 현재 상태 | 개선 방향 |
|------|-----------|-----------|
| **비밀번호** | 평문 저장 | BCrypt 등 해시 처리 |
| **Service 레이어** | 없음 (Controller에서 직접 Repository 호출) | Service 분리로 비즈니스 로직 캡슐화 |
| **Spring Security** | 미사용 (수동 토큰 검증) | Spring Security + JWT 필터 도입 |
| **테스트** | 없음 (.gitkeep만 존재) | 단위/통합 테스트 작성 |
| **예외 처리** | Controller별 @ExceptionHandler | @ControllerAdvice로 전역 처리 |
| **N+1 문제** | Product.options Lazy Loading | Fetch Join 또는 EntityGraph 적용 |
