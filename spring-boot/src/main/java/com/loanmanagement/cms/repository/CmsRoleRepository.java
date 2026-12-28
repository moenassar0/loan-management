package com.loanmanagement.cms.repository;

import java.util.Optional;
import com.loanmanagement.cms.model.CmsRole;
import org.springframework.data.repository.Repository;

public interface CmsRoleRepository extends Repository<CmsRole, Long> {
    Optional<CmsRole> findByCode(String code);
    Optional<CmsRole> findByRegistrationDefaultTrue();
}
