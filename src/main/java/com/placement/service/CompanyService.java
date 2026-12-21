package com.placement.service;

import com.placement.dto.CompanyDtos.CompanyRequest;
import com.placement.dto.CompanyDtos.CompanyResponse;
import com.placement.exception.ConflictException;
import com.placement.exception.ResourceNotFoundException;
import com.placement.model.Company;
import com.placement.repository.CompanyRepository;
import com.placement.repository.JobListingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CompanyService {

    private final CompanyRepository companyRepository;
    private final JobListingRepository jobListingRepository;

    public CompanyService(CompanyRepository companyRepository, JobListingRepository jobListingRepository) {
        this.companyRepository = companyRepository;
        this.jobListingRepository = jobListingRepository;
    }

    @Transactional(readOnly = true)
    public List<CompanyResponse> getAllCompanies(String search) {
        String q = search == null ? "" : search.trim().toLowerCase();
        return companyRepository.findAllByOrderByNameAsc().stream()
                .filter(c -> q.isEmpty()
                        || c.getName().toLowerCase().contains(q)
                        || c.getIndustry().toLowerCase().contains(q)
                        || c.getLocation().toLowerCase().contains(q))
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public CompanyResponse createCompany(CompanyRequest request) {
        String name = request.name().trim();
        if (companyRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("A company named '" + name + "' already exists.");
        }
        Company company = new Company();
        applyRequest(company, request);
        companyRepository.save(company);
        return toResponse(company);
    }

    @Transactional
    public CompanyResponse updateCompany(Long id, CompanyRequest request) {
        Company company = companyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found with ID: " + id));
        String name = request.name().trim();
        if (companyRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new ConflictException("Another company named '" + name + "' already exists.");
        }
        applyRequest(company, request);
        companyRepository.save(company);
        return toResponse(company);
    }

    @Transactional
    public void deleteCompany(Long id) {
        Company company = companyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found with ID: " + id));
        companyRepository.delete(company);
    }

    private void applyRequest(Company company, CompanyRequest request) {
        company.setName(request.name().trim());
        company.setIndustry(request.industry().trim());
        company.setWebsite(trimToNull(request.website()));
        company.setLocation(request.location().trim());
        company.setHrName(trimToNull(request.hrName()));
        company.setHrEmail(trimToNull(request.hrEmail()));
        company.setHrPhone(trimToNull(request.hrPhone()));
        company.setDescription(trimToNull(request.description()));
    }

    private CompanyResponse toResponse(Company company) {
        long jobCount = jobListingRepository.countByCompanyId(company.getId());
        return new CompanyResponse(
                company.getId(),
                company.getName(),
                company.getIndustry(),
                company.getWebsite(),
                company.getLocation(),
                company.getHrName(),
                company.getHrEmail(),
                company.getHrPhone(),
                company.getDescription(),
                jobCount,
                company.getCreatedAt()
        );
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
