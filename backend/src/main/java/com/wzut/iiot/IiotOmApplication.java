package com.wzut.iiot;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.io.File;

@SpringBootApplication
@MapperScan("com.wzut.iiot.mapper")
public class IiotOmApplication {

    public static void main(String[] args) {
        // 确保 SQLite 持久化数据库目录存在
        File dataDir = new File("./data");
        if (!dataDir.exists()) {
            dataDir.mkdirs();
        }
        SpringApplication.run(IiotOmApplication.class, args);
    }
}
