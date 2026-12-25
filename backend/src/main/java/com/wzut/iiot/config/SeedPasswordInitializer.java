package com.wzut.iiot.config;

import com.wzut.iiot.entity.SysUser;
import com.wzut.iiot.mapper.UserMapper;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 首次启动时确保种子演示账号使用标准 BCrypt 加盐哈希密码
 */
@Component
public class SeedPasswordInitializer implements CommandLineRunner {

    private static final String PLACEHOLDER = "$2a$10$7EqJtq98hPqEX7fNZaFWoOHi6cR7b4b8mV8K/0N0K0k0k0k0k0k0k";

    private static final Map<String, String> SEED_PASSWORDS = Map.of(
            "admin", "Admin123",
            "engineer1", "Eng12345",
            "operator1", "Oper1234",
            "operator2", "Oper1234"
    );

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    public SeedPasswordInitializer(UserMapper userMapper, PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        SEED_PASSWORDS.forEach((username, rawPassword) -> {
            SysUser user = userMapper.findByUsername(username);
            if (user != null && (user.getPasswordHash() == null
                    || user.getPasswordHash().length() != 60
                    || PLACEHOLDER.equals(user.getPasswordHash()))) {
                userMapper.updatePasswordHash(user.getId(), passwordEncoder.encode(rawPassword));
            }
        });
    }
}
