package com.enterprise.fileprocessing.config;

import com.enterprise.fileprocessing.domain.FileProcessingJob.FileType;
import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

@Component
public class FileTypeConverter implements Converter<String, FileType> {

    @Override
    public FileType convert(String source) {
        if (source == null) {
            return null;
        }

        String normalized = source.trim().toUpperCase();
        return switch (normalized) {
            case "CSV" -> FileType.CSV;
            case "EXCEL", "XLS", "XLSX", "DOCUMENT" -> FileType.EXCEL;
            case "JSON" -> FileType.JSON;
            case "XML" -> FileType.XML;
            default -> throw new IllegalArgumentException(
                    "Unsupported file type: " + source);
        };
    }
}
