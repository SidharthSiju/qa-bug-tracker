package com.duc.crqa.jira.repository;

import com.duc.crqa.jira.entity.JiraCrSyncState;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface JiraCrSyncStateRepository extends JpaRepository<JiraCrSyncState, Long> {

    List<JiraCrSyncState> findByCrIdIn(Collection<Long> crIds);

    /** Every JIRA status currently held by a change request, for the CR list filter. */
    @Query("select distinct s.jiraStatus from JiraCrSyncState s where s.jiraStatus is not null order by s.jiraStatus")
    List<String> findDistinctJiraStatuses();
}
