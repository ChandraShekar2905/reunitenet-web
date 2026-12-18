package com.reunitenet.importer;

import com.reunitenet.model.Gender;
import com.reunitenet.model.SurvivorRecord;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.reunitenet.TestData.sampleFile;
import static org.junit.jupiter.api.Assertions.*;

/** Adapter and Factory Method on the bundled sample data. Ported from legacy ImportAdaptersTest. */
class ImportAdaptersTest {
    private static final RecordSourceCatalog SOURCES = new RecordSourceCatalog(List.of(
            new CsvShelterSourceFactory(), new XmlHospitalSourceFactory(), new LegacyFeedSourceFactory()));

    private static List<SurvivorRecord> read(String file) throws Exception {
        return SOURCES.getFactory(file).getObject(sampleFile(file)).fetchRecords();
    }

    private static SurvivorRecord byId(List<SurvivorRecord> list, String id) {
        return list.stream().filter(r -> r.recordId().equals(id)).findFirst().orElseThrow();
    }

    @Test
    void factoryPicksTheRightAdapter() {
        assertInstanceOf(CsvShelterSourceFactory.class, SOURCES.getFactory("hou_bayou_city_shelter.csv"));
        assertInstanceOf(XmlHospitalSourceFactory.class, SOURCES.getFactory("hou_st_marys_hospital.xml"));
        assertInstanceOf(LegacyFeedSourceFactory.class, SOURCES.getFactory("btr_redcross_camp.txt"));
        assertEquals(ImportFormat.CSV, SOURCES.getFactory("x.CSV").getFormat());
        assertThrows(UnsupportedFormatException.class, () -> SOURCES.getFactory("people.json"));
        assertThrows(UnsupportedFormatException.class, () -> SOURCES.getFactory(null));
    }

    @Test
    void csvAdapterReadsFacilityIdAndMixedIncidents() throws Exception {
        List<SurvivorRecord> records = read("hou_bayou_city_shelter.csv");
        assertEquals(14, records.size());
        assertEquals("HOU-BCC", records.get(0).facilityId());
        assertEquals("Bayou City Convention Center Shelter", records.get(0).facilityName());
        assertTrue(records.stream().anyMatch(r -> "HURR-DELTA".equals(r.incidentId())));
        assertTrue(records.stream().anyMatch(r -> "HCP-EXPL".equals(r.incidentId())));   // two incidents, one facility
        assertNull(byId(records, "BCC-014").incidentId());                              // blank tag -> unknown
    }

    @Test
    void xmlAdapterHandlesUnknownAgesAndMissingNames() throws Exception {
        List<SurvivorRecord> records = read("chi_lakeshore_hospital.xml");
        assertEquals(9, records.size());
        SurvivorRecord child = byId(records, "LGH-301");
        assertTrue(child.profile().getFullName().startsWith("Unidentified"));
        assertEquals("CHI-LGH", child.facilityId());
        assertEquals("CHI-ATTACK", child.incidentId());
        assertEquals(-1, byId(read("hou_st_marys_hospital.xml"), "SMH-2205").profile().getApproxAge());
    }

    @Test
    void legacyAdapterConvertsNameOrderAndCodes() throws Exception {
        List<SurvivorRecord> records = read("btr_redcross_camp.txt");
        assertEquals(12, records.size());
        SurvivorRecord m = byId(records, "RC-0042");
        assertEquals("Muhammed Rahman", m.profile().getFullName());   // was "RAHMAN, MUHAMMED"
        assertEquals(Gender.MALE, m.profile().getGender());          // was "M"
        assertEquals("BTR-RCC", m.facilityId());
        assertEquals("HCP-EXPL", m.incidentId());
        assertEquals("photos/rc_0042.png", m.profile().getPhotoPath());
    }

    @Test
    void olderFilesWithoutIncidentColumnStillImport() throws Exception {
        String old = "# facility: Old Shelter\nshelter_id,full_name,age,sex,found_at,description,photo,registered\n"
                + "OLD-1,Sara Ahmadi,8,F,Old Town,\"blue bag, hearing aid\",,2026-11-13\n";
        List<SurvivorRecord> r = SOURCES.getFactory("old.csv").getObject(old).fetchRecords();
        assertEquals(1, r.size());
        assertNull(r.get(0).incidentId());
        assertNull(r.get(0).facilityId());                       // matched by name ("Old Shelter") on import
        assertEquals("blue bag, hearing aid", r.get(0).profile().getPhysicalDescription());
    }

    @Test
    void xmlWithADoctypeIsRefused() {
        String xxe = "<?xml version=\"1.0\"?><!DOCTYPE x [<!ENTITY e SYSTEM \"file:///etc/passwd\">]>"
                + "<hospitalExport><patient mrn=\"1\"><given>&e;</given></patient></hospitalExport>";
        assertThrows(java.io.IOException.class, () -> SOURCES.getFactory("x.xml").getObject(xxe).fetchRecords());
    }
}
