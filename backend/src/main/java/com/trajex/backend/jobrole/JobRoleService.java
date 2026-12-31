package com.trajex.backend.jobrole;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class JobRoleService {

    private final JobRoleRepository jobRoleRepository;

    public JobRoleService(JobRoleRepository jobRoleRepository) {
        this.jobRoleRepository = jobRoleRepository;
    }

    public List<JobRoleResponse> getAllJobRoles() {
        return jobRoleRepository.findAll(Sort.by("id"))
                .stream()
                .map(JobRoleResponse::fromEntity)
                .toList();
    }

    public JobRoleResponse getJobRoleById(Long id) {
        JobRole jobRole = jobRoleRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Job role not found"
                ));

        return JobRoleResponse.fromEntity(jobRole);
    }

    public JobRoleResponse getJobRoleByCode(String code) {
        JobRole jobRole = jobRoleRepository.findByCode(code)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Job role not found"
                ));

        return JobRoleResponse.fromEntity(jobRole);
    }
}