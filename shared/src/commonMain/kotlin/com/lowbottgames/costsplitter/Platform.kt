package com.lowbottgames.costsplitter

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
