package com.example.taper.service;
import com.example.taper.model.entity.JobSource;
import com.example.taper.model.record.JobSourceDTO;
import com.example.taper.repository.JobSourceRepository;
import org.springframework.stereotype.Service;

@Service
public class JobSourceService {
    private final JobSourceRepository repository;

    public JobSourceService(JobSourceRepository repository) {
        this.repository = repository;
    }

//    public JobSourceDTO.create createJobSource(JobSourceDTO.create command) {
//        // 1. Map DTO to Entity
//        JobSource entity = new JobSource();
//        entity.setName(command.name());
//        entity.setUrl(command.url());
//
//        // 2. Perform business logic / saving
//        JobSource saved = repository.save(entity);
//
//        // 3. Map Entity to Response DTO
//        return new JobSourceResponse(saved.getId(), saved.getName(), saved.getUrl());
//    }
}
