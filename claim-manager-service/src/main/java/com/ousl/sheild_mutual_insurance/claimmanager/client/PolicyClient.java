package com.ousl.sheild_mutual_insurance.claimmanager.client;

public interface PolicyClient {
    boolean valid(String policyId);

    String email(String policyId);
}
