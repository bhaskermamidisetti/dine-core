package com.dinecore.features

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication(
    scanBasePackages = [
        "com.dinecore.features",
        "com.dinecore.login",
        "com.dinecore.employeetracking"
    ]
)
class DineCoreFeaturesApplication

fun main(args: Array<String>) {
    runApplication<DineCoreFeaturesApplication>(*args)
}
