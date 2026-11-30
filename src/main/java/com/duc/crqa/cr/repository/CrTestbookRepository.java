package com.duc.crqa.cr.repository;

import com.duc.crqa.cr.dto.CrTestbookInfo;
import com.duc.crqa.cr.entity.CrTestbook;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CrTestbookRepository extends JpaRepository<CrTestbook, Long> {

    /** The change request's testbook (at most one), without loading the file bytes. */
    @Query("select new com.duc.crqa.cr.dto.CrTestbookInfo(t.id, t.fileName, t.sizeBytes, t.reviewStage, "
            + "t.uploadedByName, t.uploadedAt) from CrTestbook t where t.crId = :crId order by t.uploadedAt desc")
    List<CrTestbookInfo> findInfoByCrId(@Param("crId") Long crId);

    Optional<CrTestbook> findByIdAndCrId(Long id, Long crId);

    boolean existsByCrId(Long crId);

    /** The change requests that have a stored testbook. */
    @Query("select t.crId from CrTestbook t")
    List<Long> findAllCrIds();

    /** The change request's current testbook, with its file. */
    Optional<CrTestbook> findFirstByCrIdOrderByUploadedAtDescIdDesc(Long crId);

    /**
     * Removes the change request's stored testbook(s). A bulk delete runs immediately, before the replacement is
     * inserted, so the one-testbook-per-CR unique index is never violated.
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from CrTestbook t where t.crId = :crId")
    int deleteByCrId(@Param("crId") Long crId);
}
