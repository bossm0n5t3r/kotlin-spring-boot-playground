# Security Authorization Server

Spring Security Authorization Server로 구성한 로컬 OAuth 2.0 Authorization Server 예제입니다.

Form Login으로 로그인한 사용자가 Authorization Code + PKCE(S256)로 JWT Access Token을 발급받는 흐름을 확인하는 용도입니다.
로그인, 동의, 홈 화면은 kotlinx.html로 서버에서 렌더링합니다.

> 학습용 설정입니다. 테스트 계정, 메모리 저장소, 시작할 때마다 새로 만드는 서명 키를 사용하므로 외부에 노출하지 않습니다.

## 실행 방법

```bash
./gradlew :security-authorization-server:bootRun
```

Issuer는 `http://localhost:9001`입니다. `localhost`와 `127.0.0.1`은 서로 다른 Issuer로 취급되므로 `localhost`로 접속합니다.

## 테스트 계정

| 사용자  | Role    |
|:--------|:--------|
| `alice` | `USER`  |
| `bob`   | `USER`  |
| `admin` | `ADMIN` |

- 세 계정은 비밀번호 하나를 같이 씁니다. 기본값은 `password`이고 환경변수 `PLAYGROUND_TEST_USER_PASSWORD`로 바꿉니다.
- 비밀번호가 비어 있으면 서버가 시작하지 않습니다.

## 등록된 Client

`application.yaml`의 `playground.clients.rest`에서 값을 읽습니다. 보안 정책은 코드에 고정되어 있습니다.

| 항목         | 값                                                    | 설정 위치 |
|:-------------|:------------------------------------------------------|:----------|
| `client_id`  | `playground-rest-client`                              | yaml      |
| Redirect URI | `http://127.0.0.1:8080/callback` (정확히 일치해야 함) | yaml      |
| Scope        | `projects:read`, `projects:write`, `projects:delete`  | yaml      |
| Audience     | `http://localhost:8081` (REST Resource Server)        | yaml      |
| Client 인증  | `none` (Public Client, Client Secret 없음)            | 코드      |
| Grant type   | `authorization_code`                                  | 코드      |
| PKCE         | 필수 (S256)                                           | 코드      |
| 사용자 동의  | 필수                                                  | 코드      |

## Endpoint

| Endpoint                                  | 설명                             |
|:------------------------------------------|:---------------------------------|
| `/.well-known/oauth-authorization-server` | Authorization Server Metadata    |
| `/oauth2/authorize`                       | 인가 요청, 동의 결과 제출        |
| `/oauth2/consent`                         | 동의 화면                        |
| `/oauth2/token`                           | Token 발급                       |
| `/oauth2/jwks`                            | 서명 공개키                      |
| `/oauth2/revoke`, `/oauth2/introspect`    | 노출되어 있지만 아직 다루지 않음 |
| `/login`                                  | Form Login                       |
| `/`                                       | 로그인한 사용자와 동의 내역      |

- Authorization Server endpoint와 로그인 화면은 별도의 SecurityFilterChain에서 처리합니다.
- 로그인하지 않은 브라우저(`Accept: text/html`)가 `/oauth2/authorize`를 요청하면 `/login`으로 이동하고, 로그인 후 원래 요청으로 돌아옵니다.
- 인가 요청 없이 `/login`에서 바로 로그인하면 `/`로 이동합니다. 로그인한 사용자, Client별로 동의한 Scope, 로그아웃 버튼을 보여줍니다.
- 동의가 필요하면 `/oauth2/authorize`가 `/oauth2/consent`로 redirect합니다. 동의 화면의 승인/거절 폼은 다시 `POST /oauth2/authorize`로 제출됩니다.

## Token

| 항목                   | 값                                                          |
|:-----------------------|:------------------------------------------------------------|
| 형식                   | JWT, `alg=ES256` (P-256), `typ=at+jwt` (RFC 9068)           |
| Access Token 유효시간  | 5분 (기본값)                                                |
| Authorization Code     | 5분 (기본값), 한 번만 사용 가능                             |
| Refresh Token/ID Token | 발급하지 않음                                               |
| 서명 키                | 시작할 때 메모리에서 생성. 재시작하면 이전 토큰은 검증 불가 |

발급되는 Access Token의 claim 예시입니다.

