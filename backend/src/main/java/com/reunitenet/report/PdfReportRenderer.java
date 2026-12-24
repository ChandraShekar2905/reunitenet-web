package com.reunitenet.report;

import org.openpdf.text.Document;
import org.openpdf.text.DocumentException;
import org.openpdf.text.Element;
import org.openpdf.text.Font;
import org.openpdf.text.PageSize;
import org.openpdf.text.Paragraph;
import org.openpdf.text.Phrase;
import org.openpdf.text.Rectangle;
import org.openpdf.text.pdf.BaseFont;
import org.openpdf.text.pdf.ColumnText;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfPageEventHelper;
import org.openpdf.text.pdf.PdfWriter;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

/** Bridge pattern - concrete implementor: US Letter PDF. The OpenPDF library does the line wrapping and page breaks. */
public class PdfReportRenderer implements ReportRendererAPI {
    private static final float MARGIN = 54;
    private static final Color INK = new Color(0x14, 0x14, 0x13);
    private static final Color MUTED = new Color(0x5e, 0x5d, 0x59);
    private static final Color HAIRLINE = new Color(0xde, 0xdc, 0xd1);

    // PDF's built-in fonts only cover Western European letters, so these are embedded in the file.
    private static final BaseFont REGULAR = load("liberation/LiberationSans-Regular.ttf");
    private static final BaseFont BOLD = load("liberation/LiberationSans-Bold.ttf");

    private static final Font TITLE = new Font(BOLD, 18, Font.NORMAL, INK);
    private static final Font HEADING = new Font(BOLD, 12, Font.NORMAL, INK);
    private static final Font BODY = new Font(REGULAR, 9.5f, Font.NORMAL, INK);
    private static final Font SMALL = new Font(REGULAR, 8.5f, Font.NORMAL, MUTED);

    private final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    private final Document document = new Document(PageSize.LETTER, MARGIN, MARGIN, MARGIN, MARGIN);

    @Override
    public void begin(String title, String subtitle) {
        PdfWriter.getInstance(document, bytes).setPageEvent(new PageNumbers());
        document.addTitle(title);
        document.open();
        document.add(new Paragraph(printable(title), TITLE));
        document.add(new Paragraph(printable(subtitle), SMALL));
    }

    @Override
    public void heading(String text) {
        Paragraph p = new Paragraph(printable(text), HEADING);
        p.setSpacingBefore(18);
        p.setSpacingAfter(6);
        document.add(p);
    }

    @Override public void paragraph(String text) { document.add(new Paragraph(printable(text), BODY)); }

    @Override
    public void facts(List<Fact> facts) {
        PdfPTable t = newTable(new float[]{1, 4});
        for (Fact f : facts) {
            t.addCell(cell(f.label(), SMALL));
            t.addCell(cell(f.value(), BODY));
        }
        document.add(t);
    }

    @Override
    public void table(List<String> headers, List<List<String>> rows) {
        PdfPTable t = newTable(widths(headers, rows));
        t.setHeaderRows(1);                                   // repeated at the top of every page
        headers.forEach(h -> t.addCell(cell(h, SMALL)));
        rows.forEach(r -> r.forEach(c -> t.addCell(cell(c, BODY))));
        document.add(t);
    }

    @Override
    public byte[] finish() {
        document.close();
        return bytes.toByteArray();
    }

    private static PdfPTable newTable(float[] widths) {
        PdfPTable t = new PdfPTable(widths.length);
        t.setWidths(widths);
        t.setWidthPercentage(100);
        return t;
    }

    /** Wider columns for longer text, within limits, so one long description can't squeeze out the rest. */
    private static float[] widths(List<String> headers, List<List<String>> rows) {
        float[] w = new float[headers.size()];
        for (int i = 0; i < w.length; i++) {
            int longest = headers.get(i).length();
            for (List<String> r : rows) longest = Math.max(longest, r.get(i).length());
            w[i] = Math.clamp(longest, 8, 40);
        }
        return w;
    }

    private static PdfPCell cell(String text, Font font) {
        PdfPCell c = new PdfPCell(new Phrase(printable(text), font));
        c.setBorder(Rectangle.BOTTOM);
        c.setBorderColor(HAIRLINE);
        c.setBorderWidth(0.6f);
        c.setPaddingLeft(0);
        c.setPaddingRight(8);
        c.setPaddingTop(4);
        c.setPaddingBottom(6);
        return c;
    }

    /** The font covers Latin, Greek and Cyrillic. Anything else becomes "?" so that it is visibly missing, not silently gone. */
    private static String printable(String s) {
        StringBuilder b = new StringBuilder();
        s.codePoints().forEach(c -> b.appendCodePoint(Character.isWhitespace(c) || REGULAR.charExists(c) ? c : '?'));
        return b.toString();
    }

    private static BaseFont load(String path) {
        try {
            return BaseFont.createFont(path, BaseFont.IDENTITY_H, BaseFont.EMBEDDED);
        } catch (IOException | DocumentException e) {
            throw new IllegalStateException("Font " + path + " is missing", e);
        }
    }

    private static final class PageNumbers extends PdfPageEventHelper {
        @Override
        public void onEndPage(PdfWriter writer, Document d) {
            ColumnText.showTextAligned(writer.getDirectContent(), Element.ALIGN_RIGHT,
                    new Phrase("Page " + writer.getPageNumber(), SMALL), d.right(), MARGIN / 2, 0);
        }
    }
}
