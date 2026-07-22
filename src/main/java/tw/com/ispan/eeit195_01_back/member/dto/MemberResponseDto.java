package tw.com.ispan.eeit195_01_back.member.dto;

import java.time.LocalDateTime;

import lombok.Getter;
import tw.com.ispan.eeit195_01_back.member.bean.MemberBean;
import tw.com.ispan.eeit195_01_back.member.bean.MemberStatus;

// 查詢類端點（search / getById / getAll）專用的回應形狀，刻意不包含 password。
// 不管欄位裡存的是明文還是 BCrypt 雜湊值，前端都用不到這個欄位，直接回傳整個
// MemberBean 只是讓密碼資料多一個不必要的外洩管道——這個 DTO 從一開始就不放
// password 進去，序列化成 JSON 時自然不會出現，不用靠開發者每次都記得排除。
@Getter
public class MemberResponseDto {
    private final Integer memberId;
    private final String email;
    private final MemberStatus status;
    private final Boolean isVerified;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;

    public MemberResponseDto(MemberBean member) {
        this.memberId = member.getMemberId();
        this.email = member.getEmail();
        this.status = member.getStatus();
        this.isVerified = member.getIsVerified();
        this.createdAt = member.getCreatedAt();
        this.updatedAt = member.getUpdatedAt();
    }
}
