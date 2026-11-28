package com.example.qrmenu.service;

import com.example.qrmenu.dto.CatalogDtos.UploadResponse;
import com.example.qrmenu.exception.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.Map;
import java.util.UUID;

/** Envoi d'une image de produit (JPG, PNG, WEBP, 5 Mo max). L'image est ensuite servie sur /uploads/... */
@Service
public class UploadService {

    private static final Map<String, String> EXTENSIONS = Map.of("image/jpeg", ".jpg", "image/png", ".png", "image/webp", ".webp");
    private final File dir;

    public UploadService(@Value("${app.upload-dir}") String uploadDir) {
        this.dir = new File(uploadDir).getAbsoluteFile();
    }

    public UploadResponse save(MultipartFile file) {
        String ext = EXTENSIONS.get(file.getContentType());
        if (ext == null) throw new ApiException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Formats acceptés : JPG, PNG, WEBP");
        if (file.getSize() > 5 * 1024 * 1024) throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "Image trop lourde (5 Mo max)");
        try {
            dir.mkdirs();
            String name = UUID.randomUUID().toString().replace("-", "") + ext;
            file.transferTo(new File(dir, name));
            return new UploadResponse("/uploads/" + name);
        } catch (IOException e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Impossible d'enregistrer l'image");
        }
    }
}
