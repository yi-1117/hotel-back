package tw.com.ispan.eeit195_01_back.member.dto;

import lombok.Data;

// 登入端點專用的輸入形狀，只放 email、password 兩個欄位。跟直接用
// MemberBean 接收比起來，這裡的方法簽章能直接說明登入需要哪些欄位，
// 不用讀完整支方法才知道實際用到什麼。
@Data
public class LoginRequestDto {
    private String email;
    private String password;
}
