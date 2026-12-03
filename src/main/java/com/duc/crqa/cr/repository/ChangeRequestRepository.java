package com.duc.crqa.cr.repository;

import com.duc.crqa.common.enums.CrStatus;
import com.duc.crqa.cr.entity.ChangeRequest;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

public interface ChangeRequestRepository extends JpaRepository<ChangeRequest, Long>,
        JpaSpecificationExecutor<ChangeRequest> {

    Optional<ChangeRequest> findFirstByCrNumberOrderByIdAsc(String crNumber);

    Optional<ChangeRequest> findFirstByCrNumberAndCrName(String crNumber, String crName);

    Optional<ChangeRequest> findFirstByCrNumberAndStoryNumberOrderByIdAsc(String crNumber, String storyNumber);

    boolean existsByCrNumberAndCrName(String crNumber, String crName);

    boolean existsByCrNumberAndCrNameAndIdNot(String crNumber, String crName, Long id);

    long countByStatus(CrStatus status);

    long countByStatusIn(List<CrStatus> statuses);

    long countByCrNumberStartingWith(String prefix);

    /** Every CR number with the prefix (for the next free number). */
    @Query("select c.crNumber from ChangeRequest c where c.crNumber like concat(:prefix, '%')")
    List<String> findNumbersStartingWith(@org.springframework.data.repository.query.Param("prefix") String prefix);

    boolean existsByCrNumber(String crNumber);

    List<ChangeRequest> findAllByOrderByCreatedAtDesc();

    Page<ChangeRequest> findByStatusInOrderByCreatedAtDesc(List<CrStatus> statuses, Pageable pageable);

    /** Change requests the JIRA sync looks at: not in one of the given (closed) statuses and linked to a story. */
    @Query("select c from ChangeRequest c where c.status not in :closed and c.storyNumber is not null order by c.id")
    List<ChangeRequest> findJiraSyncCandidates(@org.springframework.data.repository.query.Param("closed")
                                               java.util.Collection<CrStatus> closed);

    /** Every user who is the QA of at least one change request. */
    @Query("select distinct c.qa from ChangeRequest c where c.qa is not null")
    List<com.duc.crqa.user.entity.User> findDistinctQaUsers();

    /** Every story number already linked to a change request (any status), upper-cased. */
    @Query("select distinct upper(trim(c.storyNumber)) from ChangeRequest c where c.storyNumber is not null")
    List<String> findAllStoryNumbersUpper();

    Optional<ChangeRequest> findFirstByStoryNumberIgnoreCaseOrderByIdDesc(String storyNumber);

    @Query("select c.status, count(c) from ChangeRequest c group by c.status")
    List<Object[]> countGroupByStatus();
}
