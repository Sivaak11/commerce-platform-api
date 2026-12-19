package com.commerce.repository;

import com.commerce.domain.entity.Party;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PartyRepository extends JpaRepository<Party, String> {

    List<Party> findByPartyTypeId(String partyTypeId);

    Page<Party> findByStatusId(String statusId, Pageable pageable);

    Page<Party> findByPartyTypeIdAndStatusId(String partyTypeId, String statusId, Pageable pageable);
}
