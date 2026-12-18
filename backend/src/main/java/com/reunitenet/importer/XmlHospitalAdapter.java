package com.reunitenet.importer;

import com.reunitenet.model.Gender;
import com.reunitenet.model.PersonProfile;
import com.reunitenet.model.SurvivorRecord;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.io.IOException;
import java.io.StringReader;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Adapter for hospital patient exports in XML:
 * hospitalExport[@facility, @facilityId] / patient[@mrn] / name(given, family), estimatedAge, sex,
 * broughtFrom, clinicalNotes, photo, admitted, incident
 */
class XmlHospitalAdapter implements SurvivorRecordSourceAPI {
    private final String content;
    private String facilityName = "Hospital";
    private String facilityId;

    XmlHospitalAdapter(String content) { this.content = content; }

    @Override
    public List<SurvivorRecord> fetchRecords() throws IOException {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true); // XXE safe
            Document doc = factory.newDocumentBuilder().parse(new InputSource(new StringReader(content)));
            Element root = doc.getDocumentElement();
            if (root.hasAttribute("facility")) facilityName = root.getAttribute("facility");
            if (root.hasAttribute("facilityId")) facilityId = root.getAttribute("facilityId");
            NodeList patients = root.getElementsByTagName("patient");
            List<SurvivorRecord> records = new ArrayList<>();
            for (int i = 0; i < patients.getLength(); i++) records.add(parseElement((Element) patients.item(i)));
            return records;
        } catch (SAXException | ParserConfigurationException e) {
            throw new IOException("Invalid hospital XML: " + e.getMessage(), e);
        }
    }

    private SurvivorRecord parseElement(Element e) {
        String name = (text(e, "given") + " " + text(e, "family")).trim();
        if (name.isEmpty()) name = "Unidentified Patient " + e.getAttribute("mrn");
        PersonProfile profile = new PersonProfile.Builder(name)
                .approxAge(ImportUtils.parseAge(text(e, "estimatedAge")))
                .gender(Gender.fromCode(text(e, "sex")))
                .lastKnownLocation(text(e, "broughtFrom"))
                .physicalDescription(text(e, "clinicalNotes"))
                .photoPath(ImportUtils.photo(text(e, "photo")))
                .build();
        return new SurvivorRecord(e.getAttribute("mrn"), profile, facilityId, facilityName, text(e, "incident"),
                LocalDate.parse(text(e, "admitted")));
    }

    private static String text(Element parent, String tag) {
        NodeList n = parent.getElementsByTagName(tag);
        return n.getLength() == 0 ? "" : n.item(0).getTextContent().trim();
    }

    @Override
    public String getSourceName() { return facilityName + " (XML)"; }
}
