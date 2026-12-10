package com.campus.CampusTechHub.exception;

public class WorkShopNotFoundException extends RuntimeException {

    public WorkShopNotFoundException(Long id) {
        super("No se encontró el taller con ID " + id);
    }
}