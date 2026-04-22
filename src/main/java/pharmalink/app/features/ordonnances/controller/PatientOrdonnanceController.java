package pharmalink.app.features.ordonnances.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import pharmalink.app.features.ordonnances.dto.CreerOrdonnanceUrlRequest;
import pharmalink.app.features.ordonnances.dto.OrdonnanceResponse;
import pharmalink.app.features.ordonnances.service.OrdonnanceService;

@RestController
@RequestMapping("/api/patient/ordonnances")
@RequiredArgsConstructor
// Exposes ordonnance upload and extraction endpoints.
public class PatientOrdonnanceController {

    private final OrdonnanceService ordonnanceService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
// Creates ordonnance from multipart payload with file and/or URL.
    public ResponseEntity<OrdonnanceResponse> createOrdonnanceMultipart(
            @RequestParam(required = false) MultipartFile imageFile,
            @RequestParam(required = false) String imageUrl
    ) {
        OrdonnanceResponse response = ordonnanceService.createOrdonnance(imageFile, imageUrl);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
// Creates ordonnance from URL-only JSON payload.
    public ResponseEntity<OrdonnanceResponse> createOrdonnanceFromUrl(
            @Valid @RequestBody CreerOrdonnanceUrlRequest request
    ) {
        OrdonnanceResponse response = ordonnanceService.createOrdonnanceFromUrl(request.getImageUrl());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/{id}/extract")
// Runs extraction flow for one ordonnance owned by current patient.
    public ResponseEntity<OrdonnanceResponse> extract(@PathVariable String id) {
        return ResponseEntity.ok(ordonnanceService.extract(id));
    }
}


