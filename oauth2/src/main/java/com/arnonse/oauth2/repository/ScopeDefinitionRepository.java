package com.arnonse.oauth2.repository;

import com.arnonse.oauth2.entity.ScopeDefinition;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScopeDefinitionRepository extends JpaRepository<ScopeDefinition, String> {
}
