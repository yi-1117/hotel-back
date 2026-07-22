package tw.com.ispan.eeit195_01_back.member.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import tw.com.ispan.eeit195_01_back.member.bean.MemberBean;
import tw.com.ispan.eeit195_01_back.member.bean.MemberStatus;
import tw.com.ispan.eeit195_01_back.member.dto.ChangePasswordDto;
import tw.com.ispan.eeit195_01_back.member.dto.LoginRequestDto;
import tw.com.ispan.eeit195_01_back.member.dto.MemberResponseDto;
import tw.com.ispan.eeit195_01_back.member.service.JwtService;
import tw.com.ispan.eeit195_01_back.member.service.MemberDetailsService;
import tw.com.ispan.eeit195_01_back.member.service.MemberService;
import tw.com.ispan.eeit195_01_back.member.service.VerificationEmailService;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/members")
public class MemberController {

    @Autowired
    private MemberService memberService;

    @SuppressWarnings("unused")
    @Autowired
    private MemberDetailsService memberDetailsService;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private VerificationEmailService verificationEmailService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    // 回傳 Page<MemberResponseDto>，不是 Page<MemberBean>——避免密碼欄位
    // （即使是雜湊值）被序列化進回應。Page.map() 會保留分頁資訊（總筆數、
    // 總頁數等），只把每一筆內容從 MemberBean 轉成 MemberResponseDto。
    @GetMapping("/search")
    public Page<MemberResponseDto> searchMembers(
            @RequestParam Optional<String> search, // 搜尋條件，可選填
            @RequestParam Optional<String> status, // 會員狀態，可選填
            @RequestParam Optional<Boolean> isVerified, // 是否驗證，可選填
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        String searchQuery = search.orElse(""); // 預設為空字串
        String statusQuery = status.orElse(""); // 預設為空字串
        Boolean verified = isVerified.orElse(null); // 預設為 null（代表不篩選）

        Pageable pageable = PageRequest.of(page, size);

        return memberService.searchMembers(searchQuery, statusQuery, verified, pageable)
                .map(MemberResponseDto::new);
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody LoginRequestDto loginRequest) {
        Map<String, Object> response = new HashMap<>();

        Optional<MemberBean> foundMemberOpt = memberService.findByEmail(loginRequest.getEmail());

        if (foundMemberOpt.isEmpty()) {
            response.put("status", "error");
            response.put("message", "Invalid email or password");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }

        MemberBean foundMember = foundMemberOpt.get();

        if (!foundMember.getIsVerified()) {
            response.put("status", "error");
            response.put("memberId", foundMember.getMemberId());
            response.put("message", "您的信箱尚未驗證，請先驗證您的信箱。");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
        }

        // matches() 的第一個參數是使用者剛打的明文密碼，第二個是資料庫存的 BCrypt 雜湊值；
        // 不能用 .equals() 比較兩個雜湊值，因為同一組明文每次雜湊出來的字串都不同，
        // matches() 會利用雜湊值裡帶的 salt 資訊重新計算一次再比對。
        if (!passwordEncoder.matches(loginRequest.getPassword(), foundMember.getPassword())) {
            response.put("status", "error");
            response.put("message", "Invalid email or password");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }

        if (foundMember.getStatus() != MemberStatus.ACTIVE) {
            response.put("status", foundMember.getStatus());
            response.put("memberId", foundMember.getMemberId());
            response.put("message", "非活躍狀態，無法登入");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
        }

        // 產生 JWT
        String token = jwtService.generateToken(foundMember.getMemberId());

        response.put("message", "Login successful");
        response.put("memberId", foundMember.getMemberId());
        response.put("status", foundMember.getStatus());
        response.put("token", token); // 回傳 JWT
        return ResponseEntity.ok(response);
    }


    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> registerMember(@RequestBody MemberBean member) {
        Map<String, Object> response = new HashMap<>();

        // 檢查 Email 是否唯一
        Optional<MemberBean> existingMemberOpt = memberService.findByEmail(member.getEmail());
        if (existingMemberOpt.isPresent()) {
            MemberBean existingMember = existingMemberOpt.get();
            // 如果找到已註冊的會員，回傳是否已驗證
            boolean isVerified = existingMember.getIsVerified(); // 假設會員有這個字段
            response.put("status", "success");
            response.put("message", "Email is already registered");
            response.put("memberId", existingMember.getMemberId()); // 已註冊的會員 ID
            response.put("isVerified", isVerified); // 已註冊，但根據是否驗證返回狀態
            return ResponseEntity.ok(response);
        }

        // 設定 Status
        if (!setMemberStatus(member)) {
            return createErrorResponse("Invalid status value", HttpStatus.BAD_REQUEST);
        }

        // 註冊會員，注意這裡會員尚未設置 password
        MemberBean savedMember = memberService.registerMember(member);

        // 這裡刻意不建立 MemberDetailsBean：詳細資料改由 complete-password 之後、
        // 前端 submitDetails() 呼叫 POST /details/{memberId} 建立，避免流程中斷在這裡時
        // 留下一筆密碼未設定、資料也未填的殘缺會員。下方註解掉的程式碼是改動前的作法，
        // 保留是為了對照，已確認不需要，可安全刪除。
        // try {
        // MemberDetailsBean memberDetails = new MemberDetailsBean();
        // memberDetails.setMemberBean(savedMember); // 設定會員詳細資料的關聯
        // memberDetailsService.saveOrUpdateDetails(memberDetails); // 保存會員詳細資料
        // } catch (Exception e) {
        // response.put("status", "error");
        // response.put("message", "Failed to create member details: " +
        // e.getMessage());
        // return
        // ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        // }

        response.put("status", "success");
        response.put("message", "Member registered successfully");
        response.put("memberId", savedMember.getMemberId()); // 取得資料庫自動生成的 memberId
        response.put("isVerified", false); // 默認為未驗證

        return ResponseEntity.status(HttpStatus.CREATED).body(response); // 回傳包含 memberId 的成功訊息
    }

