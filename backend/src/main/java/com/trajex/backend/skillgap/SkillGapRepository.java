package com.trajex.backend.skillgap;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class SkillGapRepository {

    private final JdbcTemplate jdbcTemplate;

    public SkillGapRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // ==========================================
    // 1. SKILL GAP DATA
    // ==========================================

    public record SkillGapData(

            Long skillId,

            String skillCode,

            String skillName,

            Integer requiredScore,

            BigDecimal achievedScore

    ) {
    }

    // ==========================================
    // 2. GET USER TARGET JOB ROLE
    // ==========================================

    public Optional<Long> findTargetJobRoleId(Long userId) {

        String sql = """
                SELECT target_job_role_id
                FROM users
                WHERE id = ?
                  AND is_active = TRUE
                  AND target_job_role_id IS NOT NULL
                """;

        return jdbcTemplate.queryForList(
                sql,
                Long.class,
                userId
        ).stream().findFirst();
    }

    // ==========================================
    // 3. GET LATEST COMPLETED ASSESSMENT
    // ==========================================

    public Optional<Long> findLatestCompletedAssessmentId(
            Long userId,
            Long jobRoleId) {

        String sql = """
                SELECT id
                FROM assessments
                WHERE user_id = ?
                  AND job_role_id = ?
                  AND status = 'COMPLETED'
                ORDER BY submitted_at DESC, id DESC
                LIMIT 1
                """;

        return jdbcTemplate.queryForList(
                sql,
                Long.class,
                userId,
                jobRoleId
        ).stream().findFirst();
    }

    // ==========================================
    // 4. GET SKILL GAP DATA
    // ==========================================

    public List<SkillGapData> findSkillGapData(
            Long userId,
            Long assessmentId) {

        String sql = """
                SELECT
                    s.id AS skill_id,
                    s.code AS skill_code,
                    s.name AS skill_name,
                    rs.required_score AS required_score,
                    ar.score_percentage AS achieved_score

                FROM assessments a

                JOIN role_skills rs
                    ON rs.job_role_id = a.job_role_id

                JOIN skills s
                    ON s.id = rs.skill_id

                LEFT JOIN assessment_results ar
                    ON ar.assessment_id = a.id
                    AND ar.skill_id = s.id

                WHERE a.id = ?
                  AND a.user_id = ?
                  AND a.status = 'COMPLETED'

                ORDER BY s.name ASC
                """;

        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new SkillGapData(

                        rs.getLong("skill_id"),

                        rs.getString("skill_code"),

                        rs.getString("skill_name"),

                        rs.getInt("required_score"),

                        rs.getBigDecimal("achieved_score")

                ),
                assessmentId,
                userId
        );
    }

    // ==========================================
    // 5. COUNT REQUIRED SKILLS
    // ==========================================

    public long countRequiredSkills(Long jobRoleId) {

        String sql = """
                SELECT COUNT(*)
                FROM role_skills
                WHERE job_role_id = ?
                """;

        Long count = jdbcTemplate.queryForObject(
                sql,
                Long.class,
                jobRoleId
        );

        return count != null ? count : 0L;
    }

    // ==========================================
    // 6. CHECK COMPLETED ASSESSMENT OWNERSHIP
    // ==========================================

    public boolean existsCompletedAssessment(
            Long userId,
            Long assessmentId) {

        String sql = """
                SELECT EXISTS (
                    SELECT 1
                    FROM assessments
                    WHERE id = ?
                      AND user_id = ?
                      AND status = 'COMPLETED'
                )
                """;

        Boolean exists = jdbcTemplate.queryForObject(
                sql,
                Boolean.class,
                assessmentId,
                userId
        );

        return Boolean.TRUE.equals(exists);
    }
}