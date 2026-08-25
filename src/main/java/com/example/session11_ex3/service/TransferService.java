package com.example.session11_ex3.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class TransferService {

    private static final Logger log = LoggerFactory.getLogger(TransferService.class);

    public String processDemoTransfer() {
        log.info("Service processing transfer validation");
        log.info("Service completed transfer posting");
        return "Transfer processed";
    }
}