    @GetMapping("/find-by-email")
    public ResponseEntity<?> findByEmail(@RequestParam String email) {
        // 查詢會員資料
        Optional<MemberBean> memberOpt = memberService.findByEmail(email);

        // 如果找不到會員，回應錯誤訊息
        if (memberOpt.isEmpty()) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("status", "error");
            errorResponse.put("message", "No member found with this email");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(errorResponse);
        }

        // 如果找到會員，回應成功訊息
        MemberBean member = memberOpt.get();
        Map<String, Object> response = new HashMap<>();
        response.put("status", "success");
        response.put("memberId", member.getMemberId());
        return ResponseEntity.ok(response);
    }

    @PostMapping("/complete-password")
    public ResponseEntity<Map<String, Object>> completeRegistration(@RequestBody Map<String, Object> requestData) {
        Integer memberId = Integer.valueOf(requestData.get("memberId").toString());
        String password = (String) requestData.get("password");

        Map<String, Object> response = new HashMap<>();

        // 根據 memberId 查詢會員
        MemberBean member = memberService.findMemberById(memberId)
                .orElseThrow(() -> new IllegalArgumentException("Member not found"));

        // 確保該會員已驗證
        if (!member.getIsVerified()) {
            return createErrorResponse("Member not verified", HttpStatus.BAD_REQUEST);
        }

        // 設置密碼並標註為已驗證。encode() 每次呼叫都會產生不同的雜湊字串
        // （內建隨機 salt），這是正常現象，不代表出錯——資料庫存的是雜湊值，
        // 不是明文，之後只能用 passwordEncoder.matches() 驗證，沒辦法反查回明文。
        member.setPassword(passwordEncoder.encode(password));

        // 設置為已驗證
        member.setIsVerified(true);

        // 更新會員資料
        member.setUpdatedAt(LocalDateTime.now());
        memberService.saveMember(member);

        // 產生 JWT 供後續步驟使用（如 submitDetails）
        String token = jwtService.generateToken(member.getMemberId());

        // 回應成功訊息
        response.put("status", "success");
        response.put("message", "Registration complete and member verified");
        response.put("memberId", member.getMemberId());
        response.put("token", token);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<MemberResponseDto> getMemberById(@PathVariable Integer id) {
        Optional<MemberBean> member = memberService.findMemberById(id);
        return member.map(MemberResponseDto::new)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping
    public ResponseEntity<Page<MemberResponseDto>> getAllMembers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<MemberResponseDto> members = memberService.findAllMembers(pageable)
                .map(MemberResponseDto::new);
        return ResponseEntity.ok(members);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteMember(@PathVariable Integer id) {
        Map<String, String> response = new HashMap<>();

        // 檢查會員是否存在
        Optional<MemberBean> memberOptional = memberService.findMemberById(id);
        if (!memberOptional.isPresent()) {
            response.put("status", "error");
            response.put("message", "Member not found. Unable to delete.");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response); // HTTP 404
        }

        MemberBean member = memberOptional.get();

        // 檢查該會員是否有未驗證的信箱記錄
        if (verificationEmailService.hasUnverifiedEmail(member)) {
            response.put("status", "error");
            response.put("message", "Cannot delete member. Email verification is incomplete.");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response); // HTTP 403
        }

        // 如果存在，執行刪除
        try {
            memberService.deleteMember(id);
            response.put("status", "success");
            response.put("message", "Member deleted successfully.");
            return ResponseEntity.ok(response); // HTTP 200
        } catch (Exception e) {
            response.put("status", "error");
            response.put("message", "Failed to delete member. Reason: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response); // HTTP 500
        }
    }

    @PutMapping("/soft-delete/{id}")
    public ResponseEntity<Map<String, String>> softDeleteMember(@PathVariable Integer id) {
        Map<String, String> response = new HashMap<>();

        // 確認會員是否存在
        Optional<MemberBean> optionalMember = memberService.findMemberById(id);
        if (!optionalMember.isPresent()) {
            response.put("status", "error");
            response.put("message", "會員不存在");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }

        MemberBean memberBean = optionalMember.get();
        if (memberBean.getStatus() == MemberStatus.INACTIVE) {
            response.put("status", "error");
            response.put("message", "該會員已經是非活動狀態");
            return ResponseEntity.badRequest().body(response);
        }

        // 更新會員狀態為 INACTIVE
        memberBean.setStatus(MemberStatus.INACTIVE);
        memberService.saveMember(memberBean); // 儲存更新
        response.put("status", "success");
        response.put("message", "會員狀態已更新為 INACTIVE");
        return ResponseEntity.ok(response);
    }

    @PutMapping("/reactivate/{memberId}")
    public String reactivateMember(@PathVariable Integer memberId) {
        memberService.reactivateMember(memberId);
        return "會員已成功恢復為正常狀態";
    }

    // ⚠ 未驗證 Authorization header，任何人知道 memberId 與舊密碼就能觸發。
    // 前端 EditPassword.vue 目前呼叫的是 PUT /change-password（無路徑參數），
    // 跟這裡的路徑對不上，這支功能目前實際上打不通，兩邊要一起修才會生效。
    @PutMapping("/change-password/{memberId}")
    public ResponseEntity<?> updatePassword(
            @PathVariable Integer memberId,
            @RequestBody ChangePasswordDto changePasswordDto) {

        try {
            // 查找會員
            Optional<MemberBean> existingMemberOpt = memberService.findMemberById(memberId);
            if (existingMemberOpt.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Member not found");
            }

            MemberBean existingMember = existingMemberOpt.get();

            // 驗證舊密碼：拿使用者輸入的明文跟資料庫的雜湊值比對
            if (!passwordEncoder.matches(changePasswordDto.getOldPassword(), existingMember.getPassword())) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("舊密碼錯誤");
            }

            // 新舊密碼不能相同：一樣要用 matches()，不能拿新密碼明文去跟舊密碼的雜湊值做 .equals()
            if (passwordEncoder.matches(changePasswordDto.getNewPassword(), existingMember.getPassword())) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("舊密碼與新密碼不能相同");
            }

            // 更新密碼：新密碼一樣要先雜湊過才能存
            existingMember.setPassword(passwordEncoder.encode(changePasswordDto.getNewPassword()));
            existingMember.setUpdatedAt(LocalDateTime.now());

            memberService.updateMember(memberId, existingMember);

            return ResponseEntity.ok("密碼更新成功");

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("An error occurred while updating the password");
        }
    }

    @SuppressWarnings("unused")
    private boolean isEmailUnique(String email, Integer excludeId) {
        Optional<MemberBean> existingMember = memberService.findByEmail(email);
        return existingMember
                .map(member -> member.getMemberId().equals(excludeId)) // 如果有值，檢查條件
                .orElse(true); // 如果 Optional 沒有值，認為是唯一
    }

    private boolean setMemberStatus(MemberBean member) {
        if (member.getStatus() == null) {
            member.setStatus(MemberStatus.ACTIVE);
            return true;
        }
        try {
            member.setStatus(MemberStatus.valueOf(member.getStatus().name()));
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    public ResponseEntity<Map<String, Object>> createErrorResponse(String message, HttpStatus status) {
        Map<String, Object> errorResponse = new HashMap<>();
        errorResponse.put("status", "error");
        errorResponse.put("message", message);
        return ResponseEntity.status(status).body(errorResponse);
    }
}
