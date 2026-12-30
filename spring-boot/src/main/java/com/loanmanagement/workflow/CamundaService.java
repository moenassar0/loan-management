package com.loanmanagement.workflow;

import io.camunda.client.CamundaClient;
import io.camunda.client.api.response.ProcessInstanceEvent;
import io.camunda.client.api.response.Topology;
import io.camunda.client.api.search.enums.UserTaskState;
import io.camunda.client.api.search.response.SearchResponse;
import io.camunda.client.api.search.response.UserTask;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class CamundaService {
    private final CamundaClient camundaClient;

    @Value("${workflow.loan.process-id}")
    private String processId;

    public CamundaService(CamundaClient camundaClient) {
        this.camundaClient = camundaClient;
    }

    public ProcessInstanceEvent startInstance(Map<String, Object> variables) {
        return camundaClient
            .newCreateInstanceCommand()
            .bpmnProcessId(processId)
            .latestVersion()
            .variables(variables)
            .send()
            .join();
    }

    public List<UserTask> getTasks(long processInstanceKey) {
        SearchResponse<UserTask> response = camundaClient
                .newUserTaskSearchRequest()
                .filter(filter -> filter
                        .processInstanceKey(processInstanceKey)
                        .state(UserTaskState.CREATED)
                )
                .send()
                .join();

        return response.items();
    }

    public void assignUserTask(long userTaskKey, Long userId) {
        camundaClient.newAssignUserTaskCommand(userTaskKey)
                .assignee(userId.toString())
                .allowOverride(false)
                .send()
                .join();
    }

    public void completeUserTask(long userTaskKey, Map<String, Object> variables) {
        camundaClient
                .newCompleteUserTaskCommand(userTaskKey)
                .variables(variables)
                .send()
                .join();
    }

    public UserTask getUserTaskDetails(long userTaskKey){
        return camundaClient
                .newUserTaskGetRequest(userTaskKey)
                .send()
                .join();
    }

    public Topology getTopology() {
        return camundaClient
            .newTopologyRequest()
            .send()
            .join();
    }
}