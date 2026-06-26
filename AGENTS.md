## Naming convention
- Test method: `@DisplayName` bằng tiếng Việt, method name = TC_ID
- Page object: suffix Page.kt, không chứa assertion

## Test structure
- Mỗi TC_ID trong Excel → 1 @Test method
- Scenario Type → @Tag("HappyCase") / @Tag("NegativeCase")...

## Không được làm
- Không hardcode URL/credential trong test file
- Không gọi trực tiếp Selenide từ test class (phải qua Page Object)