
package edu.ysu.officeque.web;

import edu.ysu.officeque.domain.Role;
import edu.ysu.officeque.repository.UserAccountRepository;
import edu.ysu.officeque.service.AccountService;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.*;
import java.util.Locale;

@RestController
@RequestMapping("/api/profile-photos")
public class ProfilePhotoController {

    private final AccountService accounts;
    private final UserAccountRepository users;
    private final Path root;

    public ProfilePhotoController(
            AccountService accounts,
            UserAccountRepository users,
            @Value("${officeque.files.path}") String uploadPath) {
        this.accounts = accounts;
        this.users = users;
        this.root = Path.of(uploadPath)
                .toAbsolutePath()
                .normalize()
                .resolve("profile-photos");
    }

    private Path photoPath(long userId) {
        return root.resolve(userId + ".png");
    }

    @PostMapping(
        value = "/me",
        consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<Void> upload(
            @RequestParam("file") MultipartFile file,
            Authentication auth) {

        var me = accounts.current(auth);

        if (file.isEmpty() || file.getSize() > 2 * 1024 * 1024) {
            throw new IllegalArgumentException(
                "Choose an image smaller than 2 MB"
            );
        }

        BufferedImage original;

        try (
            InputStream input = file.getInputStream();
            ImageInputStream stream =
                ImageIO.createImageInputStream(input)
        ) {
            if (stream == null) {
                throw new IllegalArgumentException("Invalid image");
            }

            var readers = ImageIO.getImageReaders(stream);

            if (!readers.hasNext()) {
                throw new IllegalArgumentException(
                    "Only JPG and PNG images are allowed"
                );
            }

            ImageReader reader = readers.next();

            try {
                String format = reader.getFormatName()
                        .toLowerCase(Locale.ROOT);

                if (!format.equals("jpeg")
                        && !format.equals("png")) {
                    throw new IllegalArgumentException(
                        "Only JPG and PNG images are allowed"
                    );
                }

                reader.setInput(stream, true, true);

                int width = reader.getWidth(0);
                int height = reader.getHeight(0);

                if (width < 1 || height < 1
                        || width > 4096 || height > 4096
                        || (long) width * height > 12000000) {
                    throw new IllegalArgumentException(
                        "Image dimensions are too large"
                    );
                }

                original = reader.read(0);

            } finally {
                reader.dispose();
            }

        } catch (IOException e) {
            throw new IllegalArgumentException(
                "The image could not be read"
            );
        }

        int side = Math.min(
            original.getWidth(), original.getHeight()
        );

        int x = (original.getWidth() - side) / 2;
        int y = (original.getHeight() - side) / 2;

        BufferedImage avatar = new BufferedImage(
            256, 256, BufferedImage.TYPE_INT_RGB
        );

        Graphics2D graphics = avatar.createGraphics();

        try {
            graphics.setRenderingHint(
                RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BICUBIC
            );

            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, 256, 256);

            graphics.drawImage(
                original,
                0, 0, 256, 256,
                x, y, x + side, y + side,
                null
            );
        } finally {
            graphics.dispose();
        }

        try {
            Files.createDirectories(root);

            Path temp = Files.createTempFile(
                root, "avatar-", ".png"
            );

            try {
                if (!ImageIO.write(avatar, "png", temp.toFile())) {
                    throw new IOException("PNG encoding failed");
                }

                Files.move(
                    temp,
                    photoPath(me.getId()),
                    StandardCopyOption.REPLACE_EXISTING
                );
            } finally {
                Files.deleteIfExists(temp);
            }

        } catch (IOException e) {
            throw new IllegalStateException(
                "Profile picture could not be saved"
            );
        }

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{userId}")
    public ResponseEntity<byte[]> getPhoto(
            @PathVariable("userId") long userId,
            Authentication auth) {

        var me = accounts.current(auth);

        var target = users.findById(userId)
                .filter(u -> u.isActive())
                .orElseThrow(() ->
                    new java.util.NoSuchElementException(
                        "Account not found"
                    )
                );

        if (me.getId() != userId
                && target.getRole() != Role.FACULTY) {
            throw new SecurityException(
                "This profile picture is private"
            );
        }

        Path path = photoPath(userId);

        try {
            if (!Files.isRegularFile(path)) {
    return ResponseEntity.noContent()
            .cacheControl(CacheControl.noStore())
            .build();
}

            return ResponseEntity.ok()
                    .contentType(MediaType.IMAGE_PNG)
                    .cacheControl(CacheControl.noStore())
                    .header("X-Content-Type-Options", "nosniff")
                    .body(Files.readAllBytes(path));

        } catch (IOException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @DeleteMapping("/me")
    public ResponseEntity<Void> remove(Authentication auth) {
        var me = accounts.current(auth);

        try {
            Files.deleteIfExists(photoPath(me.getId()));
        } catch (IOException e) {
            throw new IllegalStateException(
                "Profile picture could not be removed"
            );
        }

        return ResponseEntity.noContent().build();
    }
}
