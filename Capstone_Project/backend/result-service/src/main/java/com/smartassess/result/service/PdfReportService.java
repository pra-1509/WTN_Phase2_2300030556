package com.smartassess.result.service;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.smartassess.result.dto.ResultDtos;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;

@Service
public class PdfReportService {
    public byte[] generate(ResultDtos.ResultResponse result) {
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(document, output);
            document.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18);
            Paragraph title = new Paragraph("SmartAssess Examination Result", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            document.add(title);
            document.add(new Paragraph(" "));

            PdfPTable table = new PdfPTable(2);
            table.setWidthPercentage(100);
            table.addCell("Exam ID"); table.addCell(result.examId().toString());
            table.addCell("Student ID"); table.addCell(result.studentId().toString());
            table.addCell("Obtained Marks"); table.addCell(result.obtainedMarks().toPlainString());
            table.addCell("Total Marks"); table.addCell(result.totalMarks().toPlainString());
            table.addCell("Percentage"); table.addCell(result.percentage().toPlainString() + "%");
            table.addCell("Passing Marks"); table.addCell(result.passingMarks().toPlainString());
            table.addCell("Status"); table.addCell(result.status().name());
            table.addCell("Rank"); table.addCell(result.rankPosition() == null ? "Pending" : result.rankPosition().toString());
            table.addCell("Published"); table.addCell(result.published() ? "Yes" : "No");
            document.add(table);
            document.close();
            return output.toByteArray();
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to generate PDF report", exception);
        }
    }
}
