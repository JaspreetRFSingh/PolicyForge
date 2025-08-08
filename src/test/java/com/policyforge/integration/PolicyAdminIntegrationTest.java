package com.policyforge.integration;

import com.policyforge.PolicyForgeApplication;
import com.policyforge.pap.controller.PolicyAdminController;
import com.policyforge.pap.model.Policy;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes = PolicyForgeApplication.class)
@AutoConfigureMockMvc
class PolicyAdminIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void shouldCreatePolicy() throws Exception {
        String policyJson = """
                {
                    "name": "test-policy",
                    "description": "A test policy",
                    "targetResource": "document",
                    "targetAction": "read",
                    "conditions": ["user.department == \\"engineering\\""],
                    "effect": "ALLOW",
                    "operator": "AND"
                }
                """;

        mockMvc.perform(post("/api/v1/policies")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(policyJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("test-policy"))
                .andExpect(jsonPath("$.effect").value("ALLOW"))
                .andExpect(jsonPath("$.version").value(1));
    }

    @Test
    void shouldRejectInvalidCondition() throws Exception {
        String policyJson = """
                {
                    "name": "invalid-policy",
                    "description": "An invalid policy",
                    "targetResource": "document",
                    "targetAction": "read",
                    "conditions": [""],
                    "effect": "ALLOW"
                }
                """;

        mockMvc.perform(post("/api/v1/policies")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(policyJson))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldListPolicies() throws Exception {
        mockMvc.perform(get("/api/v1/policies"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }
}
