package com.ousl.sheild_mutual_insurance.claimmanager.client;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("local | test | aws-standalone")
public class MockPolicyClient implements PolicyClient {
    public boolean valid(String id) {
        return "POL-1001".equals(id) || "POL-1002".equals(id);
    }

    public String email(String id) {
        if (!valid(id))
            throw new IllegalStateException("Unknown mock policy");
        return "customer@example.invalid";
    }
}
