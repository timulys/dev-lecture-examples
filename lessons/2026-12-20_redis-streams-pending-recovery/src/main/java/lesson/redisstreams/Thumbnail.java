package lesson.redisstreams;

import io.lettuce.core.StreamMessage;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;

final class Thumbnail {
    private final Path outputDir;
    private int writes;

    Thumbnail(Path outputDir) throws IOException {
        this.outputDir = Files.createDirectories(outputDir);
    }

    Path write(StreamMessage<String, String> message) throws IOException {
        if (!"sample.png".equals(message.getBody().get("image"))) {
            throw new IllegalArgumentException("Unexpected demo image");
        }
        BufferedImage source = new BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = source.createGraphics();
        try {
            graphics.setColor(Color.BLUE);
            graphics.fillRect(0, 0, 4, 4);
        } finally {
            graphics.dispose();
        }
        BufferedImage preview = new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB);
        Graphics2D scaled = preview.createGraphics();
        try {
            scaled.drawImage(source, 0, 0, 2, 2, null);
        } finally {
            scaled.dispose();
        }
        Path path = outputDir.resolve(message.getId() + ".png");
        if (!ImageIO.write(preview, "png", path.toFile())) {
            throw new IOException("PNG writer unavailable");
        }
        writes++;
        return path;
    }

    int writes() {
        return writes;
    }
}
