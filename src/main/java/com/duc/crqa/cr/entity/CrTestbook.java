package com.duc.crqa.cr.entity;

import com.duc.crqa.common.enums.TestCaseReviewStage;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * A testbook (Excel file) uploaded with a test case review. The file is stored in the database ({@link #content});
 * every upload is a new row, so earlier versions stay downloadable. Lists read the metadata through
 * {@link com.duc.crqa.cr.repository.CrTestbookRepository#findInfoByCrId} so the file bytes are only loaded on download.
 */
@Entity
@Table(name = "IT_cr_testbook")
@Getter
@Setter
@NoArgsConstructor
public class CrTestbook {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "IT_cr_testbook_seq_gen")
    @SequenceGenerator(name = "IT_cr_testbook_seq_gen", sequenceName = "IT_CR_TESTBOOK_SEQ", allocationSize = 1)
    @Column(name = "id")
    private Long id;

    @Column(name = "cr_id", nullable = false)
    private Long crId;

    /** The review the file was sent with (QA Lead, SA Lead, ...). */
    @Enumerated(EnumType.STRING)
    @Column(name = "review_stage", length = 30)
    private TestCaseReviewStage reviewStage;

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
