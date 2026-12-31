package com.trajex.backend.jobrole;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/roles")
public class RoleSkillController {

    private final RoleSkillService roleSkillService;

    public RoleSkillController(RoleSkillService roleSkillService) {
        this.roleSkillService = roleSkillService;
    }

    @GetMapping("/{id}/skills")
    public ResponseEntity<List<RoleSkillResponse>> getSkillsByJobRoleId(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                roleSkillService.getSkillsByJobRoleId(id)
        );
    }

    @GetMapping("/code/{code}/skills")
    public ResponseEntity<List<RoleSkillResponse>> getSkillsByJobRoleCode(
            @PathVariable String code) {

        return ResponseEntity.ok(
                roleSkillService.getSkillsByJobRoleCode(code)
        );
    }
}