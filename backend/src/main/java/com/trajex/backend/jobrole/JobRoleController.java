package com.trajex.backend.jobrole;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/roles")
public class JobRoleController {

    private final JobRoleService jobRoleService;

    public JobRoleController(JobRoleService jobRoleService) {
        this.jobRoleService = jobRoleService;
    }

    @GetMapping
    public ResponseEntity<List<JobRoleResponse>> getAllJobRoles() {
        return ResponseEntity.ok(jobRoleService.getAllJobRoles());
    }

    @GetMapping("/{id}")
    public ResponseEntity<JobRoleResponse> getJobRoleById(
            @PathVariable Long id) {

        return ResponseEntity.ok(jobRoleService.getJobRoleById(id));
    }

    @GetMapping("/code/{code}")
    public ResponseEntity<JobRoleResponse> getJobRoleByCode(
            @PathVariable String code) {

        return ResponseEntity.ok(jobRoleService.getJobRoleByCode(code));
    }
}