package tw.com.ispan.eeit195_01_back.member.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import tw.com.ispan.eeit195_01_back.member.bean.MemberBean;
import tw.com.ispan.eeit195_01_back.member.repository.MemberRepository;

// 一次性遷移：這次改用密碼雜湊之前，資料庫裡的密碼都是明文。這支程式在應用程式
// 啟動時跑一次，把「看起來還沒被雜湊過」的密碼轉成 BCrypt 雜湊值存回去。
//
// 「看起來還沒被雜湊過」的判斷方式：BCrypt 雜湊值固定以 $2a$/$2b$/$2y$ 開頭，
// 明文密碼幾乎不可能剛好長這樣，所以用這個前綴當判斷依據。
//
// 這個設計是「冪等」的（跑幾次結果都一樣）：第一次跑會把舊的明文密碼轉掉，
// 之後每次應用程式重啟再跑這支程式，資料庫裡的密碼已經全部是 $2 開頭，
// 篩選條件不會再選到任何一筆，什麼事都不會發生——不會把雜湊值再雜湊一次
// （那樣會讓所有人的密碼全部失效，因為 matches() 只認得對原始明文算出的雜湊）。
@Component
public class LegacyPasswordMigration implements CommandLineRunner {

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        List<MemberBean> toMigrate = memberRepository.findAll().stream()
                .filter(member -> member.getPassword() != null && !member.getPassword().startsWith("$2"))
                .toList();

        if (toMigrate.isEmpty()) {
            return;
        }

        toMigrate.forEach(member -> member.setPassword(passwordEncoder.encode(member.getPassword())));
        memberRepository.saveAll(toMigrate);

        System.out.println("[LegacyPasswordMigration] 已將 " + toMigrate.size() + " 筆會員密碼轉換為 BCrypt 雜湊值");
    }
}
