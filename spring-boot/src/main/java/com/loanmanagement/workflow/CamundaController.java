package com.loanmanagement.workflow;

import com.loanmanagement.common.dto.BaseResponse;
import com.loanmanagement.workflow.dto.request.AssignUserTaskRequest;
import com.loanmanagement.workflow.dto.request.CompleteUserTask;
import io.camunda.client.api.response.ProcessInstanceEvent;
import io.camunda.client.api.response.Topology;
import io.camunda.client.api.search.response.UserTask;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

import java.net.Authenticator;
import java.util.List;
import java.util.Map;

@RestController
public class CamundaController {
    private final CamundaService camundaService;

    CamundaController(CamundaService camundaService) {
        this.camundaService = camundaService;
    }

    @GetMapping("api/camunda/topology")
    public Topology getTopology(){
        return this.camundaService.getTopology();
    }

    @PostMapping("api/camunda/instance")
    public ProcessInstanceEvent startInstance(@RequestBody Map<String, Object> variables){
        return this.camundaService.startInstance(variables);
    }

    @GetMapping("api/camunda/user-tasks")
    public List<UserTask> getTasks(@RequestParam long processInstanceKey){
        return this.camundaService.getTasks(processInstanceKey);
    }
}
