package com.whaa.knowledge.knowledge.service;

import com.whaa.knowledge.config.AppProperties;
import com.whaa.knowledge.knowledge.pojo.KnowledgeDocument;
import com.whaa.knowledge.knowledge.mapper.DocumentMapper;
import com.whaa.knowledge.knowledge.mapper.CategoryMapper;
import io.minio.*;

import java.time.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

import org.apache.tika.Tika;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class DocumentService {
    private static final Set<String> EXTENSIONS = Set.of("pdf", "doc", "docx", "ppt", "pptx", "txt", "md", "markdown", "xlsx");
    private final DocumentMapper mapper;
    private final MinioClient minio;
    private final AppProperties app;
    private final VectorStore vectors;
    private final CategoryMapper categories;
    private final Map<Long, Object> documentLocks = new ConcurrentHashMap<>();

    DocumentService(DocumentMapper mapper, MinioClient minio, AppProperties app, VectorStore vectors, CategoryMapper categories) {
        this.mapper = mapper;
        this.minio = minio;
        this.app = app;
        this.vectors = vectors;
        this.categories = categories;
    }

    public KnowledgeDocument upload(MultipartFile file, long userId, Long categoryId) throws Exception {
        String name = Objects.requireNonNull(file.getOriginalFilename());
        String ext = name.substring(name.lastIndexOf('.') + 1).toLowerCase();
        if (!EXTENSIONS.contains(ext)) throw new IllegalArgumentException("不支持的文件类型");
        if(categoryId!=null && categories.selectById(categoryId)==null) throw new IllegalArgumentException("知识分类不存在");
        ensureBucket();
        String key = LocalDate.now() + "/" + UUID.randomUUID() + "-" + name;
        minio.putObject(PutObjectArgs.builder().bucket(app.minio().bucket()).object(key).stream(file.getInputStream(), file.getSize(), -1).contentType(file.getContentType()).build());
        var d = new KnowledgeDocument();
        d.setFilename(name);
        d.setObjectKey(key);
        d.setContentType(file.getContentType());
        d.setSize(file.getSize());
        d.setCategoryId(categoryId);
        d.setStatus("PENDING");
        d.setCreatedBy(userId);
        mapper.insert(d);
        vectorize(d.getId());
        return d;
    }

    @Async
    public void vectorize(long id) {
        synchronized (documentLocks.computeIfAbsent(id, ignored -> new Object())) {
            var d = mapper.selectById(id);
            if (d == null) return;
            vectorizeDocument(d);
        }
    }

    private void vectorizeDocument(KnowledgeDocument d) {
        try {
            d.setStatus("PARSING");
            mapper.updateById(d);
            String content;
            try (var in = minio.getObject(GetObjectArgs.builder().bucket(app.minio().bucket()).object(d.getObjectKey()).build())) {
                content = new Tika().parseToString(in);
            }
            d.setStatus("VECTORIZING");
            mapper.updateById(d);
            List<Document> chunks = new ArrayList<>();
            for (int i = 0, start = 0; start < content.length(); i++, start += 650) {
                int end = Math.min(content.length(), start + 800);
                String text = content.substring(start, end);
                Map<String,Object> metadata=new HashMap<>(); metadata.put("documentId",d.getId().toString());metadata.put("filename",d.getFilename());metadata.put("chunk",Integer.toString(i));if(d.getCategoryId()!=null)metadata.put("categoryId",d.getCategoryId().toString());
                chunks.add(new Document(text, metadata));
            }
            vectors.add(chunks);
            d.setStatus("COMPLETED");
            d.setErrorMessage(null);
        } catch (Exception e) {
            d.setStatus("FAILED");
            d.setErrorMessage(e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
        }
        mapper.updateById(d);
    }

    public KnowledgeDocument updateCategory(long id, Long categoryId) {
        synchronized (documentLocks.computeIfAbsent(id, ignored -> new Object())) {
            var document = requireDocument(id);
            if (categoryId != null && categories.selectById(categoryId) == null)
                throw new IllegalArgumentException("知识分类不存在");
            if (Objects.equals(document.getCategoryId(), categoryId)) return document;

            deleteVectors(id);
            document.setCategoryId(categoryId);
            document.setStatus("PENDING");
            document.setErrorMessage(null);
            mapper.updateById(document);
            vectorizeDocument(document);
            return document;
        }
    }

    public void delete(long id) throws Exception {
        synchronized (documentLocks.computeIfAbsent(id, ignored -> new Object())) {
            var document = requireDocument(id);
            // Keep the MySQL row until both external stores have been cleaned, so a failure can be retried.
            deleteVectors(id);
            minio.removeObject(RemoveObjectArgs.builder().bucket(app.minio().bucket()).object(document.getObjectKey()).build());
            mapper.deleteById(id);
        }
    }

    private void deleteVectors(long documentId) {
        vectors.delete("documentId == '" + documentId + "'");
    }

    private KnowledgeDocument requireDocument(long id) {
        var document = mapper.selectById(id);
        if (document == null) throw new IllegalArgumentException("文档不存在或已被删除");
        return document;
    }

    public List<KnowledgeDocument> list() {
        return mapper.selectList(null);
    }

    private void ensureBucket() throws Exception {
        if (!minio.bucketExists(BucketExistsArgs.builder().bucket(app.minio().bucket()).build()))
            minio.makeBucket(MakeBucketArgs.builder().bucket(app.minio().bucket()).build());
    }
}
