package com.reunitenet.model;

import com.reunitenet.TestData;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

/** Ported from legacy Milestone2Test (Prototype). */
class MissingPersonReportTest {

    @Test
    void aSiblingReportIsClonedFromTheOriginal() {
        MissingPersonReport a = TestData.report(
                TestData.person("Mohammad Rahman", 10, Gender.MALE, "Harrisburg, Houston", "red jacket"), "TX-GULF", "HCP-EXPL");
        Instant later = Instant.parse("2026-11-13T09:00:00Z");
        MissingPersonReport b = a.cloneForSibling("R2",
                TestData.person("Amira Rahman", 7, Gender.FEMALE, null, "pink scarf"), "CASE-1", later);

        assertNotSame(a, b);
        assertEquals(a.reporterName(), b.reporterName());
        assertEquals(a.reporterPhone(), b.reporterPhone());
        assertEquals(a.reporterEmail(), b.reporterEmail());
        assertEquals(a.relationship(), b.relationship());
        assertEquals(a.lastSeenRegionId(), b.lastSeenRegionId());
        assertEquals(a.incidentId(), b.incidentId());
        assertEquals("Harrisburg, Houston", b.profile().getLastKnownLocation());

        assertEquals("R2", b.reportId());
        assertEquals("Amira Rahman", b.profile().getFullName());
        assertEquals(7, b.profile().getApproxAge());
        assertEquals("pink scarf", b.profile().getPhysicalDescription());
        assertEquals(later, b.reportedAt());
        assertEquals("CASE-1", b.siblingOfCaseId());
        assertNull(a.siblingOfCaseId());
    }
}
