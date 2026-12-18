package com.reunitenet.importer;

import com.reunitenet.model.Gender;
import com.reunitenet.model.PersonProfile;
import com.reunitenet.model.SurvivorRecord;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static com.reunitenet.importer.ImportUtils.capitalize;

/** Adapter pattern (object adapter): makes the legacy Red Cross feed look like every other source. */
class LegacyFeedAdapter implements SurvivorRecordSourceAPI {
    private final LegacyRedCrossFeed feed;
    private String sourceName = "Red Cross Camp (legacy feed)";

    LegacyFeedAdapter(LegacyRedCrossFeed feed) { this.feed = feed; }

    @Override
    public List<SurvivorRecord> fetchRecords() {
        List<SurvivorRecord> records = new ArrayList<>();
        String facilityId = feed.readHeader("facility-id");
        String facilityName = feed.readHeader("facility");
        if (facilityName != null) sourceName = facilityName;
        for (String line : feed.readPipeDelimitedLines()) {
            String[] f = line.split("\\|");
            if (f.length < 7) continue;                          // skip malformed lines
            String[] lastFirst = f[1].split(",\\s*");            // "RAHMAN, MUHAMMED"
            String name = lastFirst.length > 1
                    ? capitalize(lastFirst[1]) + " " + capitalize(lastFirst[0])
                    : capitalize(lastFirst[0]);
            PersonProfile profile = new PersonProfile.Builder(name)
                    .approxAge(ImportUtils.parseAge(f[2]))
                    .gender(Gender.fromCode(f[3]))                // "M" -> MALE
                    .lastKnownLocation(f[4])
                    .physicalDescription(f[5])
                    .photoPath(f.length > 7 ? ImportUtils.photo(f[7]) : null)
                    .build();
            records.add(new SurvivorRecord(f[0].trim(), profile, facilityId, sourceName,
                    f.length > 8 ? f[8] : null, LocalDate.parse(f[6].trim())));
        }
        return records;
    }

    @Override
    public String getSourceName() { return sourceName; }
}
