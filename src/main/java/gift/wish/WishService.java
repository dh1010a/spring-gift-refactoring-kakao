package gift.wish;

import gift.common.ForbiddenException;
import gift.common.NotFoundException;
import gift.product.ProductRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;

@Service
public class WishService {
    private final WishRepository wishRepository;
    private final ProductRepository productRepository;

    WishService(WishRepository wishRepository, ProductRepository productRepository) {
        this.wishRepository = wishRepository;
        this.productRepository = productRepository;
    }

    @Transactional(readOnly = true)
    public Page<WishResponse> getWishes(Long memberId, Pageable pageable) {
        return wishRepository.findByMemberId(memberId, pageable).map(WishResponse::from);
    }

    @Transactional
    public WishResponse addWish(Long memberId, WishRequest request) {
        var product = productRepository.findById(request.productId())
            .orElseThrow(() -> new NotFoundException("상품을 찾을 수 없습니다. id=" + request.productId()));

        var existing = wishRepository.findByMemberIdAndProductId(memberId, product.getId()).orElse(null);
        if (existing != null) {
            return WishResponse.from(existing);
        }

        var saved = wishRepository.save(new Wish(memberId, product));
        return WishResponse.from(saved);
    }

    public boolean isDuplicate(Long memberId, Long productId) {
        return wishRepository.findByMemberIdAndProductId(memberId, productId).isPresent();
    }

    @Transactional
    public void removeWish(Long memberId, Long wishId) {
        var wish = wishRepository.findById(wishId)
            .orElseThrow(() -> new NotFoundException("위시를 찾을 수 없습니다. id=" + wishId));

        if (!wish.getMemberId().equals(memberId)) {
            throw new ForbiddenException("다른 회원의 위시를 삭제할 수 없습니다.");
        }

        wishRepository.delete(wish);
    }
}
