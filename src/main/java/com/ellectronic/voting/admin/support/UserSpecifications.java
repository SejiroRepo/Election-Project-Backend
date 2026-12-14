package com.ellectronic.voting.admin.support;

import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.common.enums.AccountStatus;
import com.ellectronic.voting.common.enums.RoleName;
import com.ellectronic.voting.security.entity.Role;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.util.UUID;

public final class UserSpecifications {

  private UserSpecifications() {
  }

  public static Specification<User> registeredStudents(AccountStatus status) {
    return (root, query, criteriaBuilder) -> {
      if (query != null && !Long.class.equals(query.getResultType()) && !long.class.equals(query.getResultType())) {
        query.distinct(true);
      }

      Join<User, Role> studentRole = root.join("roles");
      var studentPredicate = criteriaBuilder.equal(studentRole.get("name"), RoleName.STUDENT);

      Subquery<UUID> administratorIds = query.subquery(UUID.class);
      Root<User> administratorRoot = administratorIds.from(User.class);
      Join<User, Role> administratorRole = administratorRoot.join("roles");
      administratorIds.select(administratorRoot.get("id"));
      administratorIds.where(administratorRole.get("name").in(RoleName.ADMIN, RoleName.SUPER_ADMIN));

      var notAdministrator = criteriaBuilder.not(root.get("id").in(administratorIds));
      var statusPredicate = status == null
        ? criteriaBuilder.conjunction()
        : criteriaBuilder.equal(root.get("accountStatus"), status);

      return criteriaBuilder.and(studentPredicate, notAdministrator, statusPredicate);
    };
  }
}