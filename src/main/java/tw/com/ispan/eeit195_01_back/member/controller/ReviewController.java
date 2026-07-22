package tw.com.ispan.eeit195_01_back.member.controller;

import java.util.List;
import java.util.Optional;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.tags.Tag;
import tw.com.ispan.eeit195_01_back.member.bean.MemberBean;
import tw.com.ispan.eeit195_01_back.member.bean.ReviewBean;
import tw.com.ispan.eeit195_01_back.member.service.MemberService;
import tw.com.ispan.eeit195_01_back.member.service.ReviewService;

@RestController
@RequestMapping("/api/reviews")
@Tag(name = "ReviewController", description = "評論相關 API")
public class ReviewController {

    @Autowired
    private ReviewService reviewService;

    @Autowired
    private MemberService memberService;

    // Authorization header 已由 JwtAuthFilter 驗證，這裡比對 token 裡的真實身份
    // 跟 request body 宣稱的 memberId 是否一致，做法跟個人資料編輯那支一樣，
    // 防止有人冒用別人的 memberId 發表評論。
    @PostMapping
    public ResponseEntity<ReviewBean> addReview(@RequestBody ReviewBean review, HttpServletRequest request) {
        try {
            Integer tokenMemberId = (Integer) request.getAttribute("memberId");
            Integer memberId = review.getMember().getMemberId();
            if (!tokenMemberId.equals(memberId)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(null);
            }

            MemberBean member = memberService.getMemberById(memberId);
            review.setMember(member);

            ReviewBean savedReview = reviewService.saveReview(review);

            return ResponseEntity.status(HttpStatus.CREATED).body(savedReview);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(null);
        }
    }

    @GetMapping
    public ResponseEntity<List<ReviewBean>> getAllReviews() {
        return ResponseEntity.ok(reviewService.getAllReviews());
    }

    @GetMapping("/{reviewId}")
    public ResponseEntity<ReviewBean> getReviewById(@PathVariable Integer reviewId) {
        Optional<ReviewBean> review = reviewService.getReviewById(reviewId);
        return review.map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/member/{memberId}")
    public ResponseEntity<List<ReviewBean>> getReviewsByMemberId(@PathVariable Integer memberId) {
        return ResponseEntity.ok(reviewService.getReviewsByMemberId(memberId));
    }

    // 同樣先比對 token 身份跟 request body 宣稱的 memberId 一致，
    // ReviewService.updateReview 內部再比對這則評論實際的擁有者——兩層檢查缺一不可：
    // 前者防止冒用他人身份，後者防止「用自己的身份改別人的評論」。
    @PutMapping("/{reviewId}")
    public ResponseEntity<ReviewBean> updateReview(@PathVariable Integer reviewId, @RequestBody ReviewBean review,
            HttpServletRequest request) {
        try {
            Integer tokenMemberId = (Integer) request.getAttribute("memberId");
            if (!tokenMemberId.equals(review.getMember().getMemberId())) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(null);
            }

            ReviewBean updatedReview = reviewService.updateReview(reviewId, review);
            return ResponseEntity.ok(updatedReview);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(null);
        }
    }

    // 刪除沒有帶 memberId 可以比對，改成先查出這則評論實際的擁有者，
    // 跟 token 裡的身份比對，不一致就拒絕。
    @DeleteMapping("/{reviewId}")
    public ResponseEntity<String> deleteReview(@PathVariable Integer reviewId, HttpServletRequest request) {
        Integer tokenMemberId = (Integer) request.getAttribute("memberId");
        Optional<ReviewBean> reviewOpt = reviewService.getReviewById(reviewId);
        if (reviewOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        if (!tokenMemberId.equals(reviewOpt.get().getMember().getMemberId())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("無權限刪除他人的評論");
        }

        boolean deleted = reviewService.deleteReview(reviewId);
        return deleted ? ResponseEntity.ok("刪除成功") : ResponseEntity.notFound().build();
    }
}
