package cn.xxx.doc_rag_system;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 课程知识库问答系统（RAG）后端入口。
 * 架构见《系统设计说明书》3.1：Spring Boot 3 单体，前后端分离。
 */
@SpringBootApplication
public class DocRagSystemApplication {

    public static void main(String[] args) {
        SpringApplication.run(DocRagSystemApplication.class, args);
    }
}
