package com.reunitenet.casestate;

import com.reunitenet.model.Gender;
import com.reunitenet.model.MatchResult;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.reunitenet.TestData.*;
import static org.junit.jupiter.api.Assertions.*;

/** State pattern: legal and illegal transitions. Ported from legacy CaseStateTest and ReunificationFacadeTest. */
class CaseStateTest {
    private static final Instant NOW = Instant.parse("2026-11-12T15:00:00Z");

    private ReunificationCase newCase() {
        return new ReunificationCase("CASE-1", report("Lily Chen", 7, "", ""), Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private MatchResult match(String recordId) {
        return new MatchResult(survivor(recordId, person("Lily", 7, Gender.FEMALE, "", ""), "HOU-SMH", null), 0.8, Map.of());
    }

    @Test
    void happyPathOpenToReunited() {
        ReunificationCase c = newCase();
        assertEquals(CaseStatus.OPEN, c.getStatus());
        c.onMatchFound(List.of(match("S1")));
        assertEquals(CaseStatus.POSSIBLE_MATCH, c.getStatus());
        c.confirmMatch("S1");
        assertEquals(CaseStatus.CONFIRMED, c.getStatus());
        assertEquals("S1", c.getConfirmedMatch().recordId());
        c.markReunited();
        assertEquals(CaseStatus.REUNITED, c.getStatus());
        assertFalse(c.isActive());
        assertTrue(c.getHistory().size() >= 4);
        assertTrue(c.getHistory().stream().allMatch(e -> e.at().equals(NOW)));      // the injected clock is used
    }

    @Test
    void emptySearchKeepsCaseOpen() {
        ReunificationCase c = newCase();
        c.onMatchFound(List.of());
        assertEquals(CaseStatus.OPEN, c.getStatus());
    }

    @Test
    void newCandidatesJoinTheListBestFirst() {
        ReunificationCase c = newCase();
        c.onMatchFound(List.of(match("S1")));
        c.requestReview("S1", "volunteer");
        MatchResult better = new MatchResult(match("S2").survivor(), 0.9, Map.of());
        c.addCandidates(List.of(better), "Auto re-match");
        assertEquals(List.of("S2", "S1"), c.getCandidates().stream().map(MatchResult::recordId).toList());
        assertEquals("S1", c.getReviewRequest().recordId());
        c.confirmMatch("S1");
        assertThrows(InvalidTransitionException.class, () -> c.addCandidates(List.of(better), "too late"));
    }

    @Test
    void rejectReturnsToOpen() {
        ReunificationCase c = newCase();
        c.onMatchFound(List.of(match("S1")));
        c.rejectMatch();
        assertEquals(CaseStatus.OPEN, c.getStatus());
        assertTrue(c.getCandidates().isEmpty());
    }

    @Test
    void illegalTransitionsAreBlocked() {
        ReunificationCase c = newCase();
        assertThrows(IllegalStateException.class, c::markReunited);
        assertThrows(IllegalStateException.class, c::rejectMatch);
        assertThrows(IllegalStateException.class, () -> c.confirmMatch("S1"));
        c.onMatchFound(List.of(match("S1")));
        assertThrows(IllegalStateException.class, c::markReunited);
        assertThrows(IllegalStateException.class, () -> c.confirmMatch("S-OTHER"));   // not a listed candidate
        c.confirmMatch("S1");
        assertThrows(IllegalStateException.class, c::rejectMatch);
        c.markReunited();
        assertThrows(IllegalStateException.class, c::markReunited);
        assertThrows(IllegalStateException.class, () -> c.onMatchFound(List.of(match("S1"))));
    }

    @Test
    void volunteerReviewRequestKeepsTheCaseForACoordinator() {
        ReunificationCase c = newCase();
        assertThrows(IllegalStateException.class, () -> c.requestReview("S1", "Sam Patel"));   // nothing found yet
        c.onMatchFound(List.of(match("S1")));
        assertThrows(IllegalStateException.class, () -> c.requestReview("S-OTHER", "Sam Patel"));

        c.requestReview("S1", "Sam Patel");
        assertTrue(c.isAwaitingReview());
        assertEquals(CaseStatus.POSSIBLE_MATCH, c.getStatus());
        assertEquals(new ReviewRequest("S1", 0.8, "Sam Patel", NOW), c.getReviewRequest());

        c.confirmMatch("S1");
        assertFalse(c.isAwaitingReview());
        assertEquals(CaseStatus.CONFIRMED, c.getStatus());
        assertThrows(IllegalStateException.class, () -> c.requestReview("S1", "Sam Patel"));
    }

    @Test
    void rejectingClearsAPendingReview() {
        ReunificationCase c = newCase();
        c.onMatchFound(List.of(match("S1")));
        c.requestReview("S1", "Sam Patel");
        c.rejectMatch();
        assertFalse(c.isAwaitingReview());
    }

    // ---------------------------------------------------------------- people leaving the registry

    private static List<String> ids(ReunificationCase c) {
        return c.getCandidates().stream().map(MatchResult::recordId).toList();
    }

    /** The history texts from the given line on. */
    private static List<String> historyFrom(ReunificationCase c, int line) {
        return c.getHistory().stream().skip(line).map(CaseEvent::text).toList();
    }

    @Test
    void withdrawingSomeCandidatesKeepsTheOthersAndTheirReview() {
        ReunificationCase c = newCase();
        c.onMatchFound(List.of(match("S1"), match("S2"), match("S3")));
        c.requestReview("S2", "Sam Patel");
        int before = c.getHistory().size();

        assertTrue(c.withdrawCandidates(Set.of("S1", "S3", "S-UNLISTED"), "shelter.csv was deleted"));
        assertEquals(List.of("S2"), ids(c));
        assertEquals(CaseStatus.POSSIBLE_MATCH, c.getStatus());
        assertEquals("S2", c.getReviewRequest().recordId());
        assertEquals(List.of("shelter.csv was deleted: 2 candidate(s) removed"), historyFrom(c, before));
        c.confirmMatch("S2");
    }

    @Test
    void withdrawingTheLastCandidateReopensTheCaseAndDropsItsReview() {
        ReunificationCase c = newCase();
        c.onMatchFound(List.of(match("S1")));
        c.requestReview("S1", "Sam Patel");
        int before = c.getHistory().size();

        assertTrue(c.withdrawCandidates(Set.of("S1"), "shelter.csv was deleted"));
        assertEquals(CaseStatus.OPEN, c.getStatus());
        assertFalse(c.isAwaitingReview());
        assertEquals(List.of("shelter.csv was deleted: 1 candidate(s) removed",
                "Review request withdrawn: the person is no longer listed", "Possible Match -> Open"), historyFrom(c, before));
        c.onMatchFound(List.of(match("S2")));                                   // a new search works as usual
        assertEquals(CaseStatus.POSSIBLE_MATCH, c.getStatus());
    }

    @Test
    void theConfirmedMatchCannotBeWithdrawnButOtherCandidatesCan() {
        ReunificationCase c = newCase();
        c.onMatchFound(List.of(match("S1"), match("S2"), match("S3")));
        c.confirmMatch("S1");
        assertRefused(c, "CASE-1 is confirmed with Lily, so this person cannot be removed.");
        assertTrue(c.withdrawCandidates(Set.of("S2"), "shelter.csv was deleted"));
        assertEquals(List.of("S1", "S3"), ids(c));
        assertEquals(CaseStatus.CONFIRMED, c.getStatus());

        c.markReunited();
        assertRefused(c, "CASE-1 is reunited with Lily, so this person cannot be removed.");
        assertTrue(c.withdrawCandidates(Set.of("S3"), "camp.txt was deleted"));
        assertEquals(List.of("S1"), ids(c));
        assertEquals(CaseStatus.REUNITED, c.getStatus());
        assertEquals("S1", c.getConfirmedMatch().recordId());
    }

    /** Refused for S1 together with S3, and the case is exactly as it was. */
    private static void assertRefused(ReunificationCase c, String message) {
        List<String> candidates = ids(c);
        List<CaseEvent> history = List.copyOf(c.getHistory());
        var e = assertThrows(InvalidTransitionException.class, () -> c.withdrawCandidates(Set.of("S1", "S3"), "deleted"));
        assertEquals(message, e.getMessage());
        assertEquals(candidates, ids(c));
        assertEquals(history, c.getHistory());
    }

    @Test
    void withdrawingPeopleACaseDoesNotListChangesNothing() {
        ReunificationCase open = newCase();
        ReunificationCase possible = newCase();
        possible.onMatchFound(List.of(match("S1")));
        for (ReunificationCase c : List.of(open, possible)) {
            List<CaseEvent> history = List.copyOf(c.getHistory());
            CaseStatus status = c.getStatus();
            assertFalse(c.withdrawCandidates(Set.of("S-UNLISTED"), "deleted"));
            assertEquals(status, c.getStatus());
            assertEquals(history, c.getHistory());
        }
    }

    @Test
    void aRestoredCaseContinuesWhereItLeftOff() {
        ReunificationCase original = newCase();
        original.onMatchFound(List.of(match("S1")));
        original.requestReview("S1", "Sam Patel");

        ReunificationCase restored = ReunificationCase.restore("CASE-1", original.getReport(), original.getStatus(),
                original.getCandidates(), null, original.getReviewRequest(), original.getHistory(),
                Clock.fixed(NOW, ZoneOffset.UTC));
        assertEquals(CaseStatus.POSSIBLE_MATCH, restored.getStatus());
        assertEquals(original.getHistory(), restored.getHistory());             // nothing new logged by restoring
        assertTrue(restored.isAwaitingReview());
        restored.confirmMatch("S1");                                           // the right State was restored
        assertEquals(CaseStatus.CONFIRMED, restored.getStatus());
    }
}
