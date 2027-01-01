package com.rahim.agentgpt.execution.controller;

import com.rahim.agentgpt.common.response.ApiResponse;
import com.rahim.agentgpt.execution.dto.ToolExecutionHistoryResponse;
import com.rahim.agentgpt.execution.service.ToolExecutionHistoryService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/executions")
public class ExecutionController {

    private final ToolExecutionHistoryService historyService;

    public ExecutionController(ToolExecutionHistoryService historyService) {
        this.historyService = historyService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Page<ToolExecutionHistoryResponse>>> listExecutions(
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Executions retrieved", historyService.listExecutions(pageable)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ToolExecutionHistoryResponse>> getExecution(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Execution retrieved", historyService.getExecution(id)));
    }
}
