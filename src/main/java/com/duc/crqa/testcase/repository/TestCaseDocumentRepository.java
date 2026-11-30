package com.duc.crqa.testcase.repository;

import com.duc.crqa.testcase.dto.TestCaseDocumentInfo;
import com.duc.crqa.testcase.entity.TestCaseDocument;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TestCaseDocumentRepository extends JpaRepository<TestCaseDocument, Long> {

    /** The document's details without loading its bytes. */
    @Query("select new com.duc.crqa.testcase.dto.TestCaseDocumentInfo(d.fileName, d.sizeBytes, d.uploadedByName, "
            + "d.uploadedAt) from TestCaseDocument d where d.testCaseId = :testCaseId")
    Optional<TestCaseDocumentInfo> findInfo(@Param("testCaseId") Long testCaseId);
}
