package com.whaa.knowledge.chat.pojo;

import com.baomidou.mybatisplus.annotation.*;

import java.time.LocalDateTime;

@TableName("chat_message")
public class ChatMessage {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long sessionId;
    private String role;
    private String content;
    private String citations;
    private LocalDateTime createdAt;

    public Long getId() {
        return id;
    }

    public void setId(Long x) {
        id = x;
    }

    public Long getSessionId() {
        return sessionId;
    }

    public void setSessionId(Long x) {
        sessionId = x;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String x) {
        role = x;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String x) {
        content = x;
    }

    public String getCitations() {
        return citations;
    }

    public void setCitations(String x) {
        citations = x;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime x) {
        createdAt = x;
    }
}
