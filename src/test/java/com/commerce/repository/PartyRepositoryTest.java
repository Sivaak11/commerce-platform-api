package com.commerce.repository;

import com.commerce.domain.entity.Party;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.OffsetDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class PartyRepositoryTest {

    @Autowired
    private PartyRepository partyRepository;

    @Test
    void testSaveAndFindPartyInDatabase() {
        Party party = new Party();
        party.setPartyId("TEST_PARTY_01");
        party.setPartyTypeId("PERSON");
        party.setPreferredCurrencyUomId("INR");
        party.setStatusId("PARTY_ENABLED");
        party.setDescription("Test Party");
        party.setCreatedStamp(OffsetDateTime.now());
        party.setLastUpdatedStamp(OffsetDateTime.now());
        partyRepository.saveAndFlush(party);

        Optional<Party> found = partyRepository.findById("TEST_PARTY_01");
        assertThat(found).isPresent();
        assertThat(found.get().getStatusId()).isEqualTo("PARTY_ENABLED");
    }
}
