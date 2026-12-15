package com.investlens.repository;

import com.investlens.entity.InvestmentProductEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InvestmentProductRepository extends JpaRepository<InvestmentProductEntity, String> {

    List<InvestmentProductEntity> findAllByOrderByDisplayOrderAscIdAsc();
}