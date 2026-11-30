package com.duc.crqa.testcase.repository;

import com.duc.crqa.testcase.entity.TestCaseAutoBug;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TestCaseAutoBugRepository extends JpaRepository<TestCaseAutoBug, Long> {

    List<TestCaseAutoBug> findByTestCaseIdIn(Collection<Long> testCaseIds);

    boolean existsByTestCaseId(Long testCaseId);
}
