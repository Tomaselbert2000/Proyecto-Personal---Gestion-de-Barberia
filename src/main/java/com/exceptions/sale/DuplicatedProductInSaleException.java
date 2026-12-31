package com.exceptions.sale;

import com.exceptions.BusinessException;

public class DuplicatedProductInSaleException extends BusinessException {

    public DuplicatedProductInSaleException() {

        super("El detalle de la venta contiene productos duplicados; cada producto debe ingresarse una única vez.");
    }
}