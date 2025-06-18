package com.policyforge.pap.controller;

import com.policyforge.pap.model.Policy;
import com.policyforge.pap.parser.ConditionParser;
import com.policyforge.pap.repository.PolicyRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/v1/policies")
public class PolicyAdminController {

    private final PolicyRepository policyRepository;
    private final ConditionParser conditionParser;

    public PolicyAdminController(PolicyRepository policyRepository, ConditionParser conditionParser) {
        this.policyRepository = policyRepository;
        this.conditionParser = conditionParser;
    }

    @PostMapping
    public ResponseEntity<Policy> createPolicy(@Valid @RequestBody PolicyRequest request) {
        // Validate conditions
        for (String condition : request.conditions()) {
            ConditionParser.ValidationResult result = conditionParser.validate(condition);
            if (!result.isValid()) {
                return ResponseEntity.badRequest().build();
            }
        }

        Policy policy = new Policy();
        policy.setName(request.name());
        policy.setDescription(request.description());
        policy.setTargetResource(request.targetResource());
        policy.setTargetAction(request.targetAction());
        policy.setConditions(request.conditions());
        policy.setEffect(request.effect());
        policy.setOperator(request.operator() != null ? request.operator() : Policy.LogicalOperator.AND);
        policy.setVersion(1);
        policy.setActive(true);

        Policy saved = policyRepository.save(policy);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Policy> updatePolicy(@PathVariable String id, @Valid @RequestBody PolicyRequest request) {
        Optional<Policy> existingOpt = policyRepository.findById(id);
        if (existingOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Policy existing = existingOpt.get();

        // Deactivate old version
        existing.setActive(false);
        policyRepository.save(existing);

        // Validate conditions
        for (String condition : request.conditions()) {
            ConditionParser.ValidationResult result = conditionParser.validate(condition);
            if (!result.isValid()) {
                return ResponseEntity.badRequest().build();
            }
        }

        // Create new version
        Policy newVersion = new Policy();
        newVersion.setName(request.name());
        newVersion.setDescription(request.description());
        newVersion.setTargetResource(request.targetResource());
        newVersion.setTargetAction(request.targetAction());
        newVersion.setConditions(request.conditions());
        newVersion.setEffect(request.effect());
        newVersion.setOperator(request.operator() != null ? request.operator() : Policy.LogicalOperator.AND);
        newVersion.setVersion(existing.getVersion() + 1);
        newVersion.setActive(true);

        Policy saved = policyRepository.save(newVersion);
        return ResponseEntity.ok(saved);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePolicy(@PathVariable String id) {
        Optional<Policy> existingOpt = policyRepository.findById(id);
        if (existingOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Policy existing = existingOpt.get();
        existing.setActive(false);
        existing.setUpdatedAt(Instant.now());
        policyRepository.save(existing);

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Policy> getPolicy(@PathVariable String id) {
        return policyRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping
    public ResponseEntity<List<Policy>> listPolicies(
            @RequestParam(required = false) String resource,
            @RequestParam(required = false) String action,
            @RequestParam(required = false, defaultValue = "true") boolean activeOnly) {

        List<Policy> policies;
        if (resource != null && action != null) {
            policies = policyRepository.findByTargetResourceAndTargetActionAndActiveTrue(resource, action);
        } else if (resource != null) {
            policies = policyRepository.findByTargetResourceAndActiveTrue(resource);
        } else if (activeOnly) {
            policies = policyRepository.findByActiveTrue();
        } else {
            policies = policyRepository.findAll();
        }

        return ResponseEntity.ok(policies);
    }

    @GetMapping("/{id}/versions")
    public ResponseEntity<List<Policy>> getPolicyVersions(@PathVariable String id) {
        Optional<Policy> existingOpt = policyRepository.findById(id);
        if (existingOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Policy existing = existingOpt.get();
        List<Policy> versions = policyRepository.findByName(existing.getName());
        return ResponseEntity.ok(versions);
    }

    public record PolicyRequest(
            String name,
            String description,
            String targetResource,
            String targetAction,
            List<String> conditions,
            Policy.Effect effect,
            Policy.LogicalOperator operator
    ) {}
}
