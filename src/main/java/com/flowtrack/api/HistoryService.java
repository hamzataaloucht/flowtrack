package com.flowtrack.api;

import java.util.List;

// Read the change history of an issue.
public interface HistoryService {

    // Oldest first.
    List<HistoryEntry> historyOf(long issueId);

    // A sentence for the UI, e.g. "Amine moved FT-3 from In Progress to In Review".
    String describe(HistoryEntry entry);
}
