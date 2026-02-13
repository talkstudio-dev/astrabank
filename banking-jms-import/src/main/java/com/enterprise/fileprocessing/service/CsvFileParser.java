package com.enterprise.fileprocessing.service;

import com.enterprise.fileprocessing.dto.CustomerDTO;
import com.opencsv.bean.CsvToBean;
import com.opencsv.bean.CsvToBeanBuilder;
import com.opencsv.bean.StatefulBeanToCsv;
import com.opencsv.bean.StatefulBeanToCsvBuilder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.List;

/**
 * Service for parsing CSV files
 */
@Service
@Slf4j
public class CsvFileParser implements FileParser {

    @Override
    public List<CustomerDTO> parseFile(String filePath) throws IOException {
        log.info("Parsing CSV file: {}", filePath);
        
        try (FileReader reader = new FileReader(filePath)) {
            CsvToBean<CustomerDTO> csvToBean = new CsvToBeanBuilder<CustomerDTO>(reader)
                    .withType(CustomerDTO.class)
                    .withIgnoreLeadingWhiteSpace(true)
                    .withIgnoreEmptyLine(true)
                    .build();
            
            List<CustomerDTO> customers = csvToBean.parse();
            log.info("Parsed {} records from CSV file", customers.size());
            return customers;
        } catch (Exception e) {
            log.error("Error parsing CSV file: {}", e.getMessage(), e);
            throw new IOException("Failed to parse CSV file: " + e.getMessage(), e);
        }
    }

    @Override
    public void writeFile(String filePath, List<CustomerDTO> data) throws IOException {
        log.info("Writing {} records to CSV file: {}", data.size(), filePath);
        
        try (FileWriter writer = new FileWriter(filePath)) {
            StatefulBeanToCsv<CustomerDTO> beanToCsv = new StatefulBeanToCsvBuilder<CustomerDTO>(writer)
                    .withApplyQuotesToAll(false)
                    .build();
            
            beanToCsv.write(data);
            log.info("Successfully wrote CSV file with {} records", data.size());
        } catch (Exception e) {
            log.error("Error writing CSV file: {}", e.getMessage(), e);
            throw new IOException("Failed to write CSV file: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean supports(String fileType) {
        return "CSV".equalsIgnoreCase(fileType);
    }
}
