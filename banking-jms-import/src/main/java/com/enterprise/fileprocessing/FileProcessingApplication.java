package com.enterprise.fileprocessing;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.jms.annotation.EnableJms;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * Main application class for Enterprise File Processing System
 * Handles asynchronous file import/export with JMS and Quartz scheduling
 */
@SpringBootApplication
@EnableJms
@EnableAsync
public class FileProcessingApplication {

    public static void main(String[] args) {

        SpringApplication.run(FileProcessingApplication.class, args);

    }
}