```json
{
  "iss": "http://localhost:9001",
  "sub": "alice",
  "aud": "http://localhost:8081",
  "client_id": "playground-rest-client",
  "scope": [
    "projects:read"
  ],
  "iat": 1795950911,
  "nbf": 1795950911,
  "exp": 1795951211,
  "jti": "46971359-d3c8-41d2-a8d6-2cc394d99134"
}
```

## 수동 검증

브라우저로 화면을 확인하고, `scripts/authorization-code-flow.sh`로 Authorization Code + PKCE 흐름을 처음부터 끝까지 실행합니다.

### 준비

```bash
./gradlew :security-authorization-server:test     # 자동 테스트
./gradlew :security-authorization-server:bootRun  # 터미널 A에서 계속 실행
```

- 동의 내역과 서명 키는 메모리에만 있으므로, 처음 상태에서 확인하려면 서버를 새로 시작합니다.
- 로그인 세션이 섞이지 않도록 브라우저 시크릿 창을 사용합니다. 스크립트가 기본 브라우저로 URL을 열면, 그 URL을 시크릿 창에 붙여 넣습니다.

### 1. 로그인과 홈 화면

1. `http://localhost:9001/login` 을 엽니다.
2. `alice` / `wrong`으로 로그인하면 `Invalid username or password`가 표시됩니다.
3. `alice` / `password`로 로그인하면 `/`로 이동하고 `No client has been granted access yet.`이 표시됩니다.
4. **Sign Out**을 누르면 `/login?logout`으로 이동하고 `You have been logged out`이 표시됩니다.

인가 요청 없이 로그인하면 돌아갈 요청이 없으므로 `/`로 이동합니다.

### 2. 첫 동의와 Token 발급

터미널 B에서 스크립트를 실행합니다. `openssl`, `curl`, `jq`가 필요합니다.

```bash
./security-authorization-server/scripts/authorization-code-flow.sh projects:read projects:delete
```

스크립트는 Client 역할을 수행합니다. 요청마다 새 `code_verifier`와 `state`를 만들고, 인가 URL을 출력한 뒤 브라우저로 엽니다(macOS `open`,
Linux `xdg-open`). Scope를 생략하면 `projects:read`만 요청합니다.

1. 출력된 URL을 열고 `alice` / `password`로 로그인합니다.
2. 동의 화면(`/oauth2/consent`)을 확인합니다.
   - `projects:read`, `projects:delete` 순서로 표시되고, `projects:delete`는 경고 색으로 표시됩니다.
   - 요청하지 않은 `projects:write`는 표시되지 않습니다.
3. `projects:read`만 체크하고 **Approve**를 누릅니다.
4. 브라우저가 `http://127.0.0.1:8080/callback?code=...&state=...`로 이동합니다. 이 주소에는 서버가 없어 연결 오류가 나는 것이 정상이며, 주소창의
   URL을 터미널에 붙여 넣습니다.
5. 스크립트 출력을 확인합니다.
   - `state matches`: 돌아온 `state`가 보낸 값과 같습니다.
   - Token 응답의 `scope`가 `projects:read`입니다. Client Secret은 보내지 않습니다.
   - JWT 헤더의 `alg`가 `ES256`, `typ`이 `at+jwt`이고, `kid ... is published in /oauth2/jwks`가 출력됩니다.
   - 마지막에 같은 code를 다시 보내 `{"error":"invalid_grant"}`가 반환됩니다.
6. `http://localhost:9001/` 을 열면 `playground-rest-client projects:read`가 표시됩니다.

### 3. 추가 동의와 거절

```bash
./security-authorization-server/scripts/authorization-code-flow.sh projects:read projects:delete
```

1. URL을 열면 로그인 세션이 남아 있어 바로 동의 화면이 나옵니다.
2. `projects:read`는 비활성 체크박스와 `Already approved`로 표시되고, 새로 고를 수 있는 Scope는 `projects:delete`뿐입니다.
3. **Deny**를 누르고 redirect URL을 붙여 넣으면, 스크립트가 `Authorization failed: error=access_denied`를 출력하고 멈춥니다.

돌아온 `state`가 보낸 값과 다를 때도 스크립트는 멈춥니다. 다른 인가 요청에서 온 응답이므로 code를 사용하지 않습니다.

### 4. 동의 화면 생략

```bash
./security-authorization-server/scripts/authorization-code-flow.sh projects:read
```

