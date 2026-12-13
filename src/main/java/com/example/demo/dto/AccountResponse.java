package com.example.demo.dto;

import java.math.BigDecimal;

public record AccountResponse(Long id, BigDecimal balance) {
}
