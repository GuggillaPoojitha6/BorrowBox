package com.borrowbox.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.borrowbox.dto.ApiResponse;
import com.borrowbox.dto.CommonDtos;
import com.borrowbox.service.DisputeService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/disputes")
public class DisputeController {

    private final DisputeService disputeService;

    public DisputeController(DisputeService disputeService) {
        this.disputeService = disputeService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<CommonDtos.DisputeDto>> createDisputeMultipart(
            @RequestParam("bookingId") Long bookingId,
            @RequestParam("reason") @jakarta.validation.constraints.NotBlank String reason,
            @RequestParam("description") @jakarta.validation.constraints.NotBlank String description,
            @RequestParam(value = "evidence", required = false) MultipartFile evidence) {
        CommonDtos.CreateDisputeRequest req = new CommonDtos.CreateDisputeRequest();
        req.setBookingId(bookingId);
        req.setReason(reason);
        req.setDescription(description);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Dispute submitted", disputeService.createDispute(req, evidence)));
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiResponse<CommonDtos.DisputeDto>> createDisputeJson(
            @Valid @RequestBody CommonDtos.CreateDisputeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Dispute submitted", disputeService.createDispute(request, null)));
    }

    @PostMapping(value = "/{id}/evidence", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<CommonDtos.DisputeDto>> uploadEvidence(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "caption", required = false) String caption) {
        return ResponseEntity.ok(ApiResponse.ok("Evidence uploaded", disputeService.addEvidence(id, file, caption)));
    }

    @GetMapping("/my-disputes")
    public ResponseEntity<ApiResponse<List<CommonDtos.DisputeDto>>> getMyDisputes() {
        return ResponseEntity.ok(ApiResponse.ok(disputeService.getMyDisputes()));
    }
}
