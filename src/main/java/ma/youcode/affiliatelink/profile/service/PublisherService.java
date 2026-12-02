package ma.youcode.affiliatelink.profile.service;

import lombok.AllArgsConstructor;
import ma.youcode.affiliatelink.common.exceptions.EmailAlreadyExistsException;
import ma.youcode.affiliatelink.common.exceptions.ResourcesNotFoundException;
import ma.youcode.affiliatelink.profile.dto.request.CreatePublisherRequestDTO;
import ma.youcode.affiliatelink.profile.dto.response.PublisherResponseDTO;
import ma.youcode.affiliatelink.profile.entities.Publisher;
import ma.youcode.affiliatelink.profile.repository.PublisherRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@AllArgsConstructor
public class PublisherService {
    private final PasswordEncoder passwordEncoder;
    private final PublisherRepository publisherRepository;

    @Transactional
    public PublisherResponseDTO createPublisher(CreatePublisherRequestDTO dto) {
        if (publisherRepository.existsByEmail(dto.email())) {
            throw new EmailAlreadyExistsException("Email already existe.");
        }

        Publisher publisher = Publisher.builder()
                .email(dto.email())
                .passwordHash(passwordEncoder.encode(dto.password()))
                .firstName(dto.firstName())
                .lastName(dto.lastName())
                .niche(dto.niche())
                .bio(dto.bio())
                .country(dto.country())
                .build();

        Publisher createdPublisher = publisherRepository.save(publisher);

        return PublisherResponseDTO.builder()
                .id(createdPublisher.getId())
                .email(createdPublisher.getEmail())
                .firstName(createdPublisher.getFirstName())
                .lastName(createdPublisher.getLastName())
                .niche(createdPublisher.getNiche())
                .bio(createdPublisher.getBio())
                .country(createdPublisher.getCountry())
                .status(createdPublisher.getStatus())
                .createdAt(createdPublisher.getCreatedAt())
                .build();
    }

    public List<PublisherResponseDTO> getAllPublisher() {
        List<Publisher> publishers = publisherRepository.findAll();

        List<PublisherResponseDTO> allPublisher = publishers.stream()
                .map(p -> PublisherResponseDTO.builder()
                        .id(p.getId())
                        .email(p.getEmail())
                        .firstName(p.getFirstName())
                        .lastName(p.getLastName())
                        .niche(p.getNiche())
                        .bio(p.getBio())
                        .country(p.getCountry())
                        .status(p.getStatus())
                        .createdAt(p.getCreatedAt())
                        .build()
                )
                .toList();

        return allPublisher;
    }

    public PublisherResponseDTO getPublisherById(Long id) {
        Publisher publisher = publisherRepository.findById(id)
                .orElseThrow(() -> new ResourcesNotFoundException("Publisher not found with id: " + id));

        return PublisherResponseDTO.builder()
                .id(publisher.getId())
                .email(publisher.getEmail())
                .firstName(publisher.getFirstName())
                .lastName(publisher.getLastName())
                .niche(publisher.getNiche())
                .bio(publisher.getBio())
                .country(publisher.getCountry())
                .status(publisher.getStatus())
                .createdAt(publisher.getCreatedAt())
                .build();

    }
}