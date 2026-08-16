package com.whaa.knowledge.knowledge.pojo;

import com.baomidou.mybatisplus.annotation.*;

import java.time.LocalDateTime;

@TableName("knowledge_document")
public class KnowledgeDocument {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String filename;
    private String objectKey;
    private String contentType;
    private Long size;
    private Long categoryId;
    private String status;
    private String errorMessage;
    private Long createdBy;
    private LocalDateTime createdAt;

    public Long getId() {
        return id;
    }

    public void setId(Long x) {
        id = x;
    }

    public String getFilename() {
        return filename;
    }

    public void setFilename(String x) {
        filename = x;
    }

    public String getObjectKey() {
        return objectKey;
    }

    public void setObjectKey(String x) {
        objectKey = x;
    }

    public String getContentType() {
        return contentType;
    }

    public void setContentType(String x) {
        contentType = x;
    }

    public Long getSize() {
        return size;
    }

    public void setSize(Long x) {
        size = x;
    }
    public Long getCategoryId(){return categoryId;}
    public void setCategoryId(Long x){categoryId=x;}

    public String getStatus() {
        return status;
    }

    public void setStatus(String x) {
        status = x;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String x) {
        errorMessage = x;
    }

    public Long getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(Long x) {
        createdBy = x;
    }
}
