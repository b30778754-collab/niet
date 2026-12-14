package kg.java.javaplatform.media;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.springframework.http.*;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

@Entity
@Table(name = "niet_images")
public class SocialImage {
    public static final int MAX_BYTES = 8 * 1024 * 1024;

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @JdbcTypeCode(SqlTypes.LONGVARBINARY)
    @Column(nullable = false, length = MAX_BYTES)
    private byte[] bytes;

    protected SocialImage() {}
    private SocialImage(byte[] bytes) { this.bytes = bytes; }

    public static SocialImage read(MultipartFile file, int maxSide) {
        if (file == null || file.isEmpty()) return null;
        if (file.getSize() > MAX_BYTES) throw new IllegalArgumentException("Максимальный размер фото — 8 МБ.");
        try (var input = file.getInputStream(); var imageInput = ImageIO.createImageInputStream(input)) {
            if (imageInput == null) throw invalid();
            var readers = ImageIO.getImageReaders(imageInput);
            if (!readers.hasNext()) throw invalid();
            var reader = readers.next();
            try {
                String format = reader.getFormatName();
                if (!format.equalsIgnoreCase("JPEG") && !format.equalsIgnoreCase("PNG")) throw invalid();
                reader.setInput(imageInput);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width < 1 || height < 1 || (long) width * height > 16_000_000) {
                    throw new IllegalArgumentException("Выбери фотографию до 16 мегапикселей.");
                }
                double scale = Math.min(1.0, (double) maxSide / Math.max(width, height));
                int w = Math.max(1, (int) Math.round(scale * width));
                int h = Math.max(1, (int) Math.round(scale * height));
                var output = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
                var graphics = output.createGraphics();
                try {
                    graphics.setColor(Color.WHITE);
                    graphics.fillRect(0, 0, w, h);
                    graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                    graphics.drawImage(reader.read(0), 0, 0, w, h, null);
                } finally {
                    graphics.dispose();
                }
                var encoded = new ByteArrayOutputStream();
                if (!ImageIO.write(output, "jpeg", encoded)) throw new IllegalStateException("JPEG encoder missing");
                return new SocialImage(encoded.toByteArray());
            } finally {
                reader.dispose();
            }
        } catch (IOException exception) {
            throw invalid();
        }
    }

    public ResponseEntity<byte[]> response() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .contentType(MediaType.IMAGE_JPEG).header("X-Content-Type-Options", "nosniff").body(bytes);
    }

    private static IllegalArgumentException invalid() {
        return new IllegalArgumentException("Выбери действительную фотографию JPG или PNG.");
    }
}
