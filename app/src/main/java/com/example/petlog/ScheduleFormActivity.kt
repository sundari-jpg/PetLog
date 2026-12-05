package com.example.petlog

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class ScheduleFormActivity : AppCompatActivity() {

    private lateinit var dbHelper: PetDatabaseHelper

    private lateinit var spinnerPet: Spinner
    private lateinit var spinnerType: Spinner
    private lateinit var btnDate: MaterialButton
    private lateinit var btnTime: MaterialButton
    private lateinit var etNotes: TextInputEditText
    private lateinit var btnSave: MaterialButton

    private var selectedDate = ""
    private var selectedTime = ""

    private var scheduleId = 0
    private var pets = arrayListOf<Pet>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_schedule_form)

        dbHelper = PetDatabaseHelper(this)

        spinnerPet = findViewById(R.id.spinnerSchedulePet)
        spinnerType = findViewById(R.id.spinnerScheduleType)
        btnDate = findViewById(R.id.btnScheduleDate)
        btnTime = findViewById(R.id.btnScheduleTime)
        etNotes = findViewById(R.id.etScheduleNotes)
        btnSave = findViewById(R.id.btnSaveSchedule)

        scheduleId = intent.getIntExtra("SCHEDULE_ID", 0)

        loadPets()
        loadScheduleTypes()

        btnDate.text = getString(R.string.schedule_form_initial_date)
        btnTime.text = getString(R.string.schedule_form_initial_time)

        if (scheduleId != 0) {
            loadScheduleForEdit()
        }

        // Memulihkan pilihan setelah rotasi layar
        if (savedInstanceState != null) {
            selectedDate = savedInstanceState.getString(
                "selected_date",
                selectedDate
            ) ?: ""

            selectedTime = savedInstanceState.getString(
                "selected_time",
                selectedTime
            ) ?: ""

            btnDate.text = savedInstanceState.getString(
                "date_display",
                btnDate.text.toString()
            )

            btnTime.text = savedInstanceState.getString(
                "time_display",
                btnTime.text.toString()
            )

            val petPosition = savedInstanceState.getInt(
                "pet_position",
                spinnerPet.selectedItemPosition
            )

            val typePosition = savedInstanceState.getInt(
                "type_position",
                spinnerType.selectedItemPosition
            )

            if (petPosition in 0 until spinnerPet.count) {
                spinnerPet.setSelection(petPosition)
            }

            if (typePosition in 0 until spinnerType.count) {
                spinnerType.setSelection(typePosition)
            }
        }

        btnDate.setOnClickListener {
            showDatePicker()
        }

        btnTime.setOnClickListener {
            showTimePicker()
        }

        btnSave.setOnClickListener {
            saveSchedule()
        }
    }

    // MEMUAT DATA HEWAN
    private fun loadPets() {
        pets = dbHelper.getAllPets()

        val petNames = arrayListOf(
            getString(R.string.schedule_form_select_pet)
        )

        petNames.addAll(
            pets.map { it.name }
        )

        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            petNames
        )

        adapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        spinnerPet.adapter = adapter
        spinnerPet.setSelection(0)
    }

    // MEMUAT JENIS PERAWATAN
    private fun loadScheduleTypes() {
        val types = arrayListOf(
            getString(R.string.schedule_form_select_type)
        )

        types.addAll(
            resources.getStringArray(R.array.schedule_types)
        )

        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            types
        )

        adapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        spinnerType.adapter = adapter
        spinnerType.setSelection(0)
    }

    // MEMILIH TANGGAL
    private fun showDatePicker() {
        val calendar = Calendar.getInstance()

        if (selectedDate.isNotBlank()) {
            try {
                val inputFormat = SimpleDateFormat(
                    "yyyy-MM-dd",
                    Locale.US
                )

                val date = inputFormat.parse(selectedDate)

                if (date != null) {
                    calendar.time = date
                }
            } catch (_: Exception) {
            }
        }

        DatePickerDialog(
            this,
            { _, year, month, day ->

                selectedDate = String.format(
                    Locale.US,
                    "%04d-%02d-%02d",
                    year,
                    month + 1,
                    day
                )

                btnDate.text = String.format(
                    Locale("id", "ID"),
                    "%02d-%02d-%04d",
                    day,
                    month + 1,
                    year
                )
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    // MEMILIH WAKTU
    private fun showTimePicker() {
        val calendar = Calendar.getInstance()

        TimePickerDialog(
            this,
            { _, hour, minute ->

                selectedTime = String.format(
                    Locale.US,
                    "%02d:%02d",
                    hour,
                    minute
                )

                btnTime.text = selectedTime
            },
            calendar.get(Calendar.HOUR_OF_DAY),
            calendar.get(Calendar.MINUTE),
            true
        ).show()
    }

    // MEMUAT DATA UNTUK EDIT
    private fun loadScheduleForEdit() {
        val schedule = dbHelper.getAllCareSchedules()
            .find { it.id == scheduleId }

        if (schedule == null) {
            Toast.makeText(
                this,
                getString(R.string.schedule_form_not_found),
                Toast.LENGTH_SHORT
            ).show()

            finish()
            return
        }

        val petPosition = pets.indexOfFirst {
            it.id == schedule.petId
        }

        if (petPosition >= 0) {
            spinnerPet.setSelection(petPosition + 1)
        }

        val typePosition = (1 until spinnerType.count).firstOrNull {
            spinnerType.getItemAtPosition(it).toString() == schedule.title
        }

        if (typePosition != null) {
            spinnerType.setSelection(typePosition)
        }

        selectedDate = schedule.scheduleDate
        selectedTime = schedule.scheduleTime

        btnDate.text = try {
            val inputFormat = SimpleDateFormat(
                "yyyy-MM-dd",
                Locale.US
            )

            val outputFormat = SimpleDateFormat(
                "dd-MM-yyyy",
                Locale.US
            )

            outputFormat.format(
                inputFormat.parse(selectedDate)!!
            )
        } catch (_: Exception) {
            selectedDate
        }

        btnTime.text = selectedTime
        etNotes.setText(schedule.notes)

        findViewById<TextView>(
            R.id.tvScheduleFormTitle
        ).text = getString(R.string.schedule_form_edit_title)

        btnSave.text = getString(R.string.schedule_form_update_button)
    }

    // VALIDASI DAN SIMPAN JADWAL
    private fun saveSchedule() {

        if (pets.isEmpty()) {
            Toast.makeText(
                this,
                getString(R.string.schedule_form_no_pets),
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        if (spinnerPet.selectedItemPosition == 0) {
            Toast.makeText(
                this,
                getString(R.string.schedule_form_error_pet),
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        if (spinnerType.selectedItemPosition == 0) {
            Toast.makeText(
                this,
                getString(R.string.schedule_form_error_type),
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        if (selectedDate.isBlank()) {
            Toast.makeText(
                this,
                getString(R.string.schedule_form_error_date),
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        if (selectedTime.isBlank()) {
            Toast.makeText(
                this,
                getString(R.string.schedule_form_error_time),
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val petPosition = spinnerPet.selectedItemPosition - 1

        if (petPosition !in pets.indices) {
            Toast.makeText(
                this,
                getString(R.string.schedule_form_error_invalid_pet),
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val selectedPet = pets[petPosition]
        val selectedType = spinnerType.selectedItem.toString()
        val notes = etNotes.text.toString().trim()

        val schedule = CareSchedule(
            id = scheduleId,
            petId = selectedPet.id,
            petName = selectedPet.name,
            title = selectedType,
            scheduleDate = selectedDate,
            scheduleTime = selectedTime,
            notes = notes
        )

        val savedSchedule: CareSchedule
        val success: Boolean

        if (scheduleId == 0) {
            val newId = dbHelper.insertCareSchedule(schedule)

            success = newId > 0

            savedSchedule = schedule.copy(
                id = if (success) newId.toInt() else 0
            )
        } else {
            val updatedRows = dbHelper.updateCareSchedule(schedule)

            success = updatedRows > 0
            savedSchedule = schedule
        }

        if (success) {

            // Batalkan pengingat lama hanya setelah update berhasil
            if (scheduleId != 0) {
                ReminderScheduler.cancelReminder(
                    this,
                    scheduleId
                )
            }

            // Membuat pengingat untuk jadwal terbaru
            ReminderScheduler.scheduleReminder(
                this,
                savedSchedule
            )

            val message = if (scheduleId == 0) {
                getString(R.string.schedule_form_add_success)
            } else {
                getString(R.string.schedule_form_update_success)
            }

            Toast.makeText(
                this,
                message,
                Toast.LENGTH_SHORT
            ).show()

            setResult(RESULT_OK)
            finish()

        } else {
            Toast.makeText(
                this,
                getString(R.string.schedule_form_save_error),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // MEMPERTAHANKAN DATA SAAT ROTASI
    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("selected_date", selectedDate)
        outState.putString("selected_time", selectedTime)

        outState.putString(
            "date_display",
            btnDate.text.toString()
        )

        outState.putString(
            "time_display",
            btnTime.text.toString()
        )

        outState.putInt(
            "pet_position",
            spinnerPet.selectedItemPosition
        )

        outState.putInt(
            "type_position",
            spinnerType.selectedItemPosition
        )

        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        super.onDestroy()
        dbHelper.close()
    }
}
