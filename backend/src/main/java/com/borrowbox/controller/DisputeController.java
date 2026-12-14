package com.borrowbox.controller;

import com.borrowbox.dto.ApiResponse;
import com.borrowbox.dto.CommonDtos;
import com.borrowbox.service.DisputeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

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
            @RequestParam("reason") String reason,
            @RequestParam("description") String description,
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
