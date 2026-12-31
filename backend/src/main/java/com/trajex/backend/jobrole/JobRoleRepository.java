package com.trajex.backend.jobrole;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface JobRoleRepository extends JpaRepository<JobRole, Long> {

    Optional<JobRole> findByCode(String code);

    boolean existsByCode(String code);

    boolean existsByName(String name);
}