package com.togglecover.partner.service;

import com.togglecover.common.exception.ResourceNotFoundException;
import com.togglecover.partner.dto.*;
import com.togglecover.partner.model.PartnerCompany;
import com.togglecover.partner.model.WorkerManagement;
import com.togglecover.partner.repository.PartnerCompanyRepository;
import com.togglecover.partner.repository.WorkerManagementRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class PartnerService {

    private final PartnerCompanyRepository partnerRepository;
    private final WorkerManagementRepository workerRepository;
    private final ModelMapper modelMapper;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final NotificationService notificationService;

    // Partner Management Methods

    public PartnerCompanyDTO registerPartner(PartnerRegistrationRequest request) {
        // Check if partner already exists
        if (partnerRepository.findByCompanyId(request.getCompanyId()).isPresent()) {
            throw new RuntimeException("Partner already registered with company ID: " + request.getCompanyId());
        }

        if (partnerRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new RuntimeException("Partner already registered with email: " + request.getEmail());
        }

        PartnerCompany partner = modelMapper.map(request, PartnerCompany.class);
        partner.setId(UUID.randomUUID().toString());
        partner.setStatus(PartnerCompany.PartnerStatus.PENDING);
        partner.setIsActive(false);
        partner.setPartnershipStartDate(LocalDateTime.now());
        partner.setCreatedAt(LocalDateTime.now());
        partner.setUpdatedAt(LocalDateTime.now());

        // Set default settings
        Map<String, Object> settings = new HashMap<>();
        settings.put("autoApproveWorkers", false);
        settings.put("notificationsEnabled", true);
        settings.put("dashboardTheme", "light");
        settings.put("defaultSubsidy", BigDecimal.valueOf(5.0));
        partner.setSettings(settings);

        partner = partnerRepository.save(partner);

        log.info("Partner registered: {} ({})", partner.getName(), partner.getCompanyId());

        // Send welcome email
        sendWelcomeEmail(partner);

        return modelMapper.map(partner, PartnerCompanyDTO.class);
    }

    @Transactional
    public PartnerCompanyDTO updatePartnerStatus(String partnerId, PartnerCompany.PartnerStatus status, String remarks) {
        PartnerCompany partner = partnerRepository.findById(partnerId)
                .orElseThrow(() -> new ResourceNotFoundException("Partner not found"));

        PartnerCompany.PartnerStatus oldStatus = partner.getStatus();
        partner.setStatus(status);

        if (status == PartnerCompany.PartnerStatus.ACTIVE) {
            partner.setIsActive(true);
            partner.setPartnershipStartDate(LocalDateTime.now());

            // Generate API keys
            PartnerCompany.IntegrationDetails integration = PartnerCompany.IntegrationDetails.builder()
                    .apiKey(generateApiKey())
                    .secretKey(generateSecretKey())
                    .authToken(generateAuthToken())
                    .tokenExpiry(LocalDateTime.now().plusYears(1))
                    .isApiEnabled(true)
                    .isWebhookEnabled(false)
                    .isSsoEnabled(false)
                    .build();
            partner.setIntegrationDetails(integration);

            // Send activation email
            sendActivationEmail(partner);
        }

        partner.setUpdatedAt(LocalDateTime.now());
        partner = partnerRepository.save(partner);

        log.info("Partner {} status updated from {} to {}",
                partnerId, oldStatus, status);

        // Publish status change event
        Map<String, Object> event = Map.of(
                "partnerId", partnerId,
                "oldStatus", oldStatus.name(),
                "newStatus", status.name(),
                "timestamp", LocalDateTime.now().toString(),
                "remarks", remarks
        );
        kafkaTemplate.send("partner-status-changes", event);

        return modelMapper.map(partner, PartnerCompanyDTO.class);
    }

    public PartnerCompanyDTO getPartner(String partnerId) {
        PartnerCompany partner = partnerRepository.findById(partnerId)
                .orElseThrow(() -> new ResourceNotFoundException("Partner not found"));
        return modelMapper.map(partner, PartnerCompanyDTO.class);
    }

    public List<PartnerCompanyDTO> getAllPartners(int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<PartnerCompany> partners = partnerRepository.findAll(pageable);

        return partners.getContent().stream()
                .map(partner -> modelMapper.map(partner, PartnerCompanyDTO.class))
                .collect(Collectors.toList());
    }

    @Transactional
    public PartnerCompanyDTO updatePartner(String partnerId, PartnerUpdateRequest request) {
        PartnerCompany partner = partnerRepository.findById(partnerId)
                .orElseThrow(() -> new ResourceNotFoundException("Partner not found"));

        // Update fields
        if (request.getName() != null) partner.setName(request.getName());
        if (request.getDisplayName() != null) partner.setDisplayName(request.getDisplayName());
        if (request.getDescription() != null) partner.setDescription(request.getDescription());
        if (request.getPhone() != null) partner.setPhone(request.getPhone());
        if (request.getWebsite() != null) partner.setWebsite(request.getWebsite());
        if (request.getLogoUrl() != null) partner.setLogoUrl(request.getLogoUrl());

        if (request.getAddress() != null) {
            partner.setAddress(modelMapper.map(request.getAddress(), PartnerCompany.Address.class));
        }

        if (request.getContactPerson() != null) {
            partner.setContactPerson(modelMapper.map(request.getContactPerson(), PartnerCompany.ContactPerson.class));
        }

        if (request.getSettings() != null) {
            partner.getSettings().putAll(request.getSettings());
        }

        partner.setUpdatedAt(LocalDateTime.now());
        partner = partnerRepository.save(partner);

        return modelMapper.map(partner, PartnerCompanyDTO.class);
    }

    // Worker Management Methods

    @Transactional
    public WorkerManagementDTO addWorker(String partnerId, AddWorkerRequest request) {
        PartnerCompany partner = partnerRepository.findById(partnerId)
                .orElseThrow(() -> new ResourceNotFoundException("Partner not found"));

        // Check if worker already exists
        workerRepository.findByPartnerIdAndWorkerId(partnerId, request.getWorkerId())
                .ifPresent(worker -> {
                    throw new RuntimeException("Worker already exists with ID: " + request.getWorkerId());
                });

        WorkerManagement worker = modelMapper.map(request, WorkerManagement.class);
        worker.setId(UUID.randomUUID().toString());
        worker.setPartnerId(partnerId);
        worker.setStatus(WorkerManagement.WorkerStatus.ACTIVE);
        worker.setSubsidyAmount(partner.getSettings().get("defaultSubsidy") != null ?
                new BigDecimal(partner.getSettings().get("defaultSubsidy").toString()) :
                BigDecimal.valueOf(5.0));
        worker.setTotalSubsidyProvided(BigDecimal.ZERO);

        // Initialize metrics
        WorkerManagement.CoverageMetrics coverageMetrics = WorkerManagement.CoverageMetrics.builder()
                .totalDays(0)
                .coveredDays(0)
                .coveragePercentage(0.0)
                .currentStreak(0)
                .longestStreak(0)
                .totalPremiumPaid(BigDecimal.ZERO)
                .totalSubsidyUsed(BigDecimal.ZERO)
                .totalClaims(0)
                .totalClaimAmount(BigDecimal.ZERO)
                .healthScore(50)
                .healthPoints(0)
                .build();
        worker.setCoverageMetrics(coverageMetrics);

        worker.setCreatedAt(LocalDateTime.now());
        worker.setUpdatedAt(LocalDateTime.now());

        worker = workerRepository.save(worker);

        log.info("Worker added: {} to partner: {}", worker.getWorkerId(), partnerId);

        // Publish worker added event
        Map<String, Object> event = Map.of(
                "partnerId", partnerId,
                "workerId", worker.getWorkerId(),
                "userId", worker.getUserId(),
                "action", "ADDED",
                "timestamp", LocalDateTime.now().toString()
        );
        kafkaTemplate.send("worker-management-events", event);

        return modelMapper.map(worker, WorkerManagementDTO.class);
    }

    @Transactional
    public WorkerManagementDTO bulkAddWorkers(String partnerId, List<AddWorkerRequest> requests) {
        PartnerCompany partner = partnerRepository.findById(partnerId)
                .orElseThrow(() -> new ResourceNotFoundException("Partner not found"));

        List<WorkerManagement> workers = requests.stream()
                .map(request -> {
                    WorkerManagement worker = modelMapper.map(request, WorkerManagement.class);
                    worker.setId(UUID.randomUUID().toString());
                    worker.setPartnerId(partnerId);
                    worker.setStatus(WorkerManagement.WorkerStatus.ACTIVE);
                    worker.setSubsidyAmount(partner.getSettings().get("defaultSubsidy") != null ?
                            new BigDecimal(partner.getSettings().get("defaultSubsidy").toString()) :
                            BigDecimal.valueOf(5.0));
                    worker.setTotalSubsidyProvided(BigDecimal.ZERO);

                    WorkerManagement.CoverageMetrics coverageMetrics = WorkerManagement.CoverageMetrics.builder()
                            .totalDays(0)
                            .coveredDays(0)
                            .coveragePercentage(0.0)
                            .currentStreak(0)
                            .longestStreak(0)
                            .totalPremiumPaid(BigDecimal.ZERO)
                            .totalSubsidyUsed(BigDecimal.ZERO)
                            .totalClaims(0)
                            .totalClaimAmount(BigDecimal.ZERO)
                            .healthScore(50)
                            .healthPoints(0)
                            .build();
                    worker.setCoverageMetrics(coverageMetrics);

                    worker.setCreatedAt(LocalDateTime.now());
                    worker.setUpdatedAt(LocalDateTime.now());

                    return worker;
                })
                .collect(Collectors.toList());

        workerRepository.saveAll(workers);

        log.info("Bulk added {} workers to partner: {}", workers.size(), partnerId);

        return WorkerManagementDTO.builder()
                .message("Successfully added " + workers.size() + " workers")
                .totalAdded(workers.size())
                .build();
    }

    public WorkerManagementDTO getWorker(String partnerId, String workerId) {
        WorkerManagement worker = workerRepository.findByPartnerIdAndWorkerId(partnerId, workerId)
                .orElseThrow(() -> new ResourceNotFoundException("Worker not found"));
        return modelMapper.map(worker, WorkerManagementDTO.class);
    }

    public List<WorkerManagementDTO> getWorkersByPartner(String partnerId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<WorkerManagement> workers = workerRepository.findByPartnerId(partnerId, pageable);

        return workers.getContent().stream()
                .map(worker -> modelMapper.map(worker, WorkerManagementDTO.class))
                .collect(Collectors.toList());
    }

    public List<WorkerManagementDTO> searchWorkers(String partnerId, WorkerSearchRequest searchRequest) {
        // Implement search with multiple criteria
        List<WorkerManagement> workers = workerRepository.findByPartnerIdAndStatus(
                partnerId, WorkerManagement.WorkerStatus.ACTIVE);

        // Apply filters
        return workers.stream()
                .filter(worker -> {
                    if (searchRequest.getZoneId() != null &&
                            !searchRequest.getZoneId().equals(worker.getZone().getZoneId())) {
                        return false;
                    }
                    if (searchRequest.getDepartment() != null &&
                            !searchRequest.getDepartment().equals(worker.getDepartment())) {
                        return false;
                    }
                    if (searchRequest.getMinCoveragePercentage() != null &&
                            worker.getCoverageMetrics().getCoveragePercentage() <
                                    searchRequest.getMinCoveragePercentage()) {
                        return false;
                    }
                    return searchRequest.getMinHealthScore() == null ||
                            worker.getCoverageMetrics().getHealthScore() >= searchRequest.getMinHealthScore();
                })
                .map(worker -> modelMapper.map(worker, WorkerManagementDTO.class))
                .collect(Collectors.toList());
    }

    @Transactional
    public WorkerManagementDTO updateWorkerStatus(String partnerId, String workerId,
                                                  WorkerManagement.WorkerStatus status, String remarks) {
        WorkerManagement worker = workerRepository.findByPartnerIdAndWorkerId(partnerId, workerId)
                .orElseThrow(() -> new ResourceNotFoundException("Worker not found"));

        WorkerManagement.WorkerStatus oldStatus = worker.getStatus();
        worker.setStatus(status);

        if (status == WorkerManagement.WorkerStatus.TERMINATED) {
            worker.setTerminationDate(LocalDate.now());
        }

        worker.setUpdatedAt(LocalDateTime.now());
        worker = workerRepository.save(worker);

        log.info("Worker {} status updated from {} to {}",
                workerId, oldStatus, status);

        // Send notification to worker about status change
        if (worker.getUserId() != null) {
            notificationService.sendTemplateNotification(
                    "WORKER_STATUS_CHANGE",
                    worker.getUserId(),
                    Map.of(
                            "oldStatus", oldStatus.name(),
                            "newStatus", status.name(),
                            "remarks", remarks
                    ),
                    List.of("PUSH", "SMS")
            );
        }

        return modelMapper.map(worker, WorkerManagementDTO.class);
    }

    @Transactional
    public WorkerManagementDTO updateWorkerSubsidy(String partnerId, String workerId, BigDecimal subsidyAmount) {
        WorkerManagement worker = workerRepository.findByPartnerIdAndWorkerId(partnerId, workerId)
                .orElseThrow(() -> new ResourceNotFoundException("Worker not found"));

        worker.setSubsidyAmount(subsidyAmount);
        worker.setUpdatedAt(LocalDateTime.now());
        worker = workerRepository.save(worker);

        log.info("Worker {} subsidy updated to {}", workerId, subsidyAmount);

        return modelMapper.map(worker, WorkerManagementDTO.class);
    }

    // Analytics Methods

    public PartnerAnalyticsDTO getPartnerAnalytics(String partnerId, LocalDate startDate, LocalDate endDate) {
        PartnerCompany partner = partnerRepository.findById(partnerId)
                .orElseThrow(() -> new ResourceNotFoundException("Partner not found"));

        List<WorkerManagement> workers = workerRepository.findByPartnerId(partnerId);

        int totalWorkers = workers.size();
        int activeWorkers = (int) workers.stream()
                .filter(w -> w.getStatus() == WorkerManagement.WorkerStatus.ACTIVE)
                .count();

        double averageCoverage = workers.stream()
                .mapToDouble(w -> w.getCoverageMetrics().getCoveragePercentage())
                .average()
                .orElse(0.0);

        double averageHealthScore = workers.stream()
                .mapToDouble(w -> w.getCoverageMetrics().getHealthScore())
                .average()
                .orElse(0.0);

        BigDecimal totalSubsidy = workers.stream()
                .map(WorkerManagement::getTotalSubsidyProvided)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        int totalClaims = workers.stream()
                .mapToInt(w -> w.getCoverageMetrics().getTotalClaims())
                .sum();

        BigDecimal totalClaimAmount = workers.stream()
                .map(w -> w.getCoverageMetrics().getTotalClaimAmount())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Calculate savings vs traditional insurance
        BigDecimal traditionalPremium = BigDecimal.valueOf(totalWorkers * 15000L); // ₹15,000 per worker annually
        BigDecimal ourPremium = workers.stream()
                .map(w -> w.getCoverageMetrics().getTotalPremiumPaid())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal savings = traditionalPremium.subtract(ourPremium);

        return PartnerAnalyticsDTO.builder()
                .partnerId(partnerId)
                .partnerName(partner.getName())
                .periodStart(startDate)
                .periodEnd(endDate)
                .totalWorkers(totalWorkers)
                .activeWorkers(activeWorkers)
                .averageCoverage(averageCoverage)
                .averageHealthScore(averageHealthScore)
                .totalSubsidy(totalSubsidy)
                .totalClaims(totalClaims)
                .totalClaimAmount(totalClaimAmount)
                .traditionalPremium(traditionalPremium)
                .ourPremium(ourPremium)
                .savings(savings)
                .savingsPercentage(traditionalPremium.compareTo(BigDecimal.ZERO) > 0 ?
                        savings.divide(traditionalPremium, 4, java.math.RoundingMode.HALF_UP)
                                .multiply(BigDecimal.valueOf(100)) : BigDecimal.ZERO)
                .build();
    }

    public Map<String, Object> getZoneAnalytics(String partnerId, String zoneId) {
        List<WorkerManagement> zoneWorkers = workerRepository.findByPartnerIdAndZone_ZoneId(partnerId, zoneId);

        Map<String, Object> analytics = new HashMap<>();
        analytics.put("zoneId", zoneId);
        analytics.put("totalWorkers", zoneWorkers.size());
        analytics.put("activeWorkers", zoneWorkers.stream()
                .filter(w -> w.getStatus() == WorkerManagement.WorkerStatus.ACTIVE)
                .count());

        Map<String, Long> statusCount = zoneWorkers.stream()
                .collect(Collectors.groupingBy(
                        w -> w.getStatus().name(),
                        Collectors.counting()));
        analytics.put("statusDistribution", statusCount);

        analytics.put("averageCoverage", zoneWorkers.stream()
                .mapToDouble(w -> w.getCoverageMetrics().getCoveragePercentage())
                .average()
                .orElse(0.0));

        analytics.put("averageHealthScore", zoneWorkers.stream()
                .mapToDouble(w -> w.getCoverageMetrics().getHealthScore())
                .average()
                .orElse(0.0));

        // Top performers
        List<Map<String, Object>> topPerformers = zoneWorkers.stream()
                .sorted((w1, w2) -> Double.compare(
                        w2.getCoverageMetrics().getCoveragePercentage(),
                        w1.getCoverageMetrics().getCoveragePercentage()))
                .limit(5)
                .map(worker -> {
                    Map<String, Object> performer = new HashMap<>();
                    performer.put("workerId", worker.getWorkerId());
                    performer.put("name", worker.getFullName());
                    performer.put("coverage", worker.getCoverageMetrics().getCoveragePercentage());
                    performer.put("healthScore", worker.getCoverageMetrics().getHealthScore());
                    performer.put("streak", worker.getCoverageMetrics().getCurrentStreak());
                    return performer;
                })
                .collect(Collectors.toList());
        analytics.put("topPerformers", topPerformers);

        return analytics;
    }

    // Communication Methods

    @Transactional
    public void sendBulkNotification(String partnerId, BulkNotificationRequest request) {
        PartnerCompany partner = partnerRepository.findById(partnerId)
                .orElseThrow(() -> new ResourceNotFoundException("Partner not found"));

        List<String> workerIds = request.getWorkerIds();
        if ("ALL".equalsIgnoreCase(request.getTarget())) {
            List<WorkerManagement> allWorkers = workerRepository.findByPartnerId(partnerId);
            workerIds = allWorkers.stream()
                    .map(WorkerManagement::getWorkerId)
                    .collect(Collectors.toList());
        } else if ("ZONE".equalsIgnoreCase(request.getTarget())) {
            List<WorkerManagement> zoneWorkers = workerRepository.findByPartnerIdAndZone_ZoneId(
                    partnerId, request.getZoneId());
            workerIds = zoneWorkers.stream()
                    .map(WorkerManagement::getWorkerId)
                    .collect(Collectors.toList());
        }

        // Get user IDs for notifications
        List<String> userIds = workerRepository.findByPartnerIdAndWorkerIdIn(partnerId, workerIds)
                .stream()
                .map(WorkerManagement::getUserId)
                .filter(Objects::nonNull)
                .toList();

        // Send notifications
        for (String userId : userIds) {
            notificationService.sendTemplateNotification(
                    "PARTNER_NOTIFICATION",
                    userId,
                    Map.of(
                            "message", request.getMessage(),
                            "partnerName", partner.getName(),
                            "category", request.getCategory()
                    ),
                    request.getChannels()
            );
        }

        log.info("Sent bulk notification to {} workers of partner {}", userIds.size(), partnerId);
    }

    // Helper Methods

    private String generateApiKey() {
        return "tc_" + UUID.randomUUID().toString().replace("-", "").substring(0, 32);
    }

    private String generateSecretKey() {
        return "tc_sec_" + UUID.randomUUID().toString().replace("-", "").substring(0, 48);
    }

    private String generateAuthToken() {
        return "tc_tok_" + UUID.randomUUID().toString().replace("-", "").substring(0, 64);
    }

    private void sendWelcomeEmail(PartnerCompany partner) {
        // Implement email sending logic
        log.info("Sending welcome email to: {}", partner.getEmail());
    }

    private void sendActivationEmail(PartnerCompany partner) {
        // Implement email sending logic with API keys
        log.info("Sending activation email to: {}", partner.getEmail());
    }
}