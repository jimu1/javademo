package com.example.javademo.employee;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import javax.imageio.ImageIO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class EmployeeAvatarService {
    private final Path directory;
    private final long maxBytes;

    public EmployeeAvatarService(@Value("${employee.avatar-directory:${java.io.tmpdir}/javademo-avatars}") String directory,
                                 @Value("${employee.avatar-max-bytes:5242880}") long maxBytes) {
        this.directory = Path.of(directory).toAbsolutePath().normalize();
        this.maxBytes = maxBytes;
    }

    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) throw new EmployeeValidationException("Avatar must not be empty");
        if (maxBytes <= 0 || file.getSize() > maxBytes) throw new EmployeeValidationException("Avatar exceeds the maximum allowed size");
        try {
            byte[] bytes = file.getBytes();
            String format;
            try (var input = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
                var readers = ImageIO.getImageReaders(input);
                if (!readers.hasNext()) throw new EmployeeValidationException("Avatar must be a valid PNG or JPEG image");
                var reader = readers.next();
                try {
                    reader.setInput(input, true, true);
                    int width = reader.getWidth(0);
                    int height = reader.getHeight(0);
                    if (width < 1 || height < 1 || width > 4096 || height > 4096
                            || (long) width * height > 16_000_000L) {
                        throw new EmployeeValidationException("Avatar dimensions exceed the allowed limit");
                    }
                    format = reader.getFormatName().toLowerCase(java.util.Locale.ROOT);
                    if ("jpg".equals(format)) format = "jpeg";
                    // Decode once to reject corrupt files, only after dimensions are bounded.
                    if (reader.read(0) == null) throw new EmployeeValidationException("Avatar image is invalid");
                } finally { reader.dispose(); }
            }
            if (!"png".equals(format) && !"jpeg".equals(format)) {
                throw new EmployeeValidationException("Avatar must be a valid PNG or JPEG image within dimension limits");
            }
            Files.createDirectories(directory);
            String id = UUID.randomUUID().toString();
            Files.write(directory.resolve(id + "." + format), bytes);
            return id + "." + format;
        } catch (IOException e) {
            throw new IllegalStateException("Unable to store avatar", e);
        }
    }

    public Avatar load(String fileName) {
        if (fileName == null || !fileName.matches("[0-9a-fA-F-]{36}\\.(png|jpeg)")) {
            throw new EmployeeNotFoundException("avatar");
        }
        Path path = directory.resolve(fileName).normalize();
        if (!path.getParent().equals(directory) || !Files.isRegularFile(path)) throw new EmployeeNotFoundException("avatar");
        try {
            boolean png = fileName.endsWith(".png");
            return new Avatar(Files.readAllBytes(path), png ? "image/png" : "image/jpeg", png ? "png" : "jpg");
        } catch (IOException e) { throw new IllegalStateException("Unable to read avatar", e); }
    }

    public record Avatar(byte[] bytes, String contentType, String extension) { }
}
