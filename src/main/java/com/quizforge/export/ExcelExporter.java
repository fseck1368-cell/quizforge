package com.quizforge.export;

import com.quizforge.model.QuizAttempt;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class ExcelExporter {

    public byte[] exportResults(List<QuizAttempt> attempts, String quizTitle) throws IOException {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Résultats - " + quizTitle);

            // Header style
            CellStyle headerStyle = workbook.createCellStyle();
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(IndexedColors.LIGHT_BLUE.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            // Header row
            Row header = sheet.createRow(0);
            String[] columns = {"Nom", "Email", "Note", "Total", "Pourcentage", "Temps (s)", "Date"};
            for (int i = 0; i < columns.length; i++) {
                Cell cell = header.createCell(i);
                cell.setCellValue(columns[i]);
                cell.setCellStyle(headerStyle);
            }

            // Data rows
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
            int rowNum = 1;
            for (QuizAttempt attempt : attempts) {
                Row row = sheet.createRow(rowNum++);
                row.createCell(0).setCellValue(attempt.getStudentName() != null ? attempt.getStudentName() : "N/A");
                row.createCell(1).setCellValue(attempt.getStudentEmail() != null ? attempt.getStudentEmail() : "N/A");
                row.createCell(2).setCellValue(attempt.getScore());
                row.createCell(3).setCellValue(attempt.getTotalQuestions());
                row.createCell(4).setCellValue(Math.round(attempt.getScorePercentage() * 10.0) / 10.0);
                row.createCell(5).setCellValue(attempt.getTimeSpentSeconds());
                row.createCell(6).setCellValue(attempt.getCompletedAt() != null ? attempt.getCompletedAt().format(formatter) : "N/A");
            }

            // Auto-size columns
            for (int i = 0; i < columns.length; i++) {
                sheet.autoSizeColumn(i);
            }

            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            workbook.write(outputStream);
            return outputStream.toByteArray();
        }
    }
}
