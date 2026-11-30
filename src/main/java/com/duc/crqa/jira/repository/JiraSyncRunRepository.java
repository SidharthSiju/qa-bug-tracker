package com.duc.crqa.jira.repository;

import com.duc.crqa.jira.entity.JiraSyncRun;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JiraSyncRunRepository extends JpaRepository<JiraSyncRun, Long> {

    Optional<JiraSyncRun> findFirstByOrderByStartedAtDesc();
}
