package com.integration;

import com.abstract_test_class.BaseIntegrationTestNoUpdate;
import com.dto.sale.SaleCreationDTO;
import com.dto.sale.SaleInfoDTO;
import com.model.Sale;
import com.repository.SaleRepository;
import com.service.interfaces.SaleService;

public class SaleIntegrationTest extends BaseIntegrationTestNoUpdate<
        SaleRepository,
        SaleCreationDTO,
        SaleInfoDTO,
        SaleService,
        Sale
        > {

    @Override
    protected void init() {

    }

    @Override
    protected void createDefaultEntity() {

    }

    @Override
    protected void deleteDefaultEntity(Long id) {

    }

    @Override
    protected SaleInfoDTO getInfoDTO(Long id) {

        return null;
    }
}
