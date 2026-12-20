package com.ousl.sheild_mutual_insurance.claimmanager.controller;

import com.ousl.sheild_mutual_insurance.claimmanager.dto.ApiDtos.*;
import com.ousl.sheild_mutual_insurance.claimmanager.service.ClaimService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/internal/claim-manager")
public class InternalController {
 private final ClaimService service;

 public InternalController(ClaimService service){
    this.service=service;
}

 @PostMapping("/validate_claim_id") 
 public Validation validate(
    @Valid 
    @RequestBody 
    ClaimId req){
    return service.validate(req);
}

 @PostMapping("/register_image_id") 
 public ImageRegistration register(
    @Valid 
    @RequestBody 
    RegisterImage req){
    return service.registerImage(req);
}

}
