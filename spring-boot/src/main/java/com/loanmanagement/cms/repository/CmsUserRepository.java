package com.loanmanagement.cms.repository;

import com.loanmanagement.cms.model.CmsUser;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CmsUserRepository extends JpaRepository<CmsUser, Long> {
    Optional<CmsUser> findByEmail(String email);

    @EntityGraph(attributePaths = {"role"})
    Optional<CmsUser> findWithRoleById(Long id);
}
