package com.ousl.sheild_mutual_insurance.claimmanager.client;

import com.ousl.sheild_mutual_insurance.claimmanager.dto.ApiDtos.*;
import com.ousl.sheild_mutual_insurance.claimmanager.service.StatusRules;
import org.springframework.context.annotation.*;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.web.client.RestClient;
import com.ousl.sheild_mutual_insurance.claimmanager.exception.ClaimException;
import static com.ousl.sheild_mutual_insurance.claimmanager.exception.ErrorCode.*;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.http.client.SimpleClientHttpRequestFactory;

@Component
@Profile("integration | aws")
public class HttpPolicyClient implements PolicyClient {
    private final RestClient rest;
    private final String validationPath, emailPath;

    public HttpPolicyClient(@LoadBalanced RestClient.Builder builder, @Value("${app.policy.base-url}") String url,
            @Value("${app.policy.validation-path}") String validationPath,
            @Value("${app.policy.email-path}") String emailPath) {
        this.rest = builder.baseUrl(url).build();
        this.validationPath = validationPath;
        this.emailPath = emailPath;
    }

    public boolean valid(String id) {
        var response = request(validationPath, id, PolicyValidation.class);
        if (response == null || !id.equals(response.policyId()))
            throw new ClaimException(DEPENDENCY_BAD_RESPONSE);
        String status = StatusRules.normalize(response.status());
        if (!"valid".equals(status) && !"not_valid".equals(status))
            throw new ClaimException(DEPENDENCY_BAD_RESPONSE);
        return "valid".equals(status);
    }

    public String email(String id) {
        var response = request(emailPath, id, CustomerEmail.class);
        if (response == null || !id.equals(response.policyId()) || response.email() == null
                || response.email().isBlank())
            throw new ClaimException(DEPENDENCY_BAD_RESPONSE);
        return response.email();
    }

    private <T> T request(String path, String id, Class<T> type) {
        try {
            return rest.post().uri(path).body(new PolicyRequest(id)).retrieve().body(type);
        } catch (RestClientResponseException ex) {
            throw new ClaimException(ex.getStatusCode().is5xxServerError() || ex.getStatusCode().value() == 429
                    ? POLICY_SERVICE_UNAVAILABLE
                    : DEPENDENCY_BAD_RESPONSE, ex);
        } catch (ResourceAccessException | IllegalStateException ex) {
            throw new ClaimException(POLICY_SERVICE_UNAVAILABLE, ex);
        } catch (RestClientException ex) {
            throw new ClaimException(DEPENDENCY_BAD_RESPONSE, ex);
        }
    }
}

@Configuration
@Profile("integration | aws")
class PolicyHttpConfig {
    @Bean
    @LoadBalanced
    RestClient.Builder policyRestBuilder() {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(5000);
        return RestClient.builder().requestFactory(factory);
    }
}
