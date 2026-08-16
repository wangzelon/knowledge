package com.whaa.knowledge.chat.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.whaa.knowledge.chat.pojo.ChatMessage;
import com.whaa.knowledge.chat.pojo.ChatSession;
import com.whaa.knowledge.chat.pojo.AiPlatform;
import com.alibaba.fastjson2.JSON;

import java.util.*;

import com.whaa.knowledge.chat.mapper.MessageMapper;
import com.whaa.knowledge.chat.mapper.SessionMapper;
import com.whaa.knowledge.knowledge.mapper.CategoryMapper;
import com.whaa.knowledge.config.AppProperties;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Qualifier;
import reactor.core.publisher.Flux;

@Service
public class ChatService {
    private final SessionMapper sessions;
    private final MessageMapper messages;
    private final VectorStore vectors;
    private final ChatClient ollamaChat;
    private final ChatClient deepSeekChat;
    private final CategoryMapper categories;
    private final QuestionIntentClassifier intentClassifier;
    private final AppProperties app;

    ChatService(SessionMapper sessions, MessageMapper messages, VectorStore vectors,
                @Qualifier("ollamaChatClient") ChatClient ollamaChat,
                @Qualifier("deepSeekChatClient") ChatClient deepSeekChat,
                CategoryMapper categories, QuestionIntentClassifier intentClassifier, AppProperties app) {
        this.sessions = sessions;
        this.messages = messages;
        this.vectors = vectors;
        this.ollamaChat = ollamaChat;
        this.deepSeekChat = deepSeekChat;
        this.categories = categories;
        this.intentClassifier = intentClassifier;
        this.app = app;
    }

    public ChatSession create(long userId, String title) {
        var s = new ChatSession();
        s.setUserId(userId);
        s.setTitle(title == null || title.isBlank() ? "新会话" : title);
        sessions.insert(s);
        return s;
    }

    public List<ChatSession> list(long userId) {
        return sessions.selectList(new QueryWrapper<ChatSession>().eq("user_id", userId).orderByDesc("id"));
    }

    public void delete(long sessionId, long userId) {
        verify(sessionId, userId);
        messages.delete(new QueryWrapper<ChatMessage>().eq("session_id", sessionId));
        sessions.deleteById(sessionId);
    }

    public List<ChatMessage> messages(long sessionId, long userId) {
        verify(sessionId, userId);
        return messages.selectList(new QueryWrapper<ChatMessage>().eq("session_id", sessionId).orderByAsc("id"));
    }

    public ChatSession rename(long sessionId, long userId, String title) {
        ChatSession session = verify(sessionId, userId);
        String normalized = title == null ? "" : title.trim().replaceAll("\\s+", " ");
        if (normalized.isBlank()) throw new IllegalArgumentException("会话名称不能为空");
        if (normalized.length() > 100) throw new IllegalArgumentException("会话名称不能超过 100 个字符");
        session.setTitle(normalized);
        sessions.updateById(session);
        return session;
    }

    public Answer ask(long sessionId, long userId, String question, Long categoryId, AiPlatform platform) {
        ChatSession session = verify(sessionId, userId);
        if (question == null || question.isBlank()) throw new IllegalArgumentException("问题不能为空");
        if (categoryId != null && categories.selectById(categoryId) == null)
            throw new IllegalArgumentException("知识分类不存在");
        List<ChatMessage> history = recentMessages(sessionId);
        ChatClient chat = chatClient(AiPlatform.defaultIfNull(platform));
        String sessionTitle = autoName(session, question, history.isEmpty());
        save(sessionId, "USER", question, null);
        String smallTalkReply = intentClassifier.smallTalkReply(question);
        if (smallTalkReply != null) return conversationalAnswer(chat, question, history, sessionTitle);

        var search = SearchRequest.builder().query(question).topK(app.rag().topK())
                .similarityThreshold(app.rag().similarityThreshold());
        if (categoryId != null) search.filterExpression("categoryId == '" + categoryId + "'");
        List<Document> docs = vectors.similaritySearch(search.build());
        if (docs.isEmpty()) {
            return conversationalAnswer(chat, question, history, sessionTitle);
        }
        List<Map<String, Object>> citations = docs.stream().map(d -> Map.<String, Object>of("filename", String.valueOf(d.getMetadata().get("filename")), "chunk", d.getMetadata().get("chunk"))).toList();
        String context = docs.stream().map(Document::getText).reduce("", (a, b) -> a + "\n---\n" + b);
        String prompt = "你是企业知识库助手。请先判断资料是否与问题直接相关。仅在直接相关时依据资料回答并用中文表述；如果资料不相关或不足，必须只说明知识库中没有足够相关的资料，禁止拼凑答案。\n资料：\n" + context + "\n问题：" + question;
        return new Answer(chat.prompt().user(prompt).stream().content(), citations, sessionTitle);
    }

    private Answer conversationalAnswer(ChatClient chat, String question, List<ChatMessage> history, String sessionTitle) {
        StringBuilder conversation = new StringBuilder();
        for (ChatMessage message : history) {
            String role = "USER".equals(message.getRole()) ? "用户" : "助手";
            String content = message.getContent() == null ? "" : message.getContent();
            if (content.length() > 1200) content = content.substring(0, 1200) + "…";
            conversation.append(role).append("：").append(content).append('\n');
        }
        String prompt = (conversation.isEmpty() ? "" : "以下是当前会话的最近对话，请自然地承接上下文：\n" + conversation + "\n")
                + "用户本次消息：" + question;
        Flux<String> chunks = chat.prompt()
                .system("你是一个友好、自然的中文智能助手。当前没有检索到可用于回答的企业知识资料，因此请进行普通对话或回答通用问题。不要声称答案来自企业知识库，也不要虚构内部制度、数据或文档；如果问题明显需要企业内部资料，应坦诚说明无法从知识库确认。")
                .user(prompt).stream().content();
        return new Answer(chunks, List.of(), sessionTitle);
    }

    private ChatClient chatClient(AiPlatform platform) {
        return platform == AiPlatform.DEEPSEEK ? deepSeekChat : ollamaChat;
    }

    private List<ChatMessage> recentMessages(long sessionId) {
        List<ChatMessage> result = messages.selectList(new QueryWrapper<ChatMessage>()
                .eq("session_id", sessionId).orderByDesc("id").last("limit 10"));
        Collections.reverse(result);
        return result;
    }

    private String autoName(ChatSession session, String question, boolean firstMessage) {
        if (!firstMessage || !"新会话".equals(session.getTitle())) return session.getTitle();
        String normalized = question.trim().replaceAll("\\s+", " ");
        int[] codePoints = normalized.codePoints().toArray();
        String title = new String(codePoints, 0, Math.min(codePoints.length, 20));
        if (codePoints.length > 20) title += "…";
        session.setTitle(title);
        sessions.updateById(session);
        return title;
    }

    public void save(long sessionId, String role, String content, Object citations) {
        var m = new ChatMessage();
        m.setSessionId(sessionId);
        m.setRole(role);
        m.setContent(content);
        m.setCitations(citations == null ? null : JSON.toJSONString(citations));
        messages.insert(m);
    }

    private ChatSession verify(long id, long userId) {
        var s = Objects.requireNonNull(sessions.selectById(id), "会话不存在");
        if (!s.getUserId().equals(userId)) throw new SecurityException("无权访问该会话");
        return s;
    }

    public record Answer(Flux<String> chunks, List<Map<String, Object>> citations, String sessionTitle) {
    }
}
