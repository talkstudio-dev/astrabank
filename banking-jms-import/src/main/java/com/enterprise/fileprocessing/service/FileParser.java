package com.enterprise.fileprocessing.service;

import com.enterprise.fileprocessing.dto.CustomerDTO;

import java.io.IOException;
import java.util.List;

public interface FileParser {
    List<CustomerDTO> parseFile(String filePath) throws IOException;

    void writeFile(String filePath, List<CustomerDTO> data) throws IOException;

    boolean supports(String fileType);
}
