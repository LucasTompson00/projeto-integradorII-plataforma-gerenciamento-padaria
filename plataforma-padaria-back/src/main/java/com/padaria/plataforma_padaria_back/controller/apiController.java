package com.padaria.plataforma_padaria_back.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class apiController {
    @GetMapping public String hello() { return "API da Panificadora Gava funcionando."; }
}
