package tw.com.ispan.eeit195_01_back.member.dto;

import java.time.LocalDateTime;

import lombok.Data;
import tw.com.ispan.eeit195_01_back.member.bean.ReviewCommentBean;

@Data
public class ReplyDto {

    private Integer commentId;
    private String content;
    private LocalDateTime createdAt;
    private Integer memberId;
    private String memberEmail;
    private Integer replyToMemberId;
    private String replyToMemberEmail;

    public ReplyDto(ReviewCommentBean bean) {
        this.commentId = bean.getCommentId();
        this.content = bean.getContent();
        this.createdAt = bean.getCreatedAt();
        this.memberId = bean.getMember().getMemberId();
        this.memberEmail = bean.getMember().getEmail();

        if (bean.getReplyToMember() != null) {
            this.replyToMemberId = bean.getReplyToMember().getMemberId();
            this.replyToMemberEmail = bean.getReplyToMember().getEmail();
        }
    }
}
