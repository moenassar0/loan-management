package com.loanmanagement.loans.service;

import com.loanmanagement.cms.model.CmsRole;
import com.loanmanagement.loans.enums.ReviewDecision;
import com.loanmanagement.loans.model.LoanReview;
import com.loanmanagement.loans.model.LoanTaskPermissions;
import io.camunda.client.api.search.response.UserTask;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LoanTaskPolicy {
    public LoanTaskPermissions getPermissions(Long userId, UserTask task, CmsRole userRole, LoanReview firstLoanReview){
        LoanTaskPermissions permissions = new LoanTaskPermissions(false, false);

        if(task.getElementId().equals("Review2")) {
            if(firstLoanReview == null || firstLoanReview.getDecision() != ReviewDecision.APPROVED || firstLoanReview.getReviewer().getId().equals(userId)) {
                return permissions;
            }
        }
        else if(!task.getElementId().equals("Review1")) {
            return permissions;
        }

        String assignee = task.getAssignee();
        if(assignee == null || assignee.isBlank()){
            if(hasClaimPermission(userRole)){
                permissions.setCanClaim(true);
            }
        }
        else{
            if(userId.toString().equals(assignee)){
                permissions.setCanReview(true);
            }
        }

        return permissions;
    }

    private boolean hasClaimPermission(CmsRole role) {
        return "ADMIN".equals(role.getCode());
    }
}
