package com.reunitenet.importer;

import org.springframework.stereotype.Component;

/** Concrete factory: hospital patient exports in XML. */
@Component
class XmlHospitalSourceFactory extends AbstractRecordSourceFactory {
    @Override public ImportFormat getFormat()                         { return ImportFormat.XML; }
    @Override public String getFileExtension()                        { return ".xml"; }
    @Override public SurvivorRecordSourceAPI getObject(String content) { return new XmlHospitalAdapter(content); }
}
