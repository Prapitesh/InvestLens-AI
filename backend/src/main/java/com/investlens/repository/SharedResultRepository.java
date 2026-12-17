package com.investlens.repository;

import com.investlens.entity.SharedResult;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SharedResultRepository extends JpaRepository<SharedResult, String> {
}