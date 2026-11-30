package com.duc.crqa.testcase.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * The Word (.docx) document of a test case, stored in the database. A test case has at most one: its id is the test
 * case's id, and uploading another replaces it. Kept in its own table so test case lists never load file bytes and the
 * test case archive copy ({@code SELECT t.*}) is unaffected; the row goes with its test case (ON DELETE CASCADE).
 */
@Entity
@Table(name = "IT_test_case_document")
@Getter
@Setter
@NoArgsConstructor
public class TestCaseDocument {

    @Id
    @Column(name = "test_case_id")
    private Long testCaseId;

    @Column(name = "file_name", nullable = false, length = 255)
    private String fileName;

    @Column(name = "content_type", length = 150)
    private String contentType;

    @Column(name = "size_bytes", nullable = false)
    private long sizeBytes;

    /** The file itself: bytea on PostgreSQL, BLOB on Oracle. */
    @JdbcTypeCode(SqlTypes.VARBINARY)
    @Column(name = "content", nullable = false)
    private byte[] content;

    @Column(name = "uploaded_by")
    private Long uploadedBy;

    @Column(name = "uploaded_by_name", length = 255)
    private String uploadedByName;

    @Column(name = "uploaded_at", nullable = false)
    private LocalDateTime uploadedAt;
}
