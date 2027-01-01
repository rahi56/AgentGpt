package com.rahim.agentgpt.tool.controller;

import com.rahim.agentgpt.common.response.ApiResponse;
import com.rahim.agentgpt.tool.dto.ToolDescriptor;
import com.rahim.agentgpt.tool.dto.ToolExecutionRequest;
import com.rahim.agentgpt.tool.dto.ToolExecutionResponse;
import com.rahim.agentgpt.tool.service.ToolExecutionService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tools")
public class ToolController {

    private final ToolExecutionService toolExecutionService;

    public ToolController(ToolExecutionService toolExecutionService) {
        this.toolExecutionService = toolExecutionService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<ToolDescriptor>>> listTools() {
        List<ToolDescriptor> tools = toolExecutionService.listAvailableTools();
        return ResponseEntity.ok(ApiResponse.ok("Available tools retrieved successfully", tools));
    }

    @PostMapping("/execute")
    public ResponseEntity<ToolExecutionResponse> executeTool(
            @Valid @RequestBody ToolExecutionRequest request
    ) {
        ToolExecutionResponse response = toolExecutionService.execute(
                request.toolName(),
                request.input()
        );
        return ResponseEntity.ok(response);
    }
}
