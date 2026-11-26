package com.urlshortener.controller;

import com.urlshortener.dto.BlockedDomainRequest;
import com.urlshortener.dto.BlockedDomainResponse;
import com.urlshortener.entity.BlockedDomain;
import com.urlshortener.repository.BlockedDomainRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/blocked-domains")
public class BlockedDomainController {

    private final BlockedDomainRepository repository;

    public BlockedDomainController(BlockedDomainRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<BlockedDomainResponse> getAll() {
        return repository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BlockedDomainResponse create(@Valid @RequestBody BlockedDomainRequest request) {
        if (repository.existsByPattern(request.pattern().toLowerCase())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Pattern already exists");
        }
        BlockedDomain domain = new BlockedDomain(request.pattern(), request.reason());
        return toResponse(repository.save(domain));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        if (!repository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Blocked domain not found");
        }
        repository.deleteById(id);
    }

    private BlockedDomainResponse toResponse(BlockedDomain entity) {
        return new BlockedDomainResponse(
                entity.getId(),
                entity.getPattern(),
                entity.getReason(),
                entity.getCreatedAt()
        );
    }
}
