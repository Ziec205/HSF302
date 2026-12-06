package com.morningleaf.mvc.service.menu;

import java.io.IOException;
import org.springframework.web.multipart.MultipartFile;

public interface CloudMediaStorage {
    String cloudName();
    String upload(MultipartFile file, String publicId, String type);
    boolean destroy(String publicId, String type) throws IOException;
}
