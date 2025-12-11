package com.togglecover.partner.controller;

import com.togglecover.common.dto.ApiResponse;
import com.togglecover.partner.dto.*;
import com.togglecover.partner.model.PartnerCompany;
import com.togglecover.partner.model.WorkerManagement;
import com.togglecover.partner.service.PartnerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/partners")
@RequiredArgsConstructor
@Tag(name = "Partners", description = "Partner company management endpoints")
public class PartnerController {

    private final PartnerService partnerService;

    // Partner Management Endpoints

    @Operation(summary = "Register new partner")
    @PostMapping("/register")
    public ResponseEntity<ApiResponse<PartnerCompanyDTO>> registerPartner(
            @Valid @RequestBody PartnerRegistrationRequest request) {
        PartnerCompanyDTO partner = partnerService.registerPartner(request);
        return ResponseEntity.ok(ApiResponse.success("Partner registered successfully", partner));
    }

    @Operation(summary = "Get partner details")
    @GetMapping("/{partnerId}")
    public ResponseEntity<ApiResponse<PartnerCompanyDTO>> getPartner(@PathVariable String partnerId) {
        PartnerCompanyDTO partner = partnerService.getPartner(partnerId);
        return ResponseEntity.ok(ApiResponse.success(partner));
    }

    @Operation(summary = "Get all partners")
    @GetMapping
    public ResponseEntity<ApiResponse<List<PartnerCompanyDTO>>> getAllPartners(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        List<PartnerCompanyDTO> partners = partnerService.getAllPartners(page, size);
        return ResponseEntity.ok(ApiResponse.success(partners));
    }

    @Operation(summary = "Update partner status")
    @PutMapping("/{partnerId}/status")
    public ResponseEntity<ApiResponse<PartnerCompanyDTO>> updatePartnerStatus(
            @PathVariable String partnerId,
            @RequestParam PartnerCompany.PartnerStatus status,
            @RequestParam(required = false) String remarks) {
        PartnerCompanyDTO partner = partnerService.updatePartnerStatus(partnerId, status, remarks);
        return ResponseEntity.ok(ApiResponse.success("Partner status updated", partner));
    }

    @Operation(summary = "Update partner details")
    @PutMapping("/{partnerId}")
    public ResponseEntity<ApiResponse<PartnerCompanyDTO>> updatePartner(
            @PathVariable String partnerId,
            @Valid @RequestBody PartnerUpdateRequest request) {
        PartnerCompanyDTO partner = partnerService.updatePartner(partnerId, request);
        return ResponseEntity.ok(ApiResponse.success("Partner updated successfully", partner));
    }

    // Worker Management Endpoints

    @Operation(summary = "Add worker")
    @PostMapping("/{partnerId}/workers")
    public ResponseEntity<ApiResponse<WorkerManagementDTO>> addWorker(
            @PathVariable String partnerId,
            @Valid @RequestBody AddWorkerRequest request) {
        WorkerManagementDTO worker = partnerService.addWorker(partnerId, request);
        return ResponseEntity.ok(ApiResponse.success("Worker added successfully", worker));
    }

    @Operation(summary = "Bulk add workers")
    @PostMapping("/{partnerId}/workers/bulk")
    public ResponseEntity<ApiResponse<WorkerManagementDTO>> bulkAddWorkers(
            @PathVariable String partnerId,
            @Valid @RequestBody List<AddWorkerRequest> requests) {
        WorkerManagementDTO result = partnerService.bulkAddWorkers(partnerId, requests);
        return ResponseEntity.ok(ApiResponse.success(result.getMessage(), result));
    }

    @Operation(summary = "Get worker details")
    @GetMapping("/{partnerId}/workers/{workerId}")
    public ResponseEntity<ApiResponse<WorkerManagementDTO>> getWorker(
            @PathVariable String partnerId,
            @PathVariable String workerId) {
        WorkerManagementDTO worker = partnerService.getWorker(partnerId, workerId);
        return ResponseEntity.ok(ApiResponse.success(worker));
    }

    @Operation(summary = "Get all workers for partner")
    @GetMapping("/{partnerId}/workers")
    public ResponseEntity<ApiResponse<List<WorkerManagementDTO>>> getWorkersByPartner(
            @PathVariable String partnerId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        List<WorkerManagementDTO> workers = partnerService.getWorkersByPartner(partnerId, page, size);
        return ResponseEntity.ok(ApiResponse.success(workers));
    }

    @Operation(summary = "Search workers")
    @PostMapping("/{partnerId}/workers/search")
    public ResponseEntity<ApiResponse<List<WorkerManagementDTO>>> searchWorkers(
            @PathVariable String partnerId,
            @Valid @RequestBody WorkerSearchRequest searchRequest) {
        List<WorkerManagementDTO> workers = partnerService.searchWorkers(partnerId, searchRequest);
        return ResponseEntity.ok(ApiResponse.success(workers));
    }

    @Operation(summary = "Update worker status")
    @PutMapping("/{partnerId}/workers/{workerId}/status")
    public ResponseEntity<ApiResponse<WorkerManagementDTO>> updateWorkerStatus(
            @PathVariable String partnerId,
            @PathVariable String workerId,
            @RequestParam WorkerManagement.WorkerStatus status,
            @RequestParam(required = false) String remarks) {
        WorkerManagementDTO worker = partnerService.updateWorkerStatus(partnerId, workerId, status, remarks);
        return ResponseEntity.ok(ApiResponse.success("Worker status updated", worker));
    }

    @Operation(summary = "Update worker subsidy")
    @PutMapping("/{partnerId}/workers/{workerId}/subsidy")
    public ResponseEntity<ApiResponse<WorkerManagementDTO>> updateWorkerSubsidy(
            @PathVariable String partnerId,
            @PathVariable String workerId,
            @RequestParam Double subsidyAmount) {
        WorkerManagementDTO worker = partnerService.updateWorkerSubsidy(
                partnerId, workerId, java.math.BigDecimal.valueOf(subsidyAmount));
        return ResponseEntity.ok(ApiResponse.success("Worker subsidy updated", worker));
    }

    // Analytics Endpoints

    @Operation(summary = "Get partner analytics")
    @GetMapping("/{partnerId}/analytics")
    public ResponseEntity<ApiResponse<PartnerAnalyticsDTO>> getPartnerAnalytics(
            @PathVariable String partnerId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        PartnerAnalyticsDTO analytics = partnerService.getPartnerAnalytics(partnerId, startDate, endDate);
        return ResponseEntity.ok(ApiResponse.success(analytics));
    }

    @Operation(summary = "Get zone analytics")
    @GetMapping("/{partnerId}/zones/{zoneId}/analytics")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getZoneAnalytics(
            @PathVariable String partnerId,
            @PathVariable String zoneId) {
        Map<String, Object> analytics = partnerService.getZoneAnalytics(partnerId, zoneId);
        return ResponseEntity.ok(ApiResponse.success(analytics));
    }

    // Communication Endpoints

    @Operation(summary = "Send bulk notification to workers")
    @PostMapping("/{partnerId}/notifications/bulk")
    public ResponseEntity<ApiResponse<Void>> sendBulkNotification(
            @PathVariable String partnerId,
            @Valid @RequestBody BulkNotificationRequest request) {
        partnerService.sendBulkNotification(partnerId, request);
        return ResponseEntity.ok(ApiResponse.success("Bulk notification sent", null));
    }
}