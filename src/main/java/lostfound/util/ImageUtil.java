package lostfound.util;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

public class ImageUtil {

    public static String copyToUploads(File source) throws IOException {
        if (source == null) return null;

        Path uploadsDir = Paths.get("uploads");
        if (!Files.exists(uploadsDir)) {
            Files.createDirectories(uploadsDir);
        }

        String originalName = source.getName();
        String extension = originalName.substring(originalName.lastIndexOf("."));

        String newName = UUID.randomUUID().toString() + extension;

        Path target = uploadsDir.resolve(newName);

        Files.copy(source.toPath(), target, StandardCopyOption.REPLACE_EXISTING);

        return target.toString(); // returns the relative path, stored in report.photo_path
    }
}