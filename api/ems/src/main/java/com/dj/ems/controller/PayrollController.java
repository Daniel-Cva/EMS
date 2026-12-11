package com.dj.ems.controller;

import java.security.Principal;
import java.util.List;

import com.dj.ems.dto.GeneratePayslipRequest;
import com.dj.ems.dto.PayslipResponse;
import com.dj.ems.dto.PayslipStatusRequest;
import com.dj.ems.dto.SalaryHistoryResponse;
import com.dj.ems.dto.SalaryRevisionRequest;
import com.dj.ems.dto.SalaryRevisionResponse;
import com.dj.ems.service.PayrollService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@SecurityRequirement(name = "bearerAuth")
class PayrollController {
    private final PayrollService payroll;

    PayrollController(PayrollService payroll) {
        this.payroll = payroll;
    }

    @GetMapping("/employees/{id}/salary-history")
    public SalaryHistoryResponse history(@PathVariable long id) {
        return payroll.history(id);
    }

    @PostMapping("/employees/{id}/salary-history")
    @ResponseStatus(HttpStatus.CREATED)
    public SalaryRevisionResponse revise(@PathVariable long id, @Valid @RequestBody SalaryRevisionRequest body,
                                         Principal actor, HttpServletRequest http) {
        return payroll.revise(id, body, actor.getName(), http.getRemoteAddr());
    }

    @GetMapping("/employees/{id}/payslips")
    public List<PayslipResponse> payslips(@PathVariable long id) {
        return payroll.payslips(id);
    }

    @PostMapping("/employees/{id}/payslips")
    @ResponseStatus(HttpStatus.CREATED)
    public PayslipResponse generate(@PathVariable long id, @Valid @RequestBody GeneratePayslipRequest body,
                                    Principal actor, HttpServletRequest http) {
        return payroll.generate(id, body, actor.getName(), http.getRemoteAddr());
    }

    @PatchMapping("/payslips/{id}/status")
    public PayslipResponse setStatus(@PathVariable long id, @Valid @RequestBody PayslipStatusRequest body,
                                     Principal actor, HttpServletRequest http) {
        return payroll.setStatus(id, body, actor.getName(), http.getRemoteAddr());
    }
}
