package com.whaa.knowledge.knowledge.pojo;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

@TableName("knowledge_category")
public class KnowledgeCategory {
    @TableId(type = IdType.AUTO) private Long id;
    private String code;
    private String name;
    private Integer sortOrder;
    private Boolean enabled;
    public Long getId(){return id;} public void setId(Long value){id=value;}
    public String getCode(){return code;} public void setCode(String value){code=value;}
    public String getName(){return name;} public void setName(String value){name=value;}
    public Integer getSortOrder(){return sortOrder;} public void setSortOrder(Integer value){sortOrder=value;}
    public Boolean getEnabled(){return enabled;} public void setEnabled(Boolean value){enabled=value;}
}
