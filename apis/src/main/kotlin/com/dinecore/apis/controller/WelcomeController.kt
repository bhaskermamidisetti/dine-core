package com.dinecore.apis.controller

import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

data class Welcome(val message: String, val version: String = "0.1.0")

@RestController
class WelcomeController {

    @GetMapping("/greet")
    fun greet(): Welcome {
        return Welcome(message = "Welcome to DineCore APIs!", version = "0.1.0")
    }

    @GetMapping("/health")
    fun health() = mapOf("status" to "UP")
}

