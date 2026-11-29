# Security Resource Server

Spring Security OAuth2 Resource Server로 구성한 로컬 REST API 예제입니다.

`security-authorization-server`가 발급한 JWT Access Token을 Authorization Server와 독립적으로 검증하고,
Scope에 따라 접근을 제어하는 흐름을 확인하는 용도입니다. 화면은 없고 Bearer Token만 받습니다.

> 학습용 설정입니다. 데이터는 메모리의 가상 fixture이고 로컬 HTTP를 사용하므로 외부에 노출하지 않습니다.

## 실행 방법

```bash
./gradlew :security-authorization-server:bootRun  # 터미널 A
./gradlew :security-resource-server:bootRun       # 터미널 B
```

Resource Server는 `http://localhost:8081`에서 실행됩니다.
서명 키는 첫 요청 때 Authorization Server metadata에서 찾으므로, Token을 보내기 전에 Authorization Server가 떠 있어야 합니다.
Authorization Server를 재시작하면 서명 키가 새로 만들어지므로 Token을 다시 받습니다.

## Token 검증

| 항목          | 정책                                          | 설정 위치                                   |
|:--------------|:----------------------------------------------|:--------------------------------------------|
| 서명 키       | `issuer-uri` metadata의 `jwks_uri`            | yaml `issuer-uri`                           |
| `iss`         | `http://localhost:9001`과 정확히 일치         | yaml `issuer-uri`                           |
| `aud`         | `http://localhost:8081` 포함                  | yaml `audiences`                            |
| 서명 알고리즘 | `ES256`만 허용                                | 코드 `JwkSetUriJwtDecoderBuilderCustomizer` |
| `typ`         | `at+jwt` 또는 `application/at+jwt` (RFC 9068) | 코드 `JwtTypeValidator`                     |
| `exp`/`nbf`   | 기본 허용 오차 60초                           | 프레임워크 기본값                           |

Token 검증에 실패하면 `401`과 `WWW-Authenticate: Bearer error="invalid_token"`을 반환합니다.
Token이 없으면 `error` 없이 `resource_metadata`만 담긴 challenge를 반환합니다.

## Endpoint와 접근 규칙

| Method        | Endpoint             | 필요 권한             | 응답                                             |
|:--------------|:---------------------|:----------------------|:-------------------------------------------------|
| `GET`         | `/api/me`            | 인증                  | `subject`, `clientId`, `audience`, `authorities` |
| `GET`, `HEAD` | `/api/projects`      | `SCOPE_projects:read` | Project 목록                                     |
| `GET`, `HEAD` | `/api/projects/{id}` | `SCOPE_projects:read` | Project, 없으면 `404`                            |
| 그 외         | 그 외                | 거부 (`denyAll`)      | `403`                                            |

- Scope가 부족하면 `403`과 `WWW-Authenticate: Bearer error="insufficient_scope"`를 반환합니다.
- Scope 확인이 먼저이므로, Scope 없이 없는 Project를 요청해도 `404`가 아닌 `403`입니다. Project가 있는지 알 수 없습니다.
- Spring MVC는 `GET` 매핑으로 `HEAD`도 처리하므로 `HEAD`에도 같은 규칙을 적용합니다.
- 규칙이 없는 경로와 Method는 `denyAll`로 거부합니다. Endpoint를 추가할 때 접근 규칙도 함께 추가해야 합니다.
- `/error` ERROR dispatch는 허용합니다. 원래 요청은 이미 인가를 통과했으며, 막으면 `406` 같은 오류가 모두 `403`으로 바뀝니다.

Project fixture는 `mcp-server`와 같은 모양의 가상 데이터이며 코드를 공유하지 않습니다.

| `id`            | `ownerId`    | `tenantId` |
|:----------------|:-------------|:-----------|
| `project-alpha` | `user-alice` | `tenant-a` |
| `project-beta`  | `user-bob`   | `tenant-a` |
| `project-gamma` | `user-admin` | `tenant-b` |

## 수동 검증

Authorization Server 스크립트로 Token을 받아 파일에 저장하고, `scripts/call-resource-server.sh`로 Resource Server를 호출합니다.
모든 명령은 저장소 루트에서 실행하며 `openssl`, `curl`, `jq`가 필요합니다.

