package pharmalink.app.features.statistics.controller;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pharmalink.app.features.statistics.dto.BiPharmacyFunnelResponse;
import pharmalink.app.features.statistics.dto.BiReclamationOverviewResponse;
import pharmalink.app.features.statistics.dto.BiReservationFlowResponse;
import pharmalink.app.features.statistics.dto.BiTerritorialCoverageResponse;
import pharmalink.app.features.statistics.dto.BiTopMedicamentResponse;
import pharmalink.app.features.statistics.dto.BiUserActivityResponse;
import pharmalink.app.features.statistics.service.StatisticsService;
import pharmalink.app.features.statistics.dto.BiHeaderKpisResponse;

@RestController
@RequestMapping("/api/admin/statistics")
@RequiredArgsConstructor
public class AdminStatisticsController {

    private final StatisticsService statisticsService;

    @GetMapping("/top-medications")
    public ResponseEntity<List<BiTopMedicamentResponse>> getTopMedications(
            @RequestParam(defaultValue = "8") int limit) {
        return ResponseEntity.ok(statisticsService.getTopMedications(limit));
    }

    @GetMapping("/user-activity")
    public ResponseEntity<BiUserActivityResponse> getUserActivity() {
        return ResponseEntity.ok(statisticsService.getUserActivity());
    }

    @GetMapping("/territorial-coverage")
    public ResponseEntity<BiTerritorialCoverageResponse> getTerritorialCoverage() {
        return ResponseEntity.ok(statisticsService.getTerritorialCoverage());
    }

    @GetMapping("/reclamation-overview")
    public ResponseEntity<BiReclamationOverviewResponse> getReclamationOverview() {
        return ResponseEntity.ok(statisticsService.getReclamationOverview());
    }

    @GetMapping("/reservation-flow")
    public ResponseEntity<BiReservationFlowResponse> getReservationFlow() {
        return ResponseEntity.ok(statisticsService.getReservationFlow());
    }

    @GetMapping("/pharmacy-funnel")
    public ResponseEntity<BiPharmacyFunnelResponse> getPharmacyFunnel() {
        return ResponseEntity.ok(statisticsService.getPharmacyFunnel());
    }

    @GetMapping("/header-kpis")
        public ResponseEntity<BiHeaderKpisResponse> getHeaderKpis() {
            return ResponseEntity.ok(statisticsService.getHeaderKpis());
    }

}
