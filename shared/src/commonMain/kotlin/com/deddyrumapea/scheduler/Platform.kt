package com.deddyrumapea.scheduler

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform