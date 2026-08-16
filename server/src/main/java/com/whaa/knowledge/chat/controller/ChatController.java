package com.whaa.knowledge.chat.controller;

import com.whaa.knowledge.common.ApiResponse;

import java.util.*;

import com.whaa.knowledge.chat.service.ChatService;
import com.whaa.knowledge.chat.pojo.ChatMessage;
import com.whaa.knowledge.chat.pojo.ChatSession;
import com.whaa.knowledge.chat.pojo.AiPlatform;

import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/api/v1/chat")
public class ChatController {
    private final ChatService service;

    ChatController(ChatService service) {
        this.service = service;
    }

    @GetMapping("/sessions")
    ApiResponse<List<ChatSession>> list(Authentication a) {
        return ApiResponse.ok(service.list(Long.parseLong(a.getName())));
    }

    @PostMapping("/sessions")
    ApiResponse<ChatSession> create(@RequestBody SessionRequest r, Authentication a) {
        return ApiResponse.ok(service.create(Long.parseLong(a.getName()), r.title()));
    }

    @DeleteMapping("/sessions/{id}")
    ApiResponse<Void> delete(@PathVariable long id, Authentication a) {
        service.delete(id, Long.parseLong(a.getName()));
        return ApiResponse.ok(null);
    }

    @PutMapping("/sessions/{id}")
    ApiResponse<ChatSession> rename(@PathVariable long id, @RequestBody RenameSessionRequest request, Authentication a) {
        return ApiResponse.ok(service.rename(id, Long.parseLong(a.getName()), request.title()));
    }

    @GetMapping("/sessions/{id}/messages")
    ApiResponse<List<ChatMessage>> messages(@PathVariable long id, Authentication a) {
        return ApiResponse.ok(service.messages(id, Long.parseLong(a.getName())));
    }

    @PostMapping(value = "/sessions/{id}/messages:stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    Flux<ChatEvent> ask(@PathVariable long id, @RequestBody Question r, Authentication a) {
        var answer = service.ask(id, Long.parseLong(a.getName()), r.question(), r.categoryId(), r.platform());
        var full = new StringBuilder();
        return Flux.concat(
                Flux.just(new ChatEvent("session", Map.of("id", id, "title", answer.sessionTitle())),
                        new ChatEvent("citation", answer.citations())),
                answer.chunks().doOnNext(full::append).map(x -> new ChatEvent("delta", x)),
                Flux.just(new ChatEvent("done", Map.of("message", full.toString())))
                        .doOnComplete(() -> service.save(id, "ASSISTANT", full.toString(), answer.citations())));
    }

    record SessionRequest(String title) {
    }

    record RenameSessionRequest(String title) {
    }

    record Question(String question, Long categoryId, AiPlatform platform) {
    }

    record ChatEvent(String event, Object data) {
    }
}
