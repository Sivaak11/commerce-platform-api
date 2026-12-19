package com.commerce.service;

import com.commerce.domain.entity.Party;
import com.commerce.dto.PartyDTO;
import com.commerce.repository.PartyRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PartyService {

    private final PartyRepository partyRepository;

    public Page<PartyDTO> getAllParties(String statusId, Pageable pageable) {
        Page<Party> page = (statusId != null && !statusId.isBlank())
                ? partyRepository.findByStatusId(statusId, pageable)
                : partyRepository.findAll(pageable);
        return page.map(this::toDTO);
    }

    public Optional<PartyDTO> getPartyById(String partyId) {
        return partyRepository.findById(partyId).map(this::toDTO);
    }

    public PartyDTO toDTO(Party entity) {
        if (entity == null) return null;
        return PartyDTO.builder()
                .partyId(entity.getPartyId())
                .partyTypeId(entity.getPartyTypeId())
                .externalId(entity.getExternalId())
                .preferredCurrencyUomId(entity.getPreferredCurrencyUomId())
                .description(entity.getDescription())
                .statusId(entity.getStatusId())
                .createdStamp(entity.getCreatedStamp())
                .build();
    }
}
