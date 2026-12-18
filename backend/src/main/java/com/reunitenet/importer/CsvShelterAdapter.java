package com.reunitenet.importer;

import com.reunitenet.model.Gender;
import com.reunitenet.model.PersonProfile;
import com.reunitenet.model.SurvivorRecord;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Adapter for shelter spreadsheets exported as CSV.
 * Header: shelter_id,full_name,age,sex,found_at,description,photo,registered[,incident]
 * Comment lines "# facility: <name>" and "# facility-id: <id>" identify the shelter.
 */
class CsvShelterAdapter implements SurvivorRecordSourceAPI {
    private final String content;
    private String facilityName = "Community Shelter";

    CsvShelterAdapter(String content) { this.content = content; }

    @Override
    public List<SurvivorRecord> fetchRecords() {
        List<SurvivorRecord> records = new ArrayList<>();
        List<String> lines = content.lines().toList();
        String facilityId = ImportUtils.header(lines, "facility-id");
        String name = ImportUtils.header(lines, "facility");
        if (name != null) facilityName = name;
        boolean headerSkipped = false;
        for (String line : lines) {
            if (line.isBlank() || line.startsWith("#")) continue;
            if (!headerSkipped) { headerSkipped = true; continue; }
            List<String> f = parseCsvLine(line);
            if (f.size() < 8) continue;                           // skip malformed rows
            PersonProfile profile = new PersonProfile.Builder(f.get(1))
                    .approxAge(ImportUtils.parseAge(f.get(2)))
                    .gender(Gender.fromCode(f.get(3)))
                    .lastKnownLocation(f.get(4))
                    .physicalDescription(f.get(5))
                    .photoPath(ImportUtils.photo(f.get(6)))
                    .build();
            String incident = f.size() > 8 ? f.get(8) : null;
            records.add(new SurvivorRecord(f.get(0).trim(), profile, facilityId, facilityName, incident,
                    LocalDate.parse(f.get(7).trim())));
        }
        return records;
    }

    /** Minimal RFC-4180 style parser: supports quoted fields containing commas. */
    static List<String> parseCsvLine(String line) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (ch == '"') {
                if (quoted && i + 1 < line.length() && line.charAt(i + 1) == '"') { cur.append('"'); i++; }
                else quoted = !quoted;
            } else if (ch == ',' && !quoted) {
                out.add(cur.toString()); cur.setLength(0);
            } else cur.append(ch);
        }
        out.add(cur.toString());
        return out;
    }

    @Override
    public String getSourceName() { return facilityName + " (CSV)"; }
}
