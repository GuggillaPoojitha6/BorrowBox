package com.borrowbox.controller;

import com.borrowbox.dto.ApiResponse;
import com.borrowbox.dto.CommonDtos;
import com.borrowbox.service.ConversationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/conversations")
public class ConversationController {

    private final ConversationService conversationService;

    public ConversationController(ConversationService conversationService) {
        this.conversationService = conversationService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<CommonDtos.ConversationDto>> createOrGetConversation(
            @Valid @RequestBody CommonDtos.CreateConversationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Conversation ready", conversationService.startOrGetConversation(request)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<CommonDtos.ConversationDto>>> getMyConversations() {
        return ResponseEntity.ok(ApiResponse.ok(conversationService.getMyConversations()));
    }

    @GetMapping("/{id}/messages")
    public ResponseEntity<ApiResponse<List<CommonDtos.MessageDto>>> getMessages(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(conversationService.getMessages(id)));
    }

    @PostMapping("/{id}/messages")
    public ResponseEntity<ApiResponse<CommonDtos.MessageDto>> sendMessage(
            @PathVariable Long id,
            @Valid @RequestBody CommonDtos.SendMessageRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Message sent", conversationService.sendMessage(id, request)));
    }
}