### 1. 서버 실행

```bash
./gradlew :security-authorization-server:bootRun  # 터미널 A
./gradlew :security-resource-server:bootRun       # 터미널 B
```

`http://localhost:9001/login`과 `http://localhost:8081`이 응답하면 준비된 것입니다.

### 2. Access Token 받기

터미널 C에서 실행합니다.

```bash
export ACCESS_TOKEN_FILE=$(mktemp)
./security-authorization-server/scripts/authorization-code-flow.sh projects:read
```

1. 스크립트가 인가 URL을 브라우저로 엽니다. 로그인 세션이 섞이지 않도록 시크릿 창을 사용합니다.
2. `alice` / `password`로 로그인합니다.
3. 동의 화면에서 `projects:read`를 체크하고 **Approve**를 누릅니다.
4. 브라우저가 `http://127.0.0.1:8080/callback?code=...&state=...` 로 이동합니다. 이 주소에는 서버가 없어 연결 오류가 나는 것이 정상이며,
   주소창의 URL을 터미널에 붙여 넣습니다.
5. `access token saved to ...`가 출력되면 Token이 `ACCESS_TOKEN_FILE`에 저장된 것입니다.

- `ACCESS_TOKEN_FILE`이 있으면 Token 원문을 권한 `600` 파일로 저장합니다. 터미널에는 `<jwt>`로 가려서 출력합니다.
- 동의 화면과 Scope 선택의 자세한 동작은 `security-authorization-server/README.md`의 수동 검증 절차를 참고합니다.

### 3. Resource Server 호출

```bash
./security-resource-server/scripts/call-resource-server.sh
```

스크립트는 다음 요청을 순서대로 보내고, 각 요청의 status, Bearer challenge, 응답 본문을 출력합니다.

| 요청                                | `projects:read` Token | `projects:write` Token     |
|:------------------------------------|:----------------------|:---------------------------|
| `GET /api/me`                       | `200`                 | `200`                      |
| `GET /api/projects`                 | `200`, 3건            | `403` `insufficient_scope` |
| `GET /api/projects/project-alpha`   | `200`                 | `403` `insufficient_scope` |
| `GET /api/projects/project-unknown` | `404`                 | `403` `insufficient_scope` |
| `POST /api/projects`                | `403` (규칙 없음)     | `403` (규칙 없음)          |
| `GET /api/me` (Token 없음)          | `401`                 | `401`                      |
| `GET /api/me` (서명 변조)           | `401` `invalid_token` | `401` `invalid_token`      |

### 4. Scope 부족 확인

`projects:read` 없이 `projects:write`만 가진 Token을 받아 다시 호출합니다. 아직 동의하지 않은 Scope이므로 동의 화면이 다시 나옵니다.

```bash
./security-authorization-server/scripts/authorization-code-flow.sh projects:write
./security-resource-server/scripts/call-resource-server.sh
```

`/api/me`는 `200`이고, `/api/projects`로 시작하는 요청은 모두 `403` `insufficient_scope`이면 정상입니다(위 표의 오른쪽 열).

### curl로 직접 호출

```bash
TOKEN=$(cat "$ACCESS_TOKEN_FILE")
curl -s -H "Authorization: Bearer $TOKEN" http://localhost:8081/api/me | jq .
curl -s -H "Authorization: Bearer $TOKEN" http://localhost:8081/api/projects/project-alpha | jq .
curl -sI -H "Authorization: Bearer $TOKEN" http://localhost:8081/api/projects/project-alpha  # HEAD
curl -si http://localhost:8081/api/me                                                         # Token 없음
```

- `HEAD` 요청도 `GET`과 같은 Scope 규칙을 따릅니다. `projects:write` Token으로 보내면 `403`입니다.
- 이 방식은 Token이 명령 인자로 넘어가 프로세스 목록에 보일 수 있습니다. 스크립트는 헤더를 파일로 넘겨 이를 피합니다.

### 주의할 점

