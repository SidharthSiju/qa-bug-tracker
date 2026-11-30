package com.duc.crqa.jira.repository;

import com.duc.crqa.jira.entity.JiraCrSyncState;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JiraCrSyncStateRepository extends JpaRepository<JiraCrSyncState, Long> {
}
