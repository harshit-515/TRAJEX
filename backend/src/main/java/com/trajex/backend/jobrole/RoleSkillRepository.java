package com.trajex.backend.jobrole;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RoleSkillRepository extends JpaRepository<RoleSkill, Long> {

    @Query("""
            SELECT rs FROM RoleSkill rs
            JOIN FETCH rs.skill s
            WHERE rs.jobRole.id = :jobRoleId
            ORDER BY rs.requiredScore DESC, s.name ASC
            """)
    List<RoleSkill> findByJobRoleId(@Param("jobRoleId") Long jobRoleId);

    @Query("""
            SELECT rs FROM RoleSkill rs
            JOIN FETCH rs.skill s
            WHERE rs.jobRole.code = :code
            ORDER BY rs.requiredScore DESC, s.name ASC
            """)
    List<RoleSkill> findByJobRoleCode(@Param("code") String code);

    Optional<RoleSkill> findByJobRoleIdAndSkillId(
            Long jobRoleId, Long skillId);

    boolean existsByJobRoleIdAndSkillId(
            Long jobRoleId, Long skillId);
}