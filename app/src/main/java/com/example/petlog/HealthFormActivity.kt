package com.example.petlog

import android.app.DatePickerDialog
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class HealthFormActivity : AppCompatActivity() {

    private lateinit var dbHelper: PetDatabaseHelper

    private lateinit var spinnerPet: Spinner
    private lateinit var spinnerType: Spinner
    private lateinit var btnDate: Button
    private lateinit var etVet: EditText
    private lateinit var etNotes: EditText
    private lateinit var btnSave: Button
    private lateinit var tvTitle: TextView

    private var pets = arrayListOf<Pet>()
    private var selectedDate = ""
    private var healthId = 0

    private val dateFormat =
        SimpleDateFormat("dd-MM-yyyy", Locale.getDefault())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_health_form)

        dbHelper = PetDatabaseHelper(this)

        // Menghubungkan komponen
        spinnerPet = findViewById(R.id.spinnerHealthPet)
        spinnerType = findViewById(R.id.spinnerHealthType)
        btnDate = findViewById(R.id.btnHealthDate)
        etVet = findViewById(R.id.etHealthVet)
        etNotes = findViewById(R.id.etHealthNotes)
        btnSave = findViewById(R.id.btnSaveHealth)
        tvTitle = findViewById(R.id.tvHealthFormTitle)

        // Menyiapkan pilihan hewan dan jenis catatan
        loadPets()
        setupHealthTypes()

        // Tombol tanggal
        btnDate.text = getString(R.string.health_form_date_button)

        btnDate.setOnClickListener {
            showDatePicker()
        }

        // Identifikasi mode tambah atau edit
        healthId = intent.getIntExtra("health_id", 0)

        if (healthId != 0) {
            loadHealthRecord()
        }

        // Tombol simpan
        btnSave.setOnClickListener {
            saveHealthRecord()
        }
    }

    // ==========================================
    // MEMUAT DATA HEWAN
    // ==========================================

    private fun loadPets() {

        pets = dbHelper.getAllPets()

        if (pets.isEmpty()) {
            Toast.makeText(
                this,
                getString(R.string.health_form_no_pets),
                Toast.LENGTH_LONG
            ).show()

            finish()
            return
        }

        val petNames = arrayListOf(
            getString(R.string.health_form_select_pet)
        )

        petNames.addAll(
            pets.map {
                "${it.name} (${it.type})"
            }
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

    // ==========================================
    // JENIS CATATAN KESEHATAN
    // ==========================================

    private fun setupHealthTypes() {

        val typeNames = arrayListOf(
            getString(R.string.health_form_select_type)
        )

        typeNames.addAll(
            resources.getStringArray(R.array.health_types)
        )

        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            typeNames
        )

        adapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        spinnerType.adapter = adapter
        spinnerType.setSelection(0)
    }

    // ==========================================
    // MEMILIH TANGGAL
    // ==========================================

    private fun showDatePicker() {

        val calendar = Calendar.getInstance()

        if (selectedDate.isNotBlank()) {
            try {
                val date = dateFormat.parse(selectedDate)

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
                    Locale.getDefault(),
                    "%02d-%02d-%04d",
                    day,
                    month + 1,
                    year
                )

                btnDate.text = selectedDate
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    // ==========================================
    // MEMUAT DATA UNTUK EDIT
    // ==========================================

    private fun loadHealthRecord() {

        val record = dbHelper.getAllHealthRecords()
            .find { it.id == healthId }

        if (record == null) {

            Toast.makeText(
                this,
                getString(R.string.health_form_record_not_found),
                Toast.LENGTH_SHORT
            ).show()

            finish()
            return
        }

        tvTitle.text = getString(R.string.health_form_edit_title)
        btnSave.text = getString(R.string.health_form_update_button)

        // Memilih hewan sebelumnya
        val petPosition = pets.indexOfFirst {
            it.id == record.petId
        }

        if (petPosition >= 0) {
            spinnerPet.setSelection(petPosition + 1)
        }

        // Memilih jenis catatan sebelumnya
        val typePosition = resources
            .getStringArray(R.array.health_types)
            .indexOf(record.recordType)

        if (typePosition >= 0) {
            spinnerType.setSelection(typePosition + 1)
        }

        // Memuat tanggal sebelumnya
        selectedDate = record.recordDate
        btnDate.text = selectedDate

        etVet.setText(record.vetName)
        etNotes.setText(record.notes)
    }

    // ==========================================
    // MENYIMPAN CATATAN KESEHATAN
    // ==========================================

    private fun saveHealthRecord() {

        // Validasi pilihan hewan
        if (spinnerPet.selectedItemPosition == 0) {

            Toast.makeText(
                this,
                getString(R.string.health_form_error_pet),
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        // Validasi jenis catatan
        if (spinnerType.selectedItemPosition == 0) {

            Toast.makeText(
                this,
                getString(R.string.health_form_error_type),
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        // Validasi tanggal
        if (selectedDate.isBlank()) {

            Toast.makeText(
                this,
                getString(R.string.health_form_error_date),
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        val petPosition = spinnerPet.selectedItemPosition - 1

        if (petPosition !in pets.indices) {
            Toast.makeText(
                this,
                getString(R.string.health_form_error_invalid_pet),
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        val selectedPet = pets[petPosition]
        val selectedType = spinnerType.selectedItem.toString()

        val record = HealthRecord(
            id = healthId,
            petId = selectedPet.id,
            petName = selectedPet.name,
            recordType = selectedType,
            recordDate = selectedDate,
            vetName = etVet.text.toString().trim(),
            notes = etNotes.text.toString().trim()
        )

        // Proses tambah atau edit
        val result = if (healthId == 0) {
            dbHelper.insertHealthRecord(record)
        } else {
            dbHelper.updateHealthRecord(record).toLong()
        }

        if (result > 0) {

            Toast.makeText(
                this,
                if (healthId == 0) {
                    getString(R.string.health_form_add_success)
                } else {
                    getString(R.string.health_form_update_success)
                },
                Toast.LENGTH_SHORT
            ).show()

            setResult(RESULT_OK)
            finish()

        } else {

            Toast.makeText(
                this,
                getString(R.string.health_form_save_error),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        dbHelper.close()
    }
}
