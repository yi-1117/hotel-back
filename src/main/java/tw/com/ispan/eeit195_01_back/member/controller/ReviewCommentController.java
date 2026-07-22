package tw.com.ispan.eeit195_01_back.member.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tw.com.ispan.eeit195_01_back.member.bean.ReviewCommentBean;
import tw.com.ispan.eeit195_01_back.member.dto.RootCommentDto;
import tw.com.ispan.eeit195_01_back.member.service.ReviewCommentService;

import java.util.List;

@RestController
@RequestMapping("/api/review-comments")
public class ReviewCommentController {

    @Autowired
    private ReviewCommentService reviewCommentService;

    // Authorization header 已由 JwtAuthFilter 驗證，這裡比對 token 裡的真實身份
    // 跟 request body 宣稱的 memberId 是否一致，防止用別人的身份留言。
    @PostMapping("/add")
    public ResponseEntity<?> addComment(@RequestBody ReviewCommentBean comment, HttpServletRequest request) {
        Integer tokenMemberId = (Integer) request.getAttribute("memberId");
        Integer memberId = comment.getMember().getMemberId();
        if (!tokenMemberId.equals(memberId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("只能用自己的身份留言");
        }

        Integer reviewId = comment.getReview().getReviewId();
        Integer parentCommentId = comment.getParentComment() != null
                ? comment.getParentComment().getCommentId()
                : null;
        Integer replyToMemberId = comment.getReplyToMember() != null
                ? comment.getReplyToMember().getMemberId()
                : null;

        if (parentCommentId != null) {
            Integer parentReviewId = reviewCommentService.getReviewIdByCommentId(parentCommentId);
            if (!reviewId.equals(parentReviewId)) {
                return ResponseEntity.badRequest().body("回覆失敗：子留言的 reviewId 與父留言不一致");
            }
        }

        ReviewCommentBean result = reviewCommentService.addComment(
                reviewId, memberId, comment.getContent(), parentCommentId, replyToMemberId);
        return ResponseEntity.ok(result);
    }

    // 主要 API：取得根留言 + 每則根留言的回覆（FB 模型），回傳 DTO
    @GetMapping("/with-replies/{reviewId}")
    public ResponseEntity<List<RootCommentDto>> getCommentsWithReplies(@PathVariable Integer reviewId) {
        return ResponseEntity.ok(reviewCommentService.getCommentsWithReplies(reviewId));
    }

    // 取得某條評論的根留言（舊 API，僅根留言）
    @GetMapping("/review/{reviewId}")
    public ResponseEntity<List<ReviewCommentBean>> getReviewComments(@PathVariable Integer reviewId) {
        return ResponseEntity.ok(reviewCommentService.getReviewComments(reviewId));
    }

    // 取得某則留言的所有回覆
    @GetMapping("/replies/{commentId}")
    public ResponseEntity<List<ReviewCommentBean>> getReplies(@PathVariable Integer commentId) {
        return ResponseEntity.ok(reviewCommentService.getReplies(commentId));
    }

    // 取得某留言的所有回覆（包含巢狀結構）
    @GetMapping("/thread/{commentId}")
    public ResponseEntity<List<ReviewCommentBean>> getCommentThread(@PathVariable Integer commentId) {
        return ResponseEntity.ok(reviewCommentService.getCommentThread(commentId));
    }
}
