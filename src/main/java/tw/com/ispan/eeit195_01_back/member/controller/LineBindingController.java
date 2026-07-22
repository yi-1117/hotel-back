package tw.com.ispan.eeit195_01_back.member.controller;

import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import tw.com.ispan.eeit195_01_back.member.bean.MemberDetailsBean;
import tw.com.ispan.eeit195_01_back.member.service.LineMessagingService;
import tw.com.ispan.eeit195_01_back.member.service.MemberDetailsService;

@RestController
@RequestMapping("/api/line")
public class LineBindingController {

     @Autowired
        private MemberDetailsService memberDetailsService; // 注入 MemberDetailsService

     @Autowired
        private LineMessagingService lineMessagingService;

        // ⚠ 沒有驗證 Authorization header：memberId 完全信任 request body，
        // 理論上任何人都能把任意 LINE userId 綁到任意會員身上。目前只靠前端流程
        // （密碼驗證通過才呼叫這裡）當作唯一防線，後端沒有再次確認。
        @PostMapping("/bind")
        public ResponseEntity<String> bindLineAccount(@RequestBody Map<String, Object> payload) {
            String lineUserId = (String) payload.get("lineUserId");
            Integer memberId = payload.get("memberId") != null
                    ? Integer.valueOf(payload.get("memberId").toString()) : null;

            if (lineUserId == null || lineUserId.isEmpty()) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("LINE 用戶 ID 無效");
            }
            if (memberId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("會員 ID 無效");
            }

            try {
                // 確認此 LINE userId 尚未被其他帳號綁定
                Optional<MemberDetailsBean> existingBinding = memberDetailsService.findBySocialMediaAccount(lineUserId);
                if (existingBinding.isPresent() && !existingBinding.get().getMemberId().equals(memberId)) {
                    return ResponseEntity.status(HttpStatus.CONFLICT).body("此 LINE 帳號已綁定其他會員");
                }

                // 將 LINE userId 綁定到指定會員
                memberDetailsService.bindLineToMember(memberId, lineUserId);

                // 發送綁定成功通知訊息
                lineMessagingService.pushText(lineUserId, "LINE 帳號綁定成功！");
                return ResponseEntity.ok("綁定成功");
            } catch (IllegalArgumentException e) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
            } catch (Exception e) {
                e.printStackTrace();
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("綁定失敗");
            }
        }
}
