package tw.com.ispan.eeit195_01_back.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

// 集中在一個地方宣告要用哪種雜湊演算法。之後如果想換掉 BCrypt
// （例如換成 Argon2），只要改這裡回傳的實作，MemberController、
// PasswordResetService 這些注入 PasswordEncoder 的地方完全不用動。
@Configuration
public class PasswordEncoderConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
