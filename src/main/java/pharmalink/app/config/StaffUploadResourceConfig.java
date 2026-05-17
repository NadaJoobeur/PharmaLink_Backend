package pharmalink.app.config;

import java.nio.file.Path;
import java.nio.file.Paths;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

// Expose les photos de profil stockees localement via des URLs statiques dediees.
@Configuration
public class StaffUploadResourceConfig implements WebMvcConfigurer {

    @Value("${app.upload.dir:storage}")
    private String uploadDir;

    // Associe les URLs publiques des photos de profil aux dossiers locaux de stockage.
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path staffStoragePath = Paths.get(uploadDir, "staff").toAbsolutePath().normalize();
        Path usersStoragePath = Paths.get(uploadDir, "users").toAbsolutePath().normalize();
        Path ordonnancesStoragePath = Paths.get(uploadDir, "ordonnances").toAbsolutePath().normalize();
        String staffResourceLocation = staffStoragePath.toUri().toString();
        String usersResourceLocation = usersStoragePath.toUri().toString();
        String ordonnancesResourceLocation = ordonnancesStoragePath.toUri().toString();

        registry.addResourceHandler("/uploads/staff/**")
                .addResourceLocations(staffResourceLocation);

        registry.addResourceHandler("/uploads/users/**")
                .addResourceLocations(usersResourceLocation);

        registry.addResourceHandler("/uploads/ordonnances/**")
                .addResourceLocations(ordonnancesResourceLocation);
    }
}
