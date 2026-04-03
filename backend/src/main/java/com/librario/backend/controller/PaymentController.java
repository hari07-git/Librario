package com.librario.backend.controller;

import com.librario.backend.dto.PaymentDtos;
import com.librario.backend.service.PaymentService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @GetMapping("/me")
    public List<PaymentDtos.PaymentResponse> myPayments() {
        return paymentService.myPayments();
    }
}

