package com.ousl.sheild_mutual_insurance.claimmanager;

import com.ousl.sheild_mutual_insurance.claimmanager.controller.ClaimController;
import com.ousl.sheild_mutual_insurance.claimmanager.dto.ApiDtos.*;
import com.ousl.sheild_mutual_insurance.claimmanager.exception.*;
import com.ousl.sheild_mutual_insurance.claimmanager.model.ClaimImage;
import com.ousl.sheild_mutual_insurance.claimmanager.repository.ClaimImageRepository;
import com.ousl.sheild_mutual_insurance.claimmanager.repository.ClaimRepository;
import com.ousl.sheild_mutual_insurance.claimmanager.service.ClaimService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.List;
import java.util.Optional;

class ExceptionHandlingTest {
    private ClaimService service;
    private ClaimImageRepository claimImageRepository;
    private ClaimRepository claimRepository;
    private MockMvc mvc;
    private static final String BASE = "/api/claim-manager";

    @BeforeEach
    void setup() {
        service = mock(ClaimService.class);
        claimImageRepository = mock(ClaimImageRepository.class);
        claimRepository = mock(ClaimRepository.class);
        mvc = MockMvcBuilders.standaloneSetup(new ClaimController(service, claimImageRepository, claimRepository))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    @Test
    void missingFields() throws Exception {
        mvc.perform(post(BASE + "/set_claim").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error_code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.field_errors.policy_id").exists())
                .andExpect(jsonPath("$.error_id").isNotEmpty());
        verifyNoInteractions(service);
    }

    @Test
    void malformedJson() throws Exception {
        mvc.perform(post(BASE + "/set_claim").contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error_code").value("INVALID_JSON"));
    }

    @Test
    void missingClaim() throws Exception {
        when(service.status(any())).thenThrow(new ClaimException(ErrorCode.CLAIM_NOT_FOUND));
        mvc.perform(post(BASE + "/get_claim_status").contentType(MediaType.APPLICATION_JSON)
                .content("{\"claimId\":\"missing\"}"))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.error_code").value("CLAIM_NOT_FOUND"));
    }

    @Test
    void invalidPolicyContractPreserved() throws Exception {
        when(service.register(any())).thenReturn(new Registration(null, "failed", "Policy is not valid"));
        mvc.perform(post(BASE + "/set_claim").contentType(MediaType.APPLICATION_JSON)
                .content("{\"policyId\":\"INVALID\",\"claimDescription\":\"test\"}"))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.claimStatus").value("failed"));
    }

    @Test
    void policyUnavailable() throws Exception {
        when(service.register(any())).thenThrow(new ClaimException(ErrorCode.POLICY_SERVICE_UNAVAILABLE));
        mvc.perform(post(BASE + "/set_claim").contentType(MediaType.APPLICATION_JSON)
                .content("{\"policyId\":\"POL-1001\",\"claimDescription\":\"test\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.error_code").value("POLICY_SERVICE_UNAVAILABLE"));
    }

    @Test
    void databaseUnavailable() throws Exception {
        when(service.status(any())).thenThrow(new DataAccessResourceFailureException("private database detail"));
        mvc.perform(post(BASE + "/get_claim_status").contentType(MediaType.APPLICATION_JSON)
                .content("{\"claimId\":\"missing\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.error_code").value("DATABASE_UNAVAILABLE"))
                .andExpect(jsonPath("$.message").value("Database temporarily unavailable"));
    }

    @Test
    void unexpectedErrorIsSanitized() throws Exception {
        when(service.status(any())).thenThrow(new IllegalStateException("private detail"));
        mvc.perform(post(BASE + "/get_claim_status").contentType(MediaType.APPLICATION_JSON)
                .content("{\"claimId\":\"missing\"}"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error_code").value("INTERNAL_SERVER_ERROR"))
                .andExpect(jsonPath("$.message").value("An unexpected error occurred"));
    }

    @Test
    void wrongMethodPreserves405() throws Exception {
        mvc.perform(get(BASE + "/get_claim_status")).andExpect(status().isMethodNotAllowed())
                .andExpect(header().string("Allow", org.hamcrest.Matchers.containsString("POST")))
                .andExpect(jsonPath("$.error_code").value("HTTP_405"));
    }

    @Test void getRegisteredImagesSuccess() throws Exception {
        ClaimImage img = new ClaimImage();
        img.claimId = "CLM-1001";
        img.imageId = "IMG-001";
        when(claimImageRepository.findByClaimId("CLM-1001")).thenReturn(Optional.of(img));

        mvc.perform(get(BASE + "/CLM-1001/images"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0]").value("IMG-001"));
    }

    @Test
    void getAllClaimsDatabaseUnavailable() throws Exception {
        when(claimRepository.findAll()).thenThrow(new DataAccessResourceFailureException("db down"));

        mvc.perform(get(BASE + "/claims"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.error_code").value("DATABASE_UNAVAILABLE"));
    }

    @Test
    void wrongMethodOnGetClaimsPreserves405() throws Exception {
        mvc.perform(post(BASE + "/claims"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().string("Allow", org.hamcrest.Matchers.containsString("GET")))
                .andExpect(jsonPath("$.error_code").value("HTTP_405"));
    }

}
