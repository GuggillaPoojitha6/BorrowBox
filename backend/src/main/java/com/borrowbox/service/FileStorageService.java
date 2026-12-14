package com.borrowbox.service;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

public interface FileStorageService {
    String storeImage(MultipartFile file, String folder);
    Resource loadImageAsResource(String folder, String filename);
    void deleteImageIfLocal(String fileUrl);
}
