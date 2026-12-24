package ma.youcode.affiliatelink.profile.service;

import lombok.AllArgsConstructor;
import ma.youcode.affiliatelink.common.exceptions.EmailAlreadyExistsException;
import ma.youcode.affiliatelink.common.exceptions.ResourcesNotFoundException;
import ma.youcode.affiliatelink.profile.dto.request.CreateAdvertiserRequestDTO;
import ma.youcode.affiliatelink.profile.dto.response.AdvertiserResponseDTO;
import ma.youcode.affiliatelink.profile.entities.Advertiser;
import ma.youcode.affiliatelink.profile.repository.AdvertiserRepository;
import org.springframework.context.annotation.Primary;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@AllArgsConstructor
@Primary
public class AdvertiserServiceImpl implements AdvertiserService {
    private final PasswordEncoder passwordEncoder;
    private final AdvertiserRepository advertiserRepository;

    @Transactional
    public AdvertiserResponseDTO createAdvertiser(CreateAdvertiserRequestDTO dto) {
        if (advertiserRepository.existsByEmail(dto.email())) {
            throw new EmailAlreadyExistsException("Email already existe.");
        }

        Advertiser advertiser = Advertiser.builder()
                .email(dto.email())
                .passwordHash(passwordEncoder.encode(dto.password()))
                .companyName(dto.companyName())
                .sector(dto.sector())
                .website(dto.website())
                .build();

        Advertiser createdAdvertiser = advertiserRepository.save(advertiser);

        return AdvertiserResponseDTO.builder()
                .id(createdAdvertiser.getId())
                .email(createdAdvertiser.getEmail())
                .companyName(createdAdvertiser.getCompanyName())
                .sector(createdAdvertiser.getSector())
                .website(createdAdvertiser.getWebsite())
                .status(createdAdvertiser.getStatus())
                .createdAt(createdAdvertiser.getCreatedAt())
                .build();
    }

    public List<AdvertiserResponseDTO> getAllAdvertisers() {
        List<Advertiser> advertisers = advertiserRepository.findAll();

        return advertisers.stream()
                .map(a -> AdvertiserResponseDTO.builder()
                        .id(a.getId())
                        .email(a.getEmail())
                        .companyName(a.getCompanyName())
                        .sector(a.getSector())
                        .website(a.getWebsite())
                        .status(a.getStatus())
                        .createdAt(a.getCreatedAt())
                        .build()
                )
                .toList();
    }

    public AdvertiserResponseDTO getAdvertiserById(Long id) {
        Advertiser advertiser = advertiserRepository.findById(id)
                .orElseThrow(() -> new ResourcesNotFoundException("Advertiser not found with id: " + id));

        return AdvertiserResponseDTO.builder()
                .id(advertiser.getId())
                .email(advertiser.getEmail())
                .companyName(advertiser.getCompanyName())
                .sector(advertiser.getSector())
                .website(advertiser.getWebsite())
                .status(advertiser.getStatus())
                .createdAt(advertiser.getCreatedAt())
                .build();
    }
}