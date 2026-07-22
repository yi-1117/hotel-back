package tw.com.ispan.eeit195_01_back.member.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import tw.com.ispan.eeit195_01_back.member.service.ReviewLikeService;

@RestController
@RequestMapping("/api/review-likes")
public class ReviewLikeController {

    @Autowired
    private ReviewLikeService reviewLikeService;

    // Authorization header 已由 JwtAuthFilter 驗證，這裡比對 token 裡的真實身份
    // 跟 query string 宣稱的 memberId 是否一致，防止用別人的身份按讚。
    @PostMapping("/toggle")
    public ResponseEntity<String> toggleLike(@RequestParam Integer reviewId, @RequestParam Integer memberId,
            HttpServletRequest request) {
        Integer tokenMemberId = (Integer) request.getAttribute("memberId");
        if (!tokenMemberId.equals(memberId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("只能用自己的身份按讚");
        }

        boolean liked = reviewLikeService.toggleLike(reviewId, memberId);
        return ResponseEntity.ok(liked ? "已按讚" : "已取消按讚");
    }
}
