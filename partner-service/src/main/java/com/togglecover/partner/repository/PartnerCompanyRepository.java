package com.togglecover.partner.repository;

import com.togglecover.partner.model.PartnerCompany;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PartnerCompanyRepository extends MongoRepository<PartnerCompany, String> {

    Optional<PartnerCompany> findByCompanyId(String companyId);

    Optional<PartnerCompany> findByEmail(String email);

    List<PartnerCompany> findByStatus(PartnerCompany.PartnerStatus status);

    List<PartnerCompany> findByTier(PartnerCompany.PartnerTier tier);

    @Query("{ 'status': 'ACTIVE', 'isActive': true }")
    List<PartnerCompany> findActivePartners();

    @Query("{ 'partnershipEndDate': { $lt: ?0 } }")
    List<PartnerCompany> findExpiringPartners(java.time.LocalDateTime date);

    @Query("{ 'address.city': ?0 }")
    List<PartnerCompany> findByCity(String city);

    Page<PartnerCompany> findByStatus(PartnerCompany.PartnerStatus status, Pageable pageable);

    Page<PartnerCompany> findByTier(PartnerCompany.PartnerTier tier, Pageable pageable);

    @Query("{ 'name': { $regex: ?0, $options: 'i' } }")
    Page<PartnerCompany> searchByName(String name, Pageable pageable);

    long countByStatus(PartnerCompany.PartnerStatus status);

    long countByTier(PartnerCompany.PartnerTier tier);
}