package com.example.petlog

data class HealthRecord(
    val id: Int = 0,
    val petId: Int,
    val petName: String = "",
    val recordType: String,
    val recordDate: String,
    val vetName: String = "",
    val notes: String = ""
)
