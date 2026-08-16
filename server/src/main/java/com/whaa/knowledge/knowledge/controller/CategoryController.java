package com.whaa.knowledge.knowledge.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.whaa.knowledge.common.ApiResponse;
import com.whaa.knowledge.knowledge.mapper.CategoryMapper;
import com.whaa.knowledge.knowledge.pojo.KnowledgeCategory;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class CategoryController {
    private final CategoryMapper categories;
    CategoryController(CategoryMapper categories){this.categories=categories;}
    @GetMapping("/knowledge/categories") ApiResponse<List<KnowledgeCategory>> available(){return ApiResponse.ok(categories.selectList(new QueryWrapper<KnowledgeCategory>().eq("enabled",true).orderByAsc("sort_order").orderByAsc("id")));}
    @GetMapping("/admin/knowledge/categories") ApiResponse<List<KnowledgeCategory>> all(){return ApiResponse.ok(categories.selectList(new QueryWrapper<KnowledgeCategory>().orderByAsc("sort_order").orderByAsc("id")));}
    @PostMapping("/admin/knowledge/categories") ApiResponse<KnowledgeCategory> create(@RequestBody CategoryRequest body){var category=new KnowledgeCategory();category.setCode(body.code().trim().toUpperCase());category.setName(body.name().trim());category.setSortOrder(body.sortOrder()==null?0:body.sortOrder());category.setEnabled(body.enabled()==null||body.enabled());categories.insert(category);return ApiResponse.ok(category);}
    @PutMapping("/admin/knowledge/categories/{id}") ApiResponse<KnowledgeCategory> update(@PathVariable long id,@RequestBody CategoryRequest body){var category=categories.selectById(id);if(category==null)throw new IllegalArgumentException("分类不存在");category.setCode(body.code().trim().toUpperCase());category.setName(body.name().trim());category.setSortOrder(body.sortOrder()==null?0:body.sortOrder());category.setEnabled(body.enabled()==null||body.enabled());categories.updateById(category);return ApiResponse.ok(category);}
    record CategoryRequest(@NotBlank String code,@NotBlank String name,Integer sortOrder,Boolean enabled){}
}
