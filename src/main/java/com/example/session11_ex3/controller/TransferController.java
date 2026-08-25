package com.example.session11_ex3.controller;

import com.example.session11_ex3.service.TransferService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TransferController {

    private static final Logger log = LoggerFactory.getLogger(TransferController.class);

    private final TransferService transferService;

    public TransferController(TransferService transferService) {
        this.transferService = transferService;
    }

    @GetMapping("/transfers/demo")
    public String demoTransfer() {
        log.info("Controller received demo transfer request");
        String result = transferService.processDemoTransfer();
        log.info("Controller completed demo transfer request");
        return result;
    }
}
