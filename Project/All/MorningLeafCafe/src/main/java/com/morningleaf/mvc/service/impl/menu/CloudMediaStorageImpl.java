package com.morningleaf.mvc.service.impl.menu;

import com.cloudinary.Cloudinary;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.service.menu.CloudMediaStorage;
import java.io.IOException;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

@Component
public class CloudMediaStorageImpl implements CloudMediaStorage {
    private final String cloudName;
    private final String apiKey;
    private final String apiSecret;

    public CloudMediaStorageImpl(@Value("${app.cloudinary.cloud-name}") String cloudName,
                             @Value("${app.cloudinary.api-key}") String apiKey,
                             @Value("${app.cloudinary.api-secret}") String apiSecret) {
        this.cloudName = cloudName; this.apiKey = apiKey; this.apiSecret = apiSecret;
    }
    private Cloudinary client() {
        if (cloudName.isBlank() || apiKey.isBlank() || apiSecret.isBlank())
            throw new BusinessException("Chưa cấu hình nơi lưu ảnh/video.");
        return new Cloudinary(Map.of("cloud_name", cloudName, "api_key", apiKey, "api_secret", apiSecret, "secure", true));
    }
    @Override
    public String cloudName() { return cloudName; }
    @Override
    public String upload(MultipartFile file, String publicId, String type) {
        try {
            Map<?, ?> result = client().uploader().upload(file.getBytes(), Map.of("public_id", publicId, "asset_folder", "morningleaf", "resource_type", type, "overwrite", false));
            Object url = result.get("secure_url");
            if (!(url instanceof String value) || !value.startsWith("https://") || !publicId.equals(result.get("public_id")))
                throw new BusinessException("Nơi lưu ảnh/video trả về kết quả không hợp lệ.");
            return value;
        } catch (IOException ex) { throw new BusinessException("Không tải được ảnh/video lên. Vui lòng thử lại."); }
        catch (RuntimeException ex) {
            if (ex instanceof BusinessException business) throw business;
            throw new BusinessException("Không tải được ảnh/video lên. Vui lòng thử lại.");
        }
    }
    @Override
    public boolean destroy(String publicId, String type) throws IOException {
        Map<?, ?> result = client().uploader().destroy(publicId, Map.of("resource_type", type, "invalidate", true));
        return "ok".equals(result.get("result")) || "not found".equals(result.get("result"));
    }
}
