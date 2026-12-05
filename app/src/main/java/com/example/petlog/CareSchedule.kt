package com.example.petlog

data class CareSchedule(
    val id: Int = 0,
    val petId: Int,
    val petName: String = "",
    val title: String,
    val scheduleDate: String,
    val scheduleTime: String,
    val notes: String = ""
)
