package tw.com.ispan.eeit195_01_back.member.service;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tw.com.ispan.eeit195_01_back.member.bean.MemberBean;
import tw.com.ispan.eeit195_01_back.member.bean.ReviewBean;
import tw.com.ispan.eeit195_01_back.member.bean.ReviewCommentBean;
import tw.com.ispan.eeit195_01_back.member.dto.RootCommentDto;
import tw.com.ispan.eeit195_01_back.member.repository.ReviewCommentRepository;

@Service
public class ReviewCommentService {

    @Autowired
    private ReviewCommentRepository reviewCommentRepository;

    // 新增留言或回覆（replyToMemberId 為 @mention 對象，可為 null）
    public ReviewCommentBean addComment(Integer reviewId, Integer memberId, String content,
            Integer parentCommentId, Integer replyToMemberId) {

        ReviewCommentBean comment = new ReviewCommentBean();
        comment.setReview(new ReviewBean());
        comment.getReview().setReviewId(reviewId);
        comment.setMember(new MemberBean());
        comment.getMember().setMemberId(memberId);
        comment.setContent(content);

        if (parentCommentId != null) {
            ReviewCommentBean parent = reviewCommentRepository.findById(parentCommentId)
                    .orElseThrow(() -> new RuntimeException("根留言不存在"));

            if (parent.getParentComment() != null) {
                throw new RuntimeException("只允許回覆根留言");
            }
            comment.setParentComment(parent);
        }

        // 記錄 @mention 對象（回覆別人的回覆時使用）
        if (replyToMemberId != null) {
            MemberBean replyTo = new MemberBean();
            replyTo.setMemberId(replyToMemberId);
            comment.setReplyToMember(replyTo);
        }

        return reviewCommentRepository.save(comment);
    }

    // 根據 commentId 查詢對應的 reviewId
    public Integer getReviewIdByCommentId(Integer commentId) {
        ReviewCommentBean parentComment = reviewCommentRepository.findById(commentId)
                .orElseThrow(() -> new IllegalArgumentException("找不到父留言"));
        return parentComment.getReview().getReviewId();
    }

    // 取得評論底下的根留言（不含回覆，僅用於舊 API 相容）
    public List<ReviewCommentBean> getReviewComments(Integer reviewId) {
        return reviewCommentRepository.findByReviewReviewIdAndParentCommentIsNull(reviewId);
    }

    // 取得根留言 + 每則根留言的回覆，回傳 DTO（主要 API）
    @Transactional(readOnly = true)
    public List<RootCommentDto> getCommentsWithReplies(Integer reviewId) {
        List<ReviewCommentBean> roots = reviewCommentRepository
                .findByReviewReviewIdAndParentCommentIsNull(reviewId);
        return roots.stream()
                .map(RootCommentDto::new)
                .collect(Collectors.toList());
    }

    // 取得某則留言的所有回覆
    public List<ReviewCommentBean> getReplies(Integer commentId) {
        return reviewCommentRepository.findByParentCommentCommentId(commentId);
    }

    // 取得某則留言的所有回覆（遞迴方式）
    public List<ReviewCommentBean> getCommentThread(Integer commentId) {
        ReviewCommentBean comment = reviewCommentRepository.findById(commentId)
                .orElseThrow(() -> new RuntimeException("留言不存在"));
        return buildThread(comment);
    }

    private List<ReviewCommentBean> buildThread(ReviewCommentBean comment) {
        List<ReviewCommentBean> replies = reviewCommentRepository
                .findByParentCommentCommentId(comment.getCommentId());
        for (ReviewCommentBean reply : replies) {
            reply.setReplies(buildThread(reply));
        }
        return replies;
    }
}
