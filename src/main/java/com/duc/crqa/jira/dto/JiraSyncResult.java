package com.duc.crqa.jira.dto;

import java.io.Serializable;
import java.util.List;

/** Outcome of a JIRA sync run over change requests that are not closed yet. */
public record JiraSyncResult(int created, int checked, int updated, int unchanged, int notFound, int failed,
                             List<String> errors) implements Serializable {

    public String summary() {
        return created + " imported, " + checked + " checked: " + updated + " updated, " + unchanged + " unchanged, "
                + notFound + " not found in JIRA, " + failed + " failed";
    }
}
