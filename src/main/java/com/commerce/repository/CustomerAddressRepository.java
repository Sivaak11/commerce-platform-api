package com.commerce.repository;

import com.commerce.domain.entity.CustomerAddress;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface CustomerAddressRepository extends JpaRepository<CustomerAddress, String> {

    List<CustomerAddress> findByPartyIdOrderByDefaultAddressDescLastUpdatedStampDesc(String partyId);

    Optional<CustomerAddress> findByAddressIdAndPartyId(String addressId, String partyId);

    @Modifying
    @Query("UPDATE CustomerAddress a SET a.defaultAddress = false, a.lastUpdatedStamp = :now "
            + "WHERE a.partyId = :partyId AND a.addressId <> :addressId AND a.defaultAddress = true")
    int clearDefaultForOtherAddresses(@Param("partyId") String partyId,
                                      @Param("addressId") String addressId,
                                      @Param("now") OffsetDateTime now);
}
