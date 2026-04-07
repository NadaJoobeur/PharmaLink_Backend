package pharmalink.app.modules.pharmacie.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.annotation.ModelAttribute;
import pharmalink.app.modules.pharmacie.dto.PharmacieRegisterRequest;
import pharmalink.app.modules.pharmacie.dto.PharmacieResponse;
import pharmalink.app.modules.pharmacie.service.PharmacieService;

@RestController
@RequestMapping("/api/pharmacie")
@RequiredArgsConstructor
public class PharmacieController {

    private final PharmacieService pharmacieService;

    // POST /api/pharmacie/register
    @PostMapping(
            value = "/register",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<PharmacieResponse> register(
            @Valid @ModelAttribute PharmacieRegisterRequest request) {

        PharmacieResponse response = pharmacieService.register(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
