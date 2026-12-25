# liquid-kt 예제

[`liquid-kt`](https://github.com/bossm0n5t3r/liquid-kt) 라이브러리를 사용하는 블로그 예제 코드 모음입니다.

`com.m0n5t3r.boss:liquid-kt:0.1.0` 아티팩트를 Gradle version catalog로 의존합니다.

## 실행

```sh
./gradlew :liquid-kt:run
./gradlew :liquid-kt:test
```

`main`은 각 `*Example` 클래스의 `run()`을 순서대로 실행합니다.

## 예제 구성

| 패키지        | 예제 클래스                  | 내용                                                                    |
|---------------|------------------------------|-------------------------------------------------------------------------|
| `basic`       | `TemplateRenderingExample`   | 컴파일·렌더링, 템플릿 재사용, 값 출력, 공백 제어                        |
| `variables`   | `AssignCaptureExample`       | `assign`, `capture`, `increment`, `decrement`                           |
| `filters`     | `StringFiltersExample`       | 문자열 필터와 필터 체이닝                                               |
| `filters`     | `NumberFiltersExample`       | 숫자 연산과 반올림, 범위 제한                                           |
| `filters`     | `CollectionFiltersExample`   | 컬렉션 필터(`where`, `map`, `sort`, `sum`, `default`)                   |
| `filters`     | `HtmlUrlBase64FilterExample` | HTML escape, URL 인코딩, Base64 인코딩                                  |
| `controlflow` | `ConditionalExample`         | `if`, `unless`, `case`, 비교·논리 연산자, 참/거짓                       |
| `controlflow` | `ForLoopExample`             | `for` 옵션, `forloop`, `break`, `continue`, `cycle`                     |
| `controlflow` | `TableRowExample`            | `tablerow`와 `tablerowloop`                                             |
| `partials`    | `PartialTemplateExample`     | `LiquidFileSystem`, `include`와 `render`의 차이                         |
| `datetime`    | `DateFilterExample`          | `date` 필터와 입력 오프셋 보존, `Clock`/시간대, 타임스탬프, JVM 날짜 값 |
| `drops`       | `LiquidDropExample`          | `LiquidDrop` 속성 노출과 `toLiquidValue`                                |
| `errors`      | `RenderErrorExample`         | 파싱·렌더링 예외와 인라인 오류 수집                                     |
| `limits`      | `ResourceLimitExample`       | 출력·점수 한도, 인라인 한도 오류, 누적 사용량                           |
