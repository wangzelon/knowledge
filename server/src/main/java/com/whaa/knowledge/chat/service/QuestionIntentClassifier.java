package com.whaa.knowledge.chat.service;

import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Set;

/** Handles small-talk that should not trigger enterprise knowledge retrieval. */
@Component
public class QuestionIntentClassifier {
    private static final Set<String> GREETINGS = Set.of(
            "你好", "您好", "你好呀", "您好呀", "嗨", "哈喽", "hello", "hi", "在吗",
            "早上好", "上午好", "下午好", "晚上好", "早安", "晚安");
    private static final Set<String> THANKS = Set.of("谢谢", "谢谢你", "感谢", "感谢你", "多谢", "辛苦了");
    private static final Set<String> IDENTITY = Set.of("你是谁", "你叫什么", "你能做什么", "介绍一下你自己");

    public String smallTalkReply(String question) {
        String normalized = normalize(question);
        if (GREETINGS.contains(normalized)) return "你好！我是企业知识库助手。你可以向我询问企业流程、制度规范或已收录文档中的内容。";
        if (THANKS.contains(normalized)) return "不客气！如果还有企业知识相关的问题，随时可以继续问我。";
        if (IDENTITY.contains(normalized)) return "我是企业知识库助手，可以根据已收录的内部资料回答问题，并标明参考文档来源。";
        return null;
    }

    private String normalize(String question) {
        return question == null ? "" : question.toLowerCase(Locale.ROOT)
                .replaceAll("[\\s，。！？、,.!?~～]+", "");
    }
}
