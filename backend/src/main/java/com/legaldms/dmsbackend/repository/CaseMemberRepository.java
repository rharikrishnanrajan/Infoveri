package com.legaldms.dmsbackend.repository;

import com.legaldms.dmsbackend.domain.Case;
import com.legaldms.dmsbackend.domain.CaseMember;
import com.legaldms.dmsbackend.domain.CaseMemberId;
import com.legaldms.dmsbackend.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CaseMemberRepository extends JpaRepository<CaseMember, CaseMemberId> {

    @Query("SELECT cm FROM CaseMember cm WHERE cm.id.caseEntity = :caseEntity AND cm.id.userEntity = :user")
    Optional<CaseMember> findByCaseEntityAndUser(@Param("caseEntity") Case caseEntity, @Param("user") User user);

    @Query("SELECT cm FROM CaseMember cm WHERE cm.id.caseEntity = :caseEntity")
    List<CaseMember> findByCaseEntity(@Param("caseEntity") Case caseEntity);

    @Query("SELECT cm FROM CaseMember cm WHERE cm.id.userEntity = :user")
    List<CaseMember> findByUser(@Param("user") User user);

    @Query("SELECT COUNT(cm) > 0 FROM CaseMember cm WHERE cm.id.caseEntity = :caseEntity AND cm.id.userEntity = :user")
    boolean existsByCaseEntityAndUser(@Param("caseEntity") Case caseEntity, @Param("user") User user);

    @Query("SELECT COUNT(cm) FROM CaseMember cm WHERE cm.id.caseEntity = :caseEntity")
    long countByCaseEntity(@Param("caseEntity") Case caseEntity);
}
