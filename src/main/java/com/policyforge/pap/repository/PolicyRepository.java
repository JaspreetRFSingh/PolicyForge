package com.policyforge.pap.repository;

import com.policyforge.pap.model.Policy;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PolicyRepository extends JpaRepository<Policy, String> {

    List<Policy> findByTargetResourceAndTargetActionAndActiveTrue(String resource, String action);

    List<Policy> findByTargetResourceAndActiveTrue(String resource);

    List<Policy> findByTargetActionAndActiveTrue(String action);

    List<Policy> findByName(String name);

    Optional<Policy> findFirstByNameOrderByVersionDesc(String name);

    List<Policy> findByActiveTrue();
}
