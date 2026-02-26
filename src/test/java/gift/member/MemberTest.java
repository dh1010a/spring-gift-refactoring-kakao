package gift.member;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MemberTest {

    @Test
    @DisplayName("포인트를 충전하면 잔액이 증가한다")
    void chargePoint_양수금액_포인트증가() {
        Member member = new Member("test@test.com", "password");

        member.chargePoint(1000);

        assertThat(member.getPoint()).isEqualTo(1000);
    }

    @Test
    @DisplayName("포인트를 여러 번 충전하면 누적된다")
    void chargePoint_여러번충전_누적() {
        Member member = new Member("test@test.com", "password");

        member.chargePoint(1000);
        member.chargePoint(2000);

        assertThat(member.getPoint()).isEqualTo(3000);
    }

    @Test
    @DisplayName("0 이하 금액을 충전하면 예외가 발생한다")
    void chargePoint_0이하_예외() {
        Member member = new Member("test@test.com", "password");

        assertThatThrownBy(() -> member.chargePoint(0))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> member.chargePoint(-100))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("포인트를 차감하면 잔액이 감소한다")
    void deductPoint_정상_차감() {
        Member member = new Member("test@test.com", "password");
        member.chargePoint(5000);

        member.deductPoint(3000);

        assertThat(member.getPoint()).isEqualTo(2000);
    }

    @Test
    @DisplayName("잔액보다 큰 금액을 차감하면 예외가 발생한다")
    void deductPoint_잔액부족_예외() {
        Member member = new Member("test@test.com", "password");
        member.chargePoint(1000);

        assertThatThrownBy(() -> member.deductPoint(2000))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("0 이하 금액을 차감하면 예외가 발생한다")
    void deductPoint_0이하_예외() {
        Member member = new Member("test@test.com", "password");
        member.chargePoint(1000);

        assertThatThrownBy(() -> member.deductPoint(0))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> member.deductPoint(-100))
            .isInstanceOf(IllegalArgumentException.class);
    }
}
