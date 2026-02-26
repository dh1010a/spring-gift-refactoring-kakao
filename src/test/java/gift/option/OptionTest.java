package gift.option;

import gift.category.Category;
import gift.product.Product;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OptionTest {

    @Test
    @DisplayName("재고를 차감하면 수량이 감소한다")
    void subtractQuantity_정상_차감() {
        Category category = new Category("테스트", "#000000", "http://img.com", "설명");
        Product product = new Product("상품", 1000, "http://img.com", category);
        Option option = new Option(product, "옵션A", 10);

        option.subtractQuantity(3);

        assertThat(option.getQuantity()).isEqualTo(7);
    }

    @Test
    @DisplayName("재고를 전량 차감할 수 있다")
    void subtractQuantity_전량차감() {
        Category category = new Category("테스트", "#000000", "http://img.com", "설명");
        Product product = new Product("상품", 1000, "http://img.com", category);
        Option option = new Option(product, "옵션A", 5);

        option.subtractQuantity(5);

        assertThat(option.getQuantity()).isEqualTo(0);
    }

    @Test
    @DisplayName("재고보다 많은 수량을 차감하면 예외가 발생한다")
    void subtractQuantity_재고부족_예외() {
        Category category = new Category("테스트", "#000000", "http://img.com", "설명");
        Product product = new Product("상품", 1000, "http://img.com", category);
        Option option = new Option(product, "옵션A", 5);

        assertThatThrownBy(() -> option.subtractQuantity(6))
            .isInstanceOf(IllegalArgumentException.class);
    }
}
