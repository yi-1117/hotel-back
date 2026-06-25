package tw.com.ispan.eeit195_01_back.member.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import lombok.Data;
import tw.com.ispan.eeit195_01_back.member.bean.ReviewCommentBean;

@Data
public class RootCommentDto {

    private Integer commentId;
    private Integer reviewId;
    private String content;
    private LocalDateTime createdAt;
    private Integer memberId;
    private String memberEmail;
    private List<ReplyDto> replies;

    public RootCommentDto(ReviewCommentBean bean) {
        this.commentId = bean.getCommentId();
        this.reviewId = bean.getReview().getReviewId();
        this.content = bean.getContent();
        this.createdAt = bean.getCreatedAt();
        this.memberId = bean.getMember().getMemberId();
        this.memberEmail = bean.getMember().getEmail();
        this.replies = bean.getReplies().stream()
                .map(ReplyDto::new)
                .collect(Collectors.toList());
    }
}
