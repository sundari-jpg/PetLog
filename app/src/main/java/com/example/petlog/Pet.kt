package com.example.petlog

data class Pet(
    val id: Int = 0,
    val name: String,
    val type: String,
    val breed: String,
    val age: Int,
    val ageUnit: String = "Tahun",
    val gender: String,
    val notes: String = "",
    val photoPath: String = ""
)
