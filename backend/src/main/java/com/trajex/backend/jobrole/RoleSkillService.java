package com.trajex.backend.jobrole;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class RoleSkillService {

    private final RoleSkillRepository roleSkillRepository;
    private final JobRoleRepository jobRoleRepository;

    public RoleSkillService(
            RoleSkillRepository roleSkillRepository,
            JobRoleRepository jobRoleRepository) {

        this.roleSkillRepository = roleSkillRepository;
        this.jobRoleRepository = jobRoleRepository;
    }

    public List<RoleSkillResponse> getSkillsByJobRoleId(Long jobRoleId) {

        if (!jobRoleRepository.existsById(jobRoleId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Job role not found"
            );
        }

        return roleSkillRepository.findByJobRoleId(jobRoleId)
                .stream()
                .map(RoleSkillResponse::fromEntity)
                .toList();
    }

    public List<RoleSkillResponse> getSkillsByJobRoleCode(String code) {

        if (!jobRoleRepository.existsByCode(code)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Job role not found"
            );
        }

        return roleSkillRepository.findByJobRoleCode(code)
                .stream()
                .map(RoleSkillResponse::fromEntity)
                .toList();
    }
}