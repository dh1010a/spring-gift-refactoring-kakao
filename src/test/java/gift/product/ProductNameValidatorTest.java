package gift.product;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ProductNameValidatorTest {

    @Test
    @DisplayName("정상적인 이름은 에러가 없다")
    void 정상_이름_통과() {
        assertThat(ProductNameValidator.validate("상품A")).isEmpty();
        assertThat(ProductNameValidator.validate("product 123")).isEmpty();
        assertThat(ProductNameValidator.validate("(특가) 상품+1")).isEmpty();
        assertThat(ProductNameValidator.validate("[한정] A&B")).isEmpty();
    }

    @Test
    @DisplayName("15자까지 허용된다")
    void 최대길이_허용() {
        String name15 = "a".repeat(15);
        assertThat(ProductNameValidator.validate(name15)).isEmpty();
    }

    @Test
    @DisplayName("16자 이상이면 에러가 발생한다")
    void 최대길이_초과_실패() {
        String name16 = "a".repeat(16);
        List<String> errors = ProductNameValidator.validate(name16);
        assertThat(errors).isNotEmpty();
    }

    @Test
    @DisplayName("허용되지 않은 특수문자가 포함되면 에러가 발생한다")
    void 허용되지_않은_특수문자_실패() {
        assertThat(ProductNameValidator.validate("상품!")).isNotEmpty();
        assertThat(ProductNameValidator.validate("상품@")).isNotEmpty();
        assertThat(ProductNameValidator.validate("상품#")).isNotEmpty();
        assertThat(ProductNameValidator.validate("상품%")).isNotEmpty();
    }

    @Test
    @DisplayName("카카오가 포함된 이름은 기본적으로 에러가 발생한다")
    void 카카오_포함_기본_실패() {
        List<String> errors = ProductNameValidator.validate("카카오상품");
        assertThat(errors).isNotEmpty();
    }

    @Test
    @DisplayName("allowKakao가 true이면 카카오 포함 이름이 허용된다")
    void 카카오_포함_allowKakao_통과() {
        List<String> errors = ProductNameValidator.validate("카카오상품", true);
        assertThat(errors).isEmpty();
    }

    @Test
    @DisplayName("빈 문자열이면 에러가 발생한다")
    void 빈_문자열_실패() {
        assertThat(ProductNameValidator.validate("")).isNotEmpty();
        assertThat(ProductNameValidator.validate("   ")).isNotEmpty();
    }

    @Test
    @DisplayName("null이면 에러가 발생한다")
    void null_실패() {
        assertThat(ProductNameValidator.validate(null)).isNotEmpty();
    }
}
