package com.dinecore

import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

data class Greeting(val message: String)

@RestController
class GreetingController {
    @GetMapping("/greet")
    fun greet() = Greeting("Hello from DineCore Spring Boot!")
}