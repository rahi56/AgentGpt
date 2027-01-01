package com.rahim.agentgpt.approval.controller;

import com.rahim.agentgpt.approval.dto.ApprovalDecisionRequest;
import com.rahim.agentgpt.approval.dto.ApprovalResponse;
import com.rahim.agentgpt.approval.service.ApprovalService;
import com.rahim.agentgpt.common.response.ApiResponse;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/approvals")
public class ApprovalController {

    private final ApprovalService approvalService;

    public ApprovalController(ApprovalService approvalService) {
        this.approvalService = approvalService;
    }

    @GetMapping("/pending")
    public ResponseEntity<ApiResponse<List<ApprovalResponse>>> listPending() {
        return ResponseEntity.ok(ApiResponse.ok("Pending approvals retrieved", approvalService.listPendingApprovals()));
    }

    @PostMapping("/{id}/approve")
    public ResponseEntity<ApiResponse<ApprovalResponse>> approve(
            @PathVariable Long id,
            @RequestBody(required = false) ApprovalDecisionRequest request
    ) {
        String note = request != null ? request.note() : null;
        return ResponseEntity.ok(ApiResponse.ok("Approval processed", approvalService.approve(id, note)));
    }

    @PostMapping("/{id}/reject")
    public ResponseEntity<ApiResponse<ApprovalResponse>> reject(
            @PathVariable Long id,
            @RequestBody(required = false) ApprovalDecisionRequest request
    ) {
        String note = request != null ? request.note() : null;
        return ResponseEntity.ok(ApiResponse.ok("Approval rejected", approvalService.reject(id, note)));
    }
}
