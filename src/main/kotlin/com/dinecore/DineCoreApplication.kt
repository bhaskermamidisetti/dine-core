package com.dinecore

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
class DineCoreApplication

fun main(args: Array<String>) {
    runApplication<DineCoreApplication>(*args)
}