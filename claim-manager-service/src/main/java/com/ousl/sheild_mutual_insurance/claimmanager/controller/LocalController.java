package com.ousl.sheild_mutual_insurance.claimmanager.controller;

import com.ousl.sheild_mutual_insurance.claimmanager.dto.ApiDtos.*;
import com.ousl.sheild_mutual_insurance.claimmanager.service.ClaimService;
import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.*;

@RestController 
@Profile("local | test | integration | aws-standalone")
public class LocalController {
 private final ClaimService service;

 public LocalController(ClaimService service){
    this.service=service;
}

 @PostMapping("/api/claim-manager/update_claim_status") 
 public ClaimView update(
    @Valid 
    @RequestBody 
    UpdateStatus req){
    return service.manual(req);
}

 @PostMapping("internal/claim-manager/ai_result_to_claim_manager") 
 public AiReceipt ai(
    @Valid 
    @RequestBody 
    AiResult req){
    return service.receive(req);
}


}
