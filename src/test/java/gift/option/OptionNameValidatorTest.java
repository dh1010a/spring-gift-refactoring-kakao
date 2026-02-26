package gift.option;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class OptionNameValidatorTest {

    @Test
    @DisplayName("정상적인 이름은 에러가 없다")
    void 정상_이름_통과() {
        assertThat(OptionNameValidator.validate("옵션A")).isEmpty();
        assertThat(OptionNameValidator.validate("option 123")).isEmpty();
        assertThat(OptionNameValidator.validate("(대용량) 옵션+1")).isEmpty();
        assertThat(OptionNameValidator.validate("[특별] A&B")).isEmpty();
    }

    @Test
    @DisplayName("50자까지 허용된다")
    void 최대길이_허용() {
        String name50 = "a".repeat(50);
        assertThat(OptionNameValidator.validate(name50)).isEmpty();
    }

    @Test
    @DisplayName("51자 이상이면 에러가 발생한다")
    void 최대길이_초과_실패() {
        String name51 = "a".repeat(51);
        List<String> errors = OptionNameValidator.validate(name51);
        assertThat(errors).isNotEmpty();
    }

    @Test
    @DisplayName("허용되지 않은 특수문자가 포함되면 에러가 발생한다")
    void 허용되지_않은_특수문자_실패() {
        assertThat(OptionNameValidator.validate("옵션!")).isNotEmpty();
        assertThat(OptionNameValidator.validate("옵션@")).isNotEmpty();
        assertThat(OptionNameValidator.validate("옵션#")).isNotEmpty();
    }

    @Test
    @DisplayName("빈 문자열이면 에러가 발생한다")
    void 빈_문자열_실패() {
        assertThat(OptionNameValidator.validate("")).isNotEmpty();
        assertThat(OptionNameValidator.validate("   ")).isNotEmpty();
    }

    @Test
    @DisplayName("null이면 에러가 발생한다")
    void null_실패() {
        assertThat(OptionNameValidator.validate(null)).isNotEmpty();
    }
}
