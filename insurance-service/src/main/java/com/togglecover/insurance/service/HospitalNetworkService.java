package com.togglecover.insurance.service;

import org.springframework.stereotype.Service;
import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;

@Service
@Slf4j
public class HospitalNetworkService {

    // Mock network hospital IDs - in production, this would come from a database
    private final Set<String> networkHospitals = new HashSet<>();

    public HospitalNetworkService() {
        // Initialize with some mock network hospitals
        initializeNetworkHospitals();
    }

    private void initializeNetworkHospitals() {
        networkHospitals.add("HOSP001");
        networkHospitals.add("HOSP002");
        networkHospitals.add("HOSP003");
        networkHospitals.add("HOSP004");
        networkHospitals.add("HOSP005");
    }

    public boolean isNetworkHospital(String hospitalId) {
        if (hospitalId == null || hospitalId.trim().isEmpty()) {
            return false;
        }

        boolean isNetwork = networkHospitals.contains(hospitalId);
        log.info("Hospital {} is {} in network", hospitalId, isNetwork ? "" : "NOT");
        return isNetwork;
    }

    public void addNetworkHospital(String hospitalId, String hospitalName) {
        networkHospitals.add(hospitalId);
        log.info("Added hospital to network: {} ({})", hospitalName, hospitalId);
    }

    public void removeNetworkHospital(String hospitalId) {
        networkHospitals.remove(hospitalId);
        log.info("Removed hospital from network: {}", hospitalId);
    }

    public Set<String> getNetworkHospitals() {
        return new HashSet<>(networkHospitals);
    }

    public BigDecimal getNetworkDiscountRate() {
        return BigDecimal.valueOf(0.8); // 20% discount for network hospitals
    }

    public BigDecimal calculateNetworkApprovedAmount(BigDecimal claimedAmount) {
        // Network hospitals get 100% coverage
        return claimedAmount;
    }

    public BigDecimal calculateNonNetworkApprovedAmount(BigDecimal claimedAmount) {
        // Non-network hospitals get 80% coverage (20% co-payment)
        return claimedAmount.multiply(BigDecimal.valueOf(0.8));
    }
}