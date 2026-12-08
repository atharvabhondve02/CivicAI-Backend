
package com.civicai.service;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

@Service
public class ExcelExportService {

    private static final String FILE_PATH = "CivicAI_Users.xlsx";

    public synchronized void exportUser(
            String name,
            String email,
            String phone
    ) {

        try {
            File file = new File(FILE_PATH);

            Workbook workbook;

            if (file.exists()) {
                workbook = new XSSFWorkbook(
                        new java.io.FileInputStream(file)
                );
            } else {
                workbook = new XSSFWorkbook();
            }

            Sheet sheet;

            if (workbook.getNumberOfSheets() == 0) {
                sheet = workbook.createSheet("Users");

                Row header = sheet.createRow(0);
                header.createCell(0).setCellValue("Name");
                header.createCell(1).setCellValue("Email");
                header.createCell(2).setCellValue("Phone");
            } else {
                sheet = workbook.getSheetAt(0);
            }

            int nextRow = sheet.getLastRowNum() + 1;
            Row row = sheet.createRow(nextRow);

            row.createCell(0).setCellValue(name);
            row.createCell(1).setCellValue(email);
            row.createCell(2).setCellValue(phone);

            try (FileOutputStream output =
                         new FileOutputStream(file)) {
                workbook.write(output);
            }

            workbook.close();

        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
