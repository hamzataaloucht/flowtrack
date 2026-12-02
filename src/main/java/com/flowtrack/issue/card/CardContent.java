package com.flowtrack.issue.card;

import java.util.List;

// What a card on the board shows: a title line and small badges ("High", "5 pts", "AA", "#ui").
public interface CardContent {

    String title();

    List<String> badges();
}
