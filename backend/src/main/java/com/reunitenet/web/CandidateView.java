package com.reunitenet.web;

import com.reunitenet.model.MatchResult;
import com.reunitenet.model.PersonProfile;

import java.util.Map;

/** A candidate as the client sees it, with the "Why this score?" breakdown. */
public record CandidateView(String recordId, String fullName, Integer age, String gender, String facilityId,
                            String facilityName, String incidentId, double totalScore, int scorePercent,
                            Map<String, Double> breakdown) {

    static CandidateView of(MatchResult m) {
        PersonProfile p = m.survivor().profile();
        return new CandidateView(m.recordId(), p.getFullName(), p.getApproxAge() < 0 ? null : p.getApproxAge(),
                p.getGender().name(), m.survivor().facilityId(), m.survivor().facilityName(), m.survivor().incidentId(),
                m.totalScore(), m.scorePercent(), m.breakdown());
    }
}
