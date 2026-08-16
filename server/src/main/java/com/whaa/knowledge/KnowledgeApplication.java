package com.whaa.knowledge;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@EnableAsync
@MapperScan({
        "com.whaa.knowledge.auth.mapper",
        "com.whaa.knowledge.chat.mapper",
        "com.whaa.knowledge.knowledge.mapper"
})
@SpringBootApplication
public class KnowledgeApplication {
  public static void main(String[] args) { SpringApplication.run(KnowledgeApplication.class, args); }
}
