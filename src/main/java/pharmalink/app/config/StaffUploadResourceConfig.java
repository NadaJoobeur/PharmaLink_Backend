package pharmalink.app.config;

import java.nio.file.Path;
import java.nio.file.Paths;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

// Expose les photos staff stockees localement via une URL statique dediee.
@Configuration
public class StaffUploadResourceConfig implements WebMvcConfigurer {

    @Value("${app.upload.dir:storage}")
    private String uploadDir;

    // Associe l URL publique des photos staff au dossier local de stockage.
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path staffStoragePath = Paths.get(uploadDir, "staff").toAbsolutePath().normalize();
        String resourceLocation = staffStoragePath.toUri().toString();

        registry.addResourceHandler("/uploads/staff/**")
                .addResourceLocations(resourceLocation);
    }
}
