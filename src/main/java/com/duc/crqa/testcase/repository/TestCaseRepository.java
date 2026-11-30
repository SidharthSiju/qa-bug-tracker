package com.duc.crqa.testcase.repository;

import com.duc.crqa.testcase.entity.TestCase;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TestCaseRepository extends JpaRepository<TestCase, Long>, JpaSpecificationExecutor<TestCase> {

    List<TestCase> findByCrIdOrderByIdAsc(Long crId);

    List<TestCase> findByCycleIdOrderByIdAsc(Long cycleId);

    long countByCycleIdAndPortalStatusIn(Long cycleId, List<com.duc.crqa.common.enums.TestCaseStatus> statuses);

    long countByCrId(Long crId);

    long countByTestCaseNumberStartingWith(String prefix);

    /** Every test case number with the prefix (for the next free number). */
    @Query("select t.testCaseNumber from TestCase t where t.testCaseNumber like concat(:prefix, '%')")
    List<String> findNumbersStartingWith(@Param("prefix") String prefix);

    boolean existsByTestCaseNumber(String testCaseNumber);

    @Query("select t.portalStatus, count(t) from TestCase t where t.cr.id = :crId group by t.portalStatus")
    List<Object[]> countGroupByStatusForCr(@Param("crId") Long crId);

    @Query("select t.cr.id, t.portalStatus, count(t) from TestCase t group by t.cr.id, t.portalStatus")
    List<Object[]> countGroupByCrAndStatus();

    @Query("select t.executedBy, t.portalStatus, count(t) from TestCase t "
            + "where t.executedBy is not null and t.executedAt >= :from and t.executedAt <= :to "
            + "group by t.executedBy, t.portalStatus")
    List<Object[]> countByExecutorAndStatusBetween(@Param("from") LocalDateTime from,
                                                   @Param("to") LocalDateTime to);

    // The test case's epic link mirrors the change request's CR number; keep it in sync when the number changes.
    @Modifying
    @Query("update TestCase t set t.epicLink = :crNumber where t.cr.id = :crId")
    void updateEpicLinkByCrId(@Param("crId") Long crId, @Param("crNumber") String crNumber);
}
