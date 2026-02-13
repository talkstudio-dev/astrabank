package com.enterprise.fileprocessing.service;

import com.enterprise.fileprocessing.dto.CustomerDTO;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Service for parsing Excel files
 */
@Service
@Slf4j
public class ExcelFileParser implements FileParser {

    private static final String[] HEADERS = {
        "Customer ID", "First Name", "Last Name", "Email", "Phone Number",
        "Address", "City", "State", "Zip Code", "Country", "Date of Birth", "Status"
    };

    @Override
    public List<CustomerDTO> parseFile(String filePath) throws IOException {
        log.info("Parsing Excel file: {}", filePath);
        List<CustomerDTO> customers = new ArrayList<>();

        try (FileInputStream fis = new FileInputStream(filePath);
             Workbook workbook = new XSSFWorkbook(fis)) {

            Sheet sheet = workbook.getSheetAt(0);
            int rowCount = 0;

            for (Row row : sheet) {
                if (rowCount++ == 0) {
                    continue; // Skip header row
                }

                if (isRowEmpty(row)) {
                    continue;
                }

                CustomerDTO customer = CustomerDTO.builder()
                        .customerId(getCellValueAsString(row.getCell(0)))
                        .firstName(getCellValueAsString(row.getCell(1)))
                        .lastName(getCellValueAsString(row.getCell(2)))
                        .email(getCellValueAsString(row.getCell(3)))
                        .phoneNumber(getCellValueAsString(row.getCell(4)))
                        .address(getCellValueAsString(row.getCell(5)))
                        .city(getCellValueAsString(row.getCell(6)))
                        .state(getCellValueAsString(row.getCell(7)))
                        .zipCode(getCellValueAsString(row.getCell(8)))
                        .country(getCellValueAsString(row.getCell(9)))
                        .dateOfBirth(getCellValueAsDate(row.getCell(10)))
                        .status(getCellValueAsString(row.getCell(11)))
                        .build();

                customers.add(customer);
            }

            log.info("Parsed {} records from Excel file", customers.size());
            return customers;

        } catch (Exception e) {
            log.error("Error parsing Excel file: {}", e.getMessage(), e);
            throw new IOException("Failed to parse Excel file: " + e.getMessage(), e);
        }
    }

    @Override
    public void writeFile(String filePath, List<CustomerDTO> data) throws IOException {
        log.info("Writing {} records to Excel file: {}", data.size(), filePath);

        try (Workbook workbook = new XSSFWorkbook();
             FileOutputStream fos = new FileOutputStream(filePath)) {

            Sheet sheet = workbook.createSheet("Customers");

            // Create header row
            Row headerRow = sheet.createRow(0);
            CellStyle headerStyle = createHeaderStyle(workbook);
            for (int i = 0; i < HEADERS.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(HEADERS[i]);
                cell.setCellStyle(headerStyle);
            }

            // Create data rows
            int rowNum = 1;
            for (CustomerDTO customer : data) {
                Row row = sheet.createRow(rowNum++);
                
                row.createCell(0).setCellValue(customer.getCustomerId());
                row.createCell(1).setCellValue(customer.getFirstName());
                row.createCell(2).setCellValue(customer.getLastName());
                row.createCell(3).setCellValue(customer.getEmail());
                row.createCell(4).setCellValue(customer.getPhoneNumber());
                row.createCell(5).setCellValue(customer.getAddress());
                row.createCell(6).setCellValue(customer.getCity());
                row.createCell(7).setCellValue(customer.getState());
                row.createCell(8).setCellValue(customer.getZipCode());
                row.createCell(9).setCellValue(customer.getCountry());
                
                if (customer.getDateOfBirth() != null) {
                    row.createCell(10).setCellValue(
                        Date.from(customer.getDateOfBirth()
                            .atStartOfDay(ZoneId.systemDefault()).toInstant())
                    );
                }
                
                row.createCell(11).setCellValue(customer.getStatus());
            }

            // Auto-size columns
            for (int i = 0; i < HEADERS.length; i++) {
                sheet.autoSizeColumn(i);
            }

            workbook.write(fos);
            log.info("Successfully wrote Excel file with {} records", data.size());

        } catch (Exception e) {
            log.error("Error writing Excel file: {}", e.getMessage(), e);
            throw new IOException("Failed to write Excel file: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean supports(String fileType) {
        return "EXCEL".equalsIgnoreCase(fileType);
    }

    private String getCellValueAsString(Cell cell) {
        if (cell == null) {
            return null;
        }
        
        return switch (cell.getCellType()) {
            case STRING -> cell.getStringCellValue();
            case NUMERIC -> String.valueOf((long) cell.getNumericCellValue());
            case BOOLEAN -> String.valueOf(cell.getBooleanCellValue());
            default -> null;
        };
    }

    private LocalDate getCellValueAsDate(Cell cell) {
        if (cell == null || cell.getCellType() != CellType.NUMERIC) {
            return null;
        }
        
        Date date = cell.getDateCellValue();
        return date != null ? 
            date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate() : null;
    }

    private boolean isRowEmpty(Row row) {
        if (row == null) {
            return true;
        }
        
        for (int i = 0; i < row.getLastCellNum(); i++) {
            Cell cell = row.getCell(i);
            if (cell != null && cell.getCellType() != CellType.BLANK) {
                return false;
            }
        }
        return true;
    }

    private CellStyle createHeaderStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 12);
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        return style;
    }
}
