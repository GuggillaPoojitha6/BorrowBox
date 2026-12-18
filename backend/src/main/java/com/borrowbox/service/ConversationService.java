package com.borrowbox.service;

import java.time.Instant;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.borrowbox.dto.CommonDtos;
import com.borrowbox.entity.Conversation;
import com.borrowbox.entity.Message;
import com.borrowbox.entity.Product;
import com.borrowbox.entity.ProductImage;
import com.borrowbox.entity.User;
import com.borrowbox.enums.NotificationType;
import com.borrowbox.exception.BadRequestException;
import com.borrowbox.exception.ForbiddenException;
import com.borrowbox.exception.ResourceNotFoundException;
import com.borrowbox.repository.BookingRepository;
import com.borrowbox.repository.ConversationRepository;
import com.borrowbox.repository.MessageRepository;
import com.borrowbox.repository.ProductRepository;
import com.borrowbox.repository.UserRepository;
import com.borrowbox.security.SecurityUtils;
import com.borrowbox.util.DtoMapper;

@Service
public class ConversationService {

    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final ProductRepository productRepository;
    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final DtoMapper dtoMapper;

    public ConversationService(
            ConversationRepository conversationRepository,
            MessageRepository messageRepository,
            ProductRepository productRepository,
            BookingRepository bookingRepository,
            UserRepository userRepository,
            NotificationService notificationService,
            DtoMapper dtoMapper) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.productRepository = productRepository;
        this.bookingRepository = bookingRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.dtoMapper = dtoMapper;
    }

    @Transactional
    public CommonDtos.ConversationDto startOrGetConversation(CommonDtos.CreateConversationRequest request) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        User currentUser = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Product item = productRepository.findById(request.getItemId())
                .orElseThrow(() -> new ResourceNotFoundException("Item not found"));

        if (item.getOwner().getUserId().equals(currentUserId)) {
            throw new BadRequestException("You cannot start a borrower chat on your own listing");
        }

        Conversation conv = conversationRepository
                .findFirstByItemProductIdAndOwnerUserIdAndBorrowerUserId(
                        item.getProductId(), item.getOwner().getUserId(), currentUserId)
                .orElseGet(() -> {
                    Conversation created = new Conversation();
                    created.setItem(item);
                    created.setOwner(item.getOwner());
                    created.setBorrower(currentUser);
                    if (request.getBookingId() != null) {
                        bookingRepository.findById(request.getBookingId()).ifPresent(created::setBooking);
                    }
                    return conversationRepository.save(created);
                });

        if (request.getInitialMessage() != null && !request.getInitialMessage().isBlank()) {
            saveMessage(conv, currentUser, request.getInitialMessage().trim());
        }

        return toConversationDto(conv, currentUserId);
    }

    @Transactional(readOnly = true)
    public List<CommonDtos.ConversationDto> getMyConversations() {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        return conversationRepository.findByParticipant(currentUserId).stream()
                .map(c -> toConversationDto(c, currentUserId))
                .toList();
    }

    @Transactional
    public List<CommonDtos.MessageDto> getMessages(Long conversationId) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        Conversation conv = findParticipantConversation(conversationId, currentUserId);
        messageRepository.markConversationMessagesRead(conversationId, currentUserId);
        return messageRepository.findByConversationConversationIdOrderByCreatedAtAsc(conv.getConversationId())
                .stream()
                .map(dtoMapper::toMessageDto)
                .toList();
    }

    @Transactional
    public CommonDtos.MessageDto sendMessage(Long conversationId, CommonDtos.SendMessageRequest request) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        User sender = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Conversation conv = findParticipantConversation(conversationId, currentUserId);
        Message saved = saveMessage(conv, sender, request.getContent().trim());
        return dtoMapper.toMessageDto(saved);
    }

    private Message saveMessage(Conversation conv, User sender, String content) {
        Message msg = new Message();
        msg.setConversation(conv);
        msg.setSender(sender);
        msg.setContent(content);
        msg.setRead(false);
        Message saved = messageRepository.save(msg);

        conv.setUpdatedAt(Instant.now());
        conversationRepository.save(conv);

        User recipient = conv.getOwner().getUserId().equals(sender.getUserId())
                ? conv.getBorrower()
                : conv.getOwner();
        notificationService.createNotification(
                recipient,
                "New Message from " + sender.getFullName(),
                "Regarding \"" + conv.getItem().getTitle() + "\": " + (content.length() > 80 ? content.substring(0, 80) + "..." : content),
                NotificationType.NEW_MESSAGE,
                conv.getConversationId()
        );
        return saved;
    }

    private Conversation findParticipantConversation(Long conversationId, Long userId) {
        Conversation conv = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new ResourceNotFoundException("Conversation not found"));
        boolean isParticipant = conv.getOwner().getUserId().equals(userId)
                || conv.getBorrower().getUserId().equals(userId);
        if (!isParticipant) {
            throw new ForbiddenException("You do not have access to this conversation");
        }
        return conv;
    }

    public CommonDtos.ConversationDto toConversationDto(Conversation c, Long currentUserId) {
        CommonDtos.ConversationDto dto = new CommonDtos.ConversationDto();
        dto.setConversationId(c.getConversationId());
        dto.setItemId(c.getItem().getProductId());
        dto.setItemTitle(c.getItem().getTitle());
        dto.setItemImageUrl(c.getItem().getImages().stream()
                .filter(ProductImage::isPrimary)
                .findFirst()
                .or(() -> c.getItem().getImages().stream().findFirst())
                .map(ProductImage::getImageUrl)
                .orElse(null));
        dto.setBookingId(c.getBooking() != null ? c.getBooking().getBookingId() : null);
        boolean revealContact = bookingRepository.hasQualifyingBookingForItem(
                c.getItem().getProductId(), c.getBorrower().getUserId());
        dto.setOwner(dtoMapper.toPublicUser(c.getOwner(), revealContact));
        dto.setBorrower(dtoMapper.toPublicUser(c.getBorrower(), revealContact));

        messageRepository.findFirstByConversationConversationIdOrderByCreatedAtDesc(c.getConversationId())
        .ifPresent(last -> {
            dto.setLastMessage(last.getContent());
            dto.setLastMessageAt(last.getCreatedAt());
        });
        if (currentUserId != null) {
            dto.setUnreadCount(messageRepository.countByConversationConversationIdAndSenderUserIdNotAndIsReadFalse(
                    c.getConversationId(), currentUserId));
        }
        dto.setUpdatedAt(c.getUpdatedAt());
        return dto;
    }
}
