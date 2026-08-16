package com.whaa.knowledge.chat.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class QuestionIntentClassifierTest {
    private final QuestionIntentClassifier classifier = new QuestionIntentClassifier();

    @Test
    void greetingDoesNotNeedKnowledgeRetrieval() {
        assertNotNull(classifier.smallTalkReply("你好"));
        assertNotNull(classifier.smallTalkReply("  您好！ "));
        assertNotNull(classifier.smallTalkReply("Hello"));
    }

    @Test
    void knowledgeQuestionStillUsesRetrieval() {
        assertNull(classifier.smallTalkReply("公司的报销流程是什么？"));
    }
}
