package com.dazzledepot.auth_service.repository;

import com.dazzledepot.auth_service.model.ResetToken;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface ResetTokenRepository extends MongoRepository<ResetToken, String> {
    ResetToken findByToken(String token);
}
