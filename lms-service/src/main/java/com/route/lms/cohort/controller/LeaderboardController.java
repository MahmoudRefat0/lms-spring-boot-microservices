package com.route.lms.cohort.controller;

import com.route.lms.cohort.dto.LeaderboardEntry;
import com.route.lms.cohort.service.LeaderboardService;
import com.route.lms.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/cohorts")
@RequiredArgsConstructor
public class LeaderboardController {

    private final LeaderboardService leaderboardService;

    @GetMapping("/{id}/leaderboard")
    public List<LeaderboardEntry> top(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal user) {
        return leaderboardService.top(id, user);
    }
}