이미 동의한 Scope만 요청하므로 동의 화면 없이 바로 callback으로 이동합니다. URL을 붙여 넣으면 Token까지 발급됩니다.

### 처음 상태로 되돌리기

- 서버를 재시작하면 동의 내역과 서명 키가 초기화됩니다.
- 또는 **Sign Out**하거나 새 시크릿 창을 연 뒤, 아직 동의하지 않은 `bob`이나 `admin`으로 로그인합니다.
- `ISSUER`, `CLIENT_ID`, `REDIRECT_URI` 환경변수로 스크립트의 기본값을 바꿀 수 있습니다.
- `ACCESS_TOKEN_FILE`을 지정하면 Token 원문을 권한 `600` 파일로 저장합니다.
  - `security-resource-server/scripts/call-resource-server.sh`가 이 파일을 읽습니다.

## 검증 결과

| 항목            | 검증 시점 버전 |
|:----------------|:---------------|
| Spring Boot     | 4.2.0          |
| Spring Security | 7.2.0          |
| Kotlin          | 2.4.21         |
| JDK             | 25             |

2026-11-29에 위 스크립트로 실행한 결과입니다. 브라우저 단계는 curl의 cookie jar로 로그인과 동의를 대신했습니다.

| 단계                  | 결과                                                        |
|:----------------------|:------------------------------------------------------------|
| 로그인 전 인가 요청   | `302` → `/login`                                            |
| 로그인                | `302` → 원래 인가 요청                                      |
| 인가 요청 (로그인 후) | `302` → `/oauth2/consent`. 이미 동의했으면 바로 redirect    |
| 동의 화면             | `200`, 요청한 Scope만 체크박스로 표시                       |
| 동의 제출             | `302` → `http://127.0.0.1:8080/callback?code=...&state=...` |
| 돌아온 `state`        | 요청한 값과 일치                                            |
| Token 교환            | `200`, `token_type=Bearer`, `expires_in=299`                |
| JWT 헤더              | `alg=ES256`, `kid`가 `/oauth2/jwks`의 키와 같음             |
| 같은 code 재사용      | `400`, `invalid_grant`                                      |

## 제한사항

- `aud`는 토큰 발급 마지막 단계에서 Client 등록 값 하나로 덮어씁니다.
  - 따라서 `resource` 파라미터로는 `aud`를 바꿀 수 없습니다. MCP 전용 Audience와 `resource` 검증은 MCP 서버를 붙이는 단계에서 다룹니다.
- Metadata는 등록된 Client와 관계없이 프레임워크가 지원하는 기능을 광고합니다. `grant_types_supported`에 `client_credentials`, `refresh_token`,
  token exchange가 포함되고, `token_endpoint_auth_methods_supported`에는 Public Client가 쓰는 `none`이 없습니다.
- OIDC(ID Token, UserInfo, `/.well-known/openid-configuration`)는 켜지 않았습니다.
- Client, 인가 정보, 동의, 서명 키는 모두 메모리에만 있어 재시작하면 사라집니다. 영속화는 이후 단계에서 다룹니다.

## 테스트

```bash
./gradlew :security-authorization-server:test
```

`AuthorizationCodeFlowTest`는 `Instant.now()`를 `mockkStatic`으로 고정해서 code 만료를 검증합니다. 이를 위해 테스트 JVM에
`--add-opens java.base/java.time=ALL-UNNAMED`를 추가했습니다.

## 참고 문서

- [RFC 6749 — OAuth 2.0](https://www.rfc-editor.org/rfc/rfc6749)
- [RFC 7636 — PKCE](https://www.rfc-editor.org/rfc/rfc7636)
- [RFC 8414 — Authorization Server Metadata](https://www.rfc-editor.org/rfc/rfc8414)
- [RFC 7517 — JWK](https://www.rfc-editor.org/rfc/rfc7517)
- [RFC 9068 — JWT Access Token Profile](https://www.rfc-editor.org/rfc/rfc9068)
- [RFC 9700 — OAuth Security BCP](https://www.rfc-editor.org/rfc/rfc9700)
- [Spring Security Authorization Server](https://docs.spring.io/spring-security/reference/servlet/oauth2/authorization-server/index.html)
- [Authorization Server Protocol Endpoints](https://docs.spring.io/spring-security/reference/servlet/oauth2/authorization-server/protocol-endpoints.html)
