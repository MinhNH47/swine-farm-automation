## Công nghệ
- Kotlin, Playwright for Java + JUnit 6, build bằng Gradle Kotlin DSL.
- Assertion: ưu tiên JUnit 6 (`org.junit.jupiter.api.Assertions`); chỉ dùng AssertJ khi JUnit 6 không đáp ứng được (so sánh collection, object phức tạp…), lúc đó mới thêm dependency `assertj-core`.
- Quy tắc viết test theo skill swine-farm-automation (synced từ claude.ai).

## Naming convention
- Test method: method name = TC_ID; `@DisplayName` = TC_ID + mô tả tiếng Việt
- Page object: suffix Page.kt, không chứa assertion

## Test structure
- Nguồn TC: Google Sheet Swine Farm TestCases, tab Testcases, cột B–I; mỗi TC 1 hàm test, @Tag và @DisplayName là TC_ID.
- Scenario Type → thêm @Tag("HappyCase") / @Tag("NegativeCase")...

## Không được làm
- Không hardcode URL/credential trong test file
- Không gọi trực tiếp Playwright (`Page`, `Locator`) từ test class (phải qua Page Object)
