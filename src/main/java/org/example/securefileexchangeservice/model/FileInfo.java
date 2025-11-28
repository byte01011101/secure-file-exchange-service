package org.example.securefileexchangeservice.model;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class FileInfo {
    private Long contentLength;
    private String contentType;
    private String owner;
    private String filename;
}
