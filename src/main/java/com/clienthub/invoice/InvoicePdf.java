package com.clienthub.invoice;

import com.clienthub.common.AppTime;
import com.clienthub.common.Labels;
import com.clienthub.common.Money;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.openpdf.text.Document;
import org.openpdf.text.Element;
import org.openpdf.text.Font;
import org.openpdf.text.FontFactory;
import org.openpdf.text.PageSize;
import org.openpdf.text.Paragraph;
import org.openpdf.text.Phrase;
import org.openpdf.text.Rectangle;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfWriter;
import org.springframework.stereotype.Component;

/** Draws the same InvoiceView that the page shows. Amounts use INR, because the PDF font has no rupee sign. */
@Component
public class InvoicePdf {

    private static final Color BRAND = new Color(0x0B, 0x5D, 0x51);
    private static final Color LINE = new Color(0xD8, 0xDE, 0xD9);
    private static final Font TITLE = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 20, BRAND);
    private static final Font BOLD = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10);
    private static final Font TEXT = FontFactory.getFont(FontFactory.HELVETICA, 10);
    private static final Font SMALL = FontFactory.getFont(FontFactory.HELVETICA, 9, Color.DARK_GRAY);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);

    public byte[] render(InvoiceView invoice) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (Document document = new Document(PageSize.A4, 48, 48, 48, 48)) {
            PdfWriter.getInstance(document, out);
            document.addTitle(invoice.invoiceNo());
            document.open();
            document.add(new Paragraph("ClientHub", TITLE));
            document.add(new Paragraph("Invoice " + invoice.invoiceNo() + "  (" + Labels.of(invoice.status()) + ")",
                    BOLD));
            document.add(new Paragraph("Date: " + DATE.format(invoice.createdAt().atZone(AppTime.ZONE)), TEXT));
            document.add(new Paragraph("Period: " + DATE.format(invoice.periodStart()) + " to "
                    + DATE.format(invoice.periodEnd()), TEXT));
            Paragraph billTo = new Paragraph("Bill to: " + invoice.clientName() + ", " + invoice.billingEmail(), TEXT);
            billTo.setSpacingAfter(16);
            document.add(billTo);
            document.add(lines(invoice));
            document.add(totals(invoice));
        }
        return out.toByteArray();
    }

    private static PdfPTable lines(InvoiceView invoice) {
        PdfPTable table = new PdfPTable(new float[]{52, 14, 17, 17});
        table.setWidthPercentage(100);
        table.setHeaderRows(1);
        table.addCell(cell("Work", BOLD, Element.ALIGN_LEFT));
        table.addCell(cell("Minutes", BOLD, Element.ALIGN_RIGHT));
        table.addCell(cell("Rate per hour", BOLD, Element.ALIGN_RIGHT));
        table.addCell(cell("Amount (INR)", BOLD, Element.ALIGN_RIGHT));
        for (InvoiceView.Line line : invoice.lines()) {
            table.addCell(cell(line.description(), SMALL, Element.ALIGN_LEFT));
            table.addCell(cell(String.valueOf(line.minutes()), TEXT, Element.ALIGN_RIGHT));
            table.addCell(cell(Money.format(line.hourlyRate()), TEXT, Element.ALIGN_RIGHT));
            table.addCell(cell(Money.format(line.amount()), TEXT, Element.ALIGN_RIGHT));
        }
        return table;
    }

    private static PdfPTable totals(InvoiceView invoice) {
        PdfPTable table = new PdfPTable(new float[]{60, 40});
        table.setWidthPercentage(50);
        table.setHorizontalAlignment(Element.ALIGN_RIGHT);
        table.setSpacingBefore(12);
        table.addCell(cell("Subtotal", TEXT, Element.ALIGN_LEFT));
        table.addCell(cell(Money.format(invoice.subtotal()), TEXT, Element.ALIGN_RIGHT));
        table.addCell(cell("Tax " + invoice.taxRate().toPlainString() + "%", TEXT, Element.ALIGN_LEFT));
        table.addCell(cell(Money.format(invoice.taxAmount()), TEXT, Element.ALIGN_RIGHT));
        table.addCell(cell("Total (INR)", BOLD, Element.ALIGN_LEFT));
        table.addCell(cell(Money.format(invoice.total()), BOLD, Element.ALIGN_RIGHT));
        return table;
    }

    private static PdfPCell cell(String text, Font font, int alignment) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setHorizontalAlignment(alignment);
        cell.setBorder(Rectangle.BOTTOM);
        cell.setBorderColor(LINE);
        cell.setPadding(6);
        return cell;
    }
}
