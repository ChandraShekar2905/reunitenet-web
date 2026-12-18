package com.reunitenet.importer;

import org.springframework.stereotype.Component;

/** Concrete factory: the old relief-camp system's pipe-delimited TXT feed. */
@Component
class LegacyFeedSourceFactory extends AbstractRecordSourceFactory {
    @Override public ImportFormat getFormat()  { return ImportFormat.LEGACY_TXT; }
    @Override public String getFileExtension() { return ".txt"; }
    @Override public SurvivorRecordSourceAPI getObject(String content) {
        return new LegacyFeedAdapter(new LegacyRedCrossFeed(content));
    }
}
