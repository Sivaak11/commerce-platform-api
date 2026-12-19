package com.commerce.service;

import com.commerce.domain.entity.CustomerAddress;
import com.commerce.domain.entity.CustomerProfile;
import com.commerce.domain.entity.Party;
import com.commerce.domain.entity.UserLogin;
import com.commerce.dto.AddressDTO;
import com.commerce.dto.AddressRequestDTO;
import com.commerce.dto.ProfileDTO;
import com.commerce.dto.UpdateProfileRequestDTO;
import com.commerce.exception.ConflictException;
import com.commerce.exception.ResourceNotFoundException;
import com.commerce.repository.CustomerAddressRepository;
import com.commerce.repository.CustomerProfileRepository;
import com.commerce.repository.PartyRepository;
import com.commerce.repository.UserLoginRepository;
import com.commerce.security.DatabaseUserDetailsService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProfileService {

    private final UserLoginRepository userLoginRepository;
    private final PartyRepository partyRepository;
    private final CustomerProfileRepository customerProfileRepository;
    private final CustomerAddressRepository customerAddressRepository;
    private final DatabaseUserDetailsService userDetailsService;

    @Transactional
    public ProfileDTO getProfile(String username) {
        UserLogin user = requireUser(username);
        CustomerProfile profile = resolveOrInitializeProfile(user);
        return toProfileDTO(profile, user);
    }

    @Transactional
    public ProfileDTO updateProfile(String username, UpdateProfileRequestDTO request) {
        UserLogin user = requireUser(username);
        CustomerProfile profile = resolveOrInitializeProfile(user);

        String normalizedEmail = request.getEmail().trim().toLowerCase();
        Optional<CustomerProfile> existingByEmail = customerProfileRepository.findByEmailIgnoreCase(normalizedEmail);
        if (existingByEmail.isPresent() && !existingByEmail.get().getPartyId().equals(profile.getPartyId())) {
            throw new ConflictException("Email is already associated with another account");
        }

        OffsetDateTime now = OffsetDateTime.now();
        profile.setFirstName(request.getFirstName().trim());
        profile.setLastName(StringUtils.hasText(request.getLastName()) ? request.getLastName().trim() : "");
        profile.setEmail(normalizedEmail);
        profile.setPhone(StringUtils.hasText(request.getPhone()) ? request.getPhone().trim() : "");
        profile.setLastUpdatedStamp(now);
        customerProfileRepository.save(profile);

        partyRepository.findById(profile.getPartyId()).ifPresent(party -> {
            String fullName = profile.getFirstName()
                    + (StringUtils.hasText(profile.getLastName()) ? " " + profile.getLastName() : "");
            party.setDescription(fullName);
            party.setLastUpdatedStamp(now);
            partyRepository.save(party);
        });

        return toProfileDTO(profile, user);
    }

    @Transactional(readOnly = true)
    public List<AddressDTO> listAddresses(String username) {
        UserLogin user = requireUser(username);
        String partyId = resolvePartyId(user);
        return customerAddressRepository.findByPartyIdOrderByDefaultAddressDescLastUpdatedStampDesc(partyId)
                .stream()
                .map(ProfileService::toAddressDTO)
                .collect(Collectors.toList());
    }

    @Transactional
    public AddressDTO addAddress(String username, AddressRequestDTO request) {
        UserLogin user = requireUser(username);
        String partyId = resolvePartyId(user);
        ensurePartyExists(partyId, user.getUserLoginId());

        List<CustomerAddress> existing = customerAddressRepository
                .findByPartyIdOrderByDefaultAddressDescLastUpdatedStampDesc(partyId);
        boolean makeDefault = request.isDefaultAddress() || existing.isEmpty();

        OffsetDateTime now = OffsetDateTime.now();
        String addressId = "ADDR_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();

        CustomerAddress addr = new CustomerAddress();
        addr.setAddressId(addressId);
        addr.setPartyId(partyId);
        applyAddressFields(addr, request);
        addr.setDefaultAddress(makeDefault);
        addr.setCreatedStamp(now);
        addr.setLastUpdatedStamp(now);

        if (makeDefault && !existing.isEmpty()) {
            customerAddressRepository.clearDefaultForOtherAddresses(partyId, addressId, now);
        }
        return toAddressDTO(customerAddressRepository.save(addr));
    }

    @Transactional
    public AddressDTO updateAddress(String username, String addressId, AddressRequestDTO request) {
        UserLogin user = requireUser(username);
        String partyId = resolvePartyId(user);
        CustomerAddress addr = customerAddressRepository.findByAddressIdAndPartyId(addressId, partyId)
                .orElseThrow(() -> new ResourceNotFoundException("Address not found: " + addressId));

        OffsetDateTime now = OffsetDateTime.now();
        applyAddressFields(addr, request);
        if (request.isDefaultAddress()) {
            addr.setDefaultAddress(true);
            customerAddressRepository.clearDefaultForOtherAddresses(partyId, addressId, now);
        }
        addr.setLastUpdatedStamp(now);
        return toAddressDTO(customerAddressRepository.save(addr));
    }

    @Transactional
    public List<AddressDTO> setDefaultAddress(String username, String addressId) {
        UserLogin user = requireUser(username);
        String partyId = resolvePartyId(user);
        CustomerAddress addr = customerAddressRepository.findByAddressIdAndPartyId(addressId, partyId)
                .orElseThrow(() -> new ResourceNotFoundException("Address not found: " + addressId));

        OffsetDateTime now = OffsetDateTime.now();
        customerAddressRepository.clearDefaultForOtherAddresses(partyId, addressId, now);
        addr.setDefaultAddress(true);
        addr.setLastUpdatedStamp(now);
        customerAddressRepository.save(addr);
        return listAddresses(username);
    }

    @Transactional
    public List<AddressDTO> deleteAddress(String username, String addressId) {
        UserLogin user = requireUser(username);
        String partyId = resolvePartyId(user);
        CustomerAddress addr = customerAddressRepository.findByAddressIdAndPartyId(addressId, partyId)
                .orElseThrow(() -> new ResourceNotFoundException("Address not found: " + addressId));

        boolean wasDefault = addr.isDefaultAddress();
        customerAddressRepository.delete(addr);

        List<CustomerAddress> remaining = customerAddressRepository
                .findByPartyIdOrderByDefaultAddressDescLastUpdatedStampDesc(partyId);
        if (wasDefault && !remaining.isEmpty()) {
            CustomerAddress nextDefault = remaining.get(0);
            nextDefault.setDefaultAddress(true);
            nextDefault.setLastUpdatedStamp(OffsetDateTime.now());
            customerAddressRepository.save(nextDefault);
        }
        return remaining.stream().map(ProfileService::toAddressDTO).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public CustomerAddress getOwnedAddress(String username, String addressId) {
        UserLogin user = requireUser(username);
        String partyId = resolvePartyId(user);
        return customerAddressRepository.findByAddressIdAndPartyId(addressId, partyId)
                .orElseThrow(() -> new ResourceNotFoundException("Address not found: " + addressId));
    }

    private UserLogin requireUser(String username) {
        return userLoginRepository.findById(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
    }

    private String resolvePartyId(UserLogin user) {
        return StringUtils.hasText(user.getPartyId()) ? user.getPartyId() : user.getUserLoginId();
    }

    private Party ensurePartyExists(String partyId, String fallbackName) {
        return partyRepository.findById(partyId).orElseGet(() -> {
            OffsetDateTime now = OffsetDateTime.now();
            Party party = new Party();
            party.setPartyId(partyId);
            party.setPartyTypeId("PERSON");
            party.setPreferredCurrencyUomId("INR");
            party.setStatusId("PARTY_ENABLED");
            party.setDescription(fallbackName);
            party.setCreatedStamp(now);
            party.setLastUpdatedStamp(now);
            return partyRepository.save(party);
        });
    }

    private CustomerProfile resolveOrInitializeProfile(UserLogin user) {
        Optional<CustomerProfile> existing = customerProfileRepository.findByUserLoginId(user.getUserLoginId());
        if (existing.isPresent()) {
            return existing.get();
        }
        String partyId = resolvePartyId(user);
        Party party = ensurePartyExists(partyId, user.getUserLoginId());
        String desc = StringUtils.hasText(party.getDescription()) ? party.getDescription().trim() : user.getUserLoginId();
        String[] parts = desc.split("\\s+", 2);
        OffsetDateTime now = OffsetDateTime.now();

        CustomerProfile profile = new CustomerProfile();
        profile.setPartyId(partyId);
        profile.setUserLoginId(user.getUserLoginId());
        profile.setFirstName(parts[0]);
        profile.setLastName(parts.length > 1 ? parts[1] : "");
        profile.setEmail(user.getUserLoginId().contains("@")
                ? user.getUserLoginId().toLowerCase()
                : user.getUserLoginId().toLowerCase() + "@example.local");
        profile.setPhone("");
        profile.setCreatedStamp(now);
        profile.setLastUpdatedStamp(now);
        return customerProfileRepository.save(profile);
    }

    private static void applyAddressFields(CustomerAddress addr, AddressRequestDTO req) {
        addr.setLabel(StringUtils.hasText(req.getLabel()) ? req.getLabel().trim() : "Home");
        addr.setFullName(req.getFullName().trim());
        addr.setPhone(req.getPhone().trim());
        addr.setAddressLine1(req.getAddressLine1().trim());
        addr.setAddressLine2(StringUtils.hasText(req.getAddressLine2()) ? req.getAddressLine2().trim() : "");
        addr.setCity(req.getCity().trim());
        addr.setState(req.getState().trim());
        addr.setPostalCode(req.getPostalCode().trim());
        addr.setCountry(StringUtils.hasText(req.getCountry()) ? req.getCountry().trim() : "India");
    }

    private ProfileDTO toProfileDTO(CustomerProfile profile, UserLogin user) {
        return ProfileDTO.builder()
                .partyId(profile.getPartyId())
                .username(user.getUserLoginId())
                .firstName(profile.getFirstName())
                .lastName(profile.getLastName())
                .email(profile.getEmail())
                .phone(profile.getPhone())
                .roles(userDetailsService.resolveRoleNames(user))
                .build();
    }

    public static AddressDTO toAddressDTO(CustomerAddress addr) {
        return AddressDTO.builder()
                .addressId(addr.getAddressId())
                .label(addr.getLabel())
                .fullName(addr.getFullName())
                .phone(addr.getPhone())
                .addressLine1(addr.getAddressLine1())
                .addressLine2(addr.getAddressLine2())
                .city(addr.getCity())
                .state(addr.getState())
                .postalCode(addr.getPostalCode())
                .country(addr.getCountry())
                .defaultAddress(addr.isDefaultAddress())
                .build();
    }
}