- Access Token 유효시간은 5분입니다. `401` `invalid_token`이 나오면 2단계를 다시 실행합니다.
- Authorization Server를 재시작하면 서명 키가 새로 만들어지므로 Token을 다시 받습니다.
- `RESOURCE_SERVER` 환경변수로 Resource Server 주소를 바꿀 수 있습니다. 예: `RESOURCE_SERVER=http://localhost:18081`
- 서버 없이 자동 테스트만 실행하려면 [테스트](#테스트) 섹션을 참고합니다.

## 검증 결과

| 항목            | 검증 시점 버전 |
|:----------------|:---------------|
| Spring Boot     | 4.2.0          |
| Spring Security | 7.2.0          |
| Kotlin          | 2.4.21         |
| JDK             | 25             |

2026-11-29에 두 서버를 `bootJar`로 실행하고 위 절차를 수행한 결과, `projects:read`와 `projects:write` Token 모두 위 표와 같았습니다.
브라우저 단계는 curl의 cookie jar로 로그인과 동의를 대신했습니다.

`projects:read` Token의 `/api/me` 응답:

```json
{
  "subject": "alice",
  "clientId": "playground-rest-client",
  "audience": [
    "http://localhost:8081"
  ],
  "authorities": [
    "FACTOR_BEARER",
    "SCOPE_projects:read"
  ]
}
```

## 제한사항

- Boot 4.2의 `issuer-uri` 기반 JwtDecoder는 `jws-algorithms` 속성을 적용하지 않습니다.
  - 이때 허용 알고리즘은 JWKS에 있는 키 종류로 정해져, JWKS에 RSA 키가 있으면 RS256 Token도 통과합니다.
  - 그래서 `JwkSetUriJwtDecoderBuilderCustomizer`로 ES256을 코드에 고정하고 yaml 속성은 쓰지 않습니다.
- Spring Security 7.x는 Bearer 인증에 성공하면 `SCOPE_*` 외에 `FACTOR_BEARER` authority를 추가합니다.
- `denyAll`로 거부된 요청에도 `error="insufficient_scope"`가 붙습니다. Scope와 무관하게 막힌 경우에도 같은 challenge를 반환합니다.
- `invalid_token`의 `error_description`에 프레임워크의 실패 원인(예: `Invalid signature`)이 그대로 담깁니다.
- `/.well-known/oauth-protected-resource`는 Spring Security가 자동으로 제공합니다.
  - `authorization_servers`가 없고, mTLS를 쓰지 않는데 `tls_client_certificate_bound_access_tokens: true`를 광고합니다.
  - 이 API는 discovery를 쓰지 않으므로 그대로 둡니다. MCP Server에서는 명시적으로 구성합니다.
- 접근 제어는 Scope 기준입니다. Project 소유자와 tenant에 따른 객체 단위 접근 제어는 이후 단계에서 다룹니다.

## 테스트

```bash
./gradlew :security-resource-server:test
```

- `support/TestAuthorizationServer`는 JDK `HttpServer`로 loopback 임의 포트에 metadata와 JWKS를 제공하고, 실제 서명한 Token을 발급합니다.
  - JwtDecoder를 mock으로 바꾸지 않으므로 issuer discovery, 서명, 알고리즘, `typ`, audience 검증을 실제로 거칩니다.
  - `TestAuthorizationServerConfiguration`을 import하는 테스트 클래스는 Spring context와 가짜 Authorization Server를 공유합니다.
- MockMvc는 `/error` ERROR dispatch를 재현하지 않으므로 `ErrorDispatchTest`만 실제 포트로 서버를 띄웁니다.

## 참고 문서

- [RFC 6750 — Bearer Token Usage](https://www.rfc-editor.org/rfc/rfc6750)
- [RFC 7519 — JWT](https://www.rfc-editor.org/rfc/rfc7519)
- [RFC 9068 — JWT Access Token Profile](https://www.rfc-editor.org/rfc/rfc9068)
- [RFC 8414 — Authorization Server Metadata](https://www.rfc-editor.org/rfc/rfc8414)
- [RFC 9728 — Protected Resource Metadata](https://www.rfc-editor.org/rfc/rfc9728)
- [Spring Security Resource Server](https://docs.spring.io/spring-security/reference/servlet/oauth2/resource-server/index.html)
- [Spring Security Resource Server JWT](https://docs.spring.io/spring-security/reference/servlet/oauth2/resource-server/jwt.html)
