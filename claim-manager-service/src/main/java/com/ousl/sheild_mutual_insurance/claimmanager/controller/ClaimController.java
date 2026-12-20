package com.ousl.sheild_mutual_insurance.claimmanager.controller;

import com.ousl.sheild_mutual_insurance.claimmanager.dto.ApiDtos.*;
import com.ousl.sheild_mutual_insurance.claimmanager.model.Claim;
import com.ousl.sheild_mutual_insurance.claimmanager.model.OutboxEvent;
import com.ousl.sheild_mutual_insurance.claimmanager.repository.ClaimImageRepository;
import com.ousl.sheild_mutual_insurance.claimmanager.repository.ClaimRepository;
import com.ousl.sheild_mutual_insurance.claimmanager.repository.OutboxEventRepository;
import com.ousl.sheild_mutual_insurance.claimmanager.service.ClaimService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/claim-manager")
public class ClaimController {
    private final ClaimService service;
    private final ClaimImageRepository claimImageRepository;
    private final ClaimRepository claimRepository;
    private final OutboxEventRepository outboxEventRepository;

    // Keeps ExceptionHandlingTest compiling without changes
    public ClaimController(ClaimService service,
            ClaimImageRepository claimImageRepository,
            ClaimRepository claimRepository) {
        this(service, claimImageRepository, claimRepository, null);
    }

    @Autowired
    public ClaimController(ClaimService service,
            ClaimImageRepository claimImageRepository,
            ClaimRepository claimRepository,
            OutboxEventRepository outboxEventRepository) {
        this.service = service;
        this.claimImageRepository = claimImageRepository;
        this.claimRepository = claimRepository;
        this.outboxEventRepository = outboxEventRepository;
    }

    @PostMapping("/set_claim")
    public ResponseEntity<Registration> register(@Valid @RequestBody SetClaim req) {
        var r = service.register(req);
        return ResponseEntity.status(r.claimId() == null ? HttpStatus.UNPROCESSABLE_CONTENT : HttpStatus.CREATED)
                .body(r);
    }

    @PostMapping("/get_claim_status")
    public ClaimView status(@Valid @RequestBody ClaimId req) {
        return service.status(req);
    }

    @PostMapping("/get_claim_status_history")
    public List<HistoryView> history(@Valid @RequestBody ClaimId req) {
        return service.history(req);
    }

    @GetMapping("/{claim_id}/images")
    public List<String> getRegisteredImages(@PathVariable("claim_id") String claimId) {
        return claimImageRepository.findByClaimId(claimId)
                .map(img -> List.of(img.imageId))
                .orElse(List.of());
    }

    @GetMapping("/claims")
    public List<Claim> getAllClaims() {
        return claimRepository.findAll();
    }

    @GetMapping("/outbox")
    public List<OutboxEvent> getOutboxEvents() {
        return outboxEventRepository.findAll();
    }
}