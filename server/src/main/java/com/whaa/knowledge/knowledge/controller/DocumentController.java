package com.whaa.knowledge.knowledge.controller;
import com.whaa.knowledge.common.ApiResponse; import java.util.*; import org.springframework.security.core.Authentication; import org.springframework.web.bind.annotation.*; import org.springframework.web.multipart.MultipartFile;
import com.whaa.knowledge.knowledge.service.DocumentService;
import com.whaa.knowledge.knowledge.pojo.KnowledgeDocument;
@RestController @RequestMapping("/api/v1/admin/documents") public class DocumentController {
 private final DocumentService service;
 DocumentController(DocumentService service){this.service=service;}
 @GetMapping ApiResponse<List<KnowledgeDocument>> list(){return ApiResponse.ok(service.list());}
 @PostMapping(consumes="multipart/form-data") ApiResponse<KnowledgeDocument> upload(@RequestPart MultipartFile file,@RequestParam(required=false) Long categoryId,Authentication a)throws Exception{return ApiResponse.ok(service.upload(file,Long.parseLong(a.getName()),categoryId));}
 @PutMapping("/{id}/category") ApiResponse<KnowledgeDocument> updateCategory(@PathVariable long id,@RequestBody CategoryRequest request){return ApiResponse.ok(service.updateCategory(id,request.categoryId()));}
 @DeleteMapping("/{id}") ApiResponse<Void> delete(@PathVariable long id)throws Exception{service.delete(id);return ApiResponse.ok(null);}
 record CategoryRequest(Long categoryId){}
}
