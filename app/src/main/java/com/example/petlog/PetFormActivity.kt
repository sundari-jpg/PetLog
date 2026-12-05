package com.example.petlog

import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.imageview.ShapeableImageView
import com.google.android.material.shape.RelativeCornerSize
import com.google.android.material.shape.ShapeAppearanceModel
import java.io.File
import java.util.UUID

class PetFormActivity : AppCompatActivity() {

    private lateinit var databaseHelper: PetDatabaseHelper

    private lateinit var etPetName: EditText
    private lateinit var etPetType: EditText
    private lateinit var etPetBreed: EditText
    private lateinit var etPetAge: EditText
    private lateinit var spPetAgeUnit: Spinner
    private lateinit var etPetGender: EditText
    private lateinit var etPetNotes: EditText

    private lateinit var ivPetPhotoPreview: ShapeableImageView
    private lateinit var layoutPetPhotoPlaceholder: LinearLayout
    private lateinit var btnChoosePetPhoto: MaterialButton

    private var petId = -1

    private var selectedPhotoPath = ""
    private var originalPhotoPath = ""

    private lateinit var ageUnits: Array<String>

    // Membuka galeri menggunakan Android Photo Picker
    private val photoPickerLauncher =
        registerForActivityResult(
            ActivityResultContracts.GetContent()
        ) { uri: Uri? ->
            uri?.let {
                saveSelectedPhoto(it)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pet_form)

        databaseHelper = PetDatabaseHelper(this)

        // Menghubungkan input
        etPetName = findViewById(R.id.etPetName)
        etPetType = findViewById(R.id.etPetType)
        etPetBreed = findViewById(R.id.etPetBreed)
        etPetAge = findViewById(R.id.etPetAge)
        spPetAgeUnit = findViewById(R.id.spPetAgeUnit)
        etPetGender = findViewById(R.id.etPetGender)
        etPetNotes = findViewById(R.id.etPetNotes)

        // Menghubungkan komponen foto
        ivPetPhotoPreview = findViewById(R.id.ivPetPhotoPreview)

        // Membuat preview foto berbentuk lingkaran
        ivPetPhotoPreview.shapeAppearanceModel =
            ShapeAppearanceModel.builder()
                .setAllCornerSizes(RelativeCornerSize(0.5f))
                .build()

        layoutPetPhotoPlaceholder = findViewById(
            R.id.layoutPetPhotoPlaceholder
        )

        btnChoosePetPhoto = findViewById(
            R.id.btnChoosePetPhoto
        )

        val tvTitle = findViewById<TextView>(
            R.id.tvPetFormTitle
        )

        val btnSave = findViewById<Button>(
            R.id.btnSavePet
        )

        // Adapter umur dari strings.xml
        ageUnits = resources.getStringArray(
            R.array.pet_age_units
        )

        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            ageUnits
        )

        adapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        spPetAgeUnit.adapter = adapter

        // ID hewan untuk proses edit
        petId = intent.getIntExtra("pet_id", -1)

        // Memulihkan lokasi foto setelah rotasi
        originalPhotoPath = intent.getStringExtra(
            "pet_photo_path"
        ) ?: ""

        selectedPhotoPath = savedInstanceState?.getString(
            "selected_photo_path"
        ) ?: originalPhotoPath

        if (petId != -1) {
            tvTitle.text = getString(R.string.pet_form_edit_title)
            btnSave.text = getString(R.string.pet_form_update_button)

            loadPetData()
        }

        // Menampilkan foto yang sudah ada
        if (selectedPhotoPath.isNotBlank()) {
            displayPetPhoto(selectedPhotoPath)
        }

        // Tombol pilih foto
        btnChoosePetPhoto.setOnClickListener {
            photoPickerLauncher.launch("image/*")
        }

        // Tombol simpan
        btnSave.setOnClickListener {
            savePet()
        }
    }

    // ==========================================
    // MEMILIH FOTO
    // ==========================================

    private fun saveSelectedPhoto(uri: Uri) {

        val newPath = copyPhotoToInternalStorage(uri)

        if (newPath == null) {
            Toast.makeText(
                this,
                getString(R.string.pet_form_photo_error),
                Toast.LENGTH_LONG
            ).show()

            return
        }

        // Menghapus foto sementara sebelumnya jika ada
        if (
            selectedPhotoPath.isNotBlank() &&
            selectedPhotoPath != originalPhotoPath
        ) {
            deletePetPhoto(selectedPhotoPath)
        }

        selectedPhotoPath = newPath

        displayPetPhoto(selectedPhotoPath)

        Toast.makeText(
            this,
            getString(R.string.pet_form_photo_success),
            Toast.LENGTH_SHORT
        ).show()
    }

    // Menyalin foto dari galeri ke penyimpanan internal
    private fun copyPhotoToInternalStorage(
        uri: Uri
    ): String? {

        val photoDirectory = File(
            filesDir,
            "pet_photos"
        )

        if (
            !photoDirectory.exists() &&
            !photoDirectory.mkdirs()
        ) {
            return null
        }

        val photoFile = File(
            photoDirectory,
            "pet_${UUID.randomUUID()}.img"
        )

        return try {

            val inputStream = contentResolver.openInputStream(uri)
                ?: return null

            inputStream.use { input ->
                photoFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }

            photoFile.absolutePath

        } catch (e: Exception) {

            photoFile.delete()

            null
        }
    }

    // ==========================================
    // PREVIEW FOTO
    // ==========================================

    private fun displayPetPhoto(path: String) {

        val photoFile = File(path)

        if (!photoFile.exists()) {
            showPhotoPlaceholder()
            return
        }

        try {

            // Membaca ukuran asli foto terlebih dahulu
            val bounds = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }

            BitmapFactory.decodeFile(
                path,
                bounds
            )

            // Mengurangi ukuran bitmap agar tidak boros memori
            var sampleSize = 1

            while (
                bounds.outWidth / sampleSize > 700 ||
                bounds.outHeight / sampleSize > 700
            ) {
                sampleSize *= 2
            }

            val options = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
            }

            val bitmap = BitmapFactory.decodeFile(
                path,
                options
            )

            if (bitmap != null) {

                ivPetPhotoPreview.setImageBitmap(bitmap)
                ivPetPhotoPreview.visibility = View.VISIBLE

                layoutPetPhotoPlaceholder.visibility =
                    View.GONE

            } else {
                showPhotoPlaceholder()
            }

        } catch (e: Exception) {
            showPhotoPlaceholder()
        }
    }

    private fun showPhotoPlaceholder() {

        ivPetPhotoPreview.setImageDrawable(null)

        ivPetPhotoPreview.visibility =
            View.GONE

        layoutPetPhotoPlaceholder.visibility =
            View.VISIBLE
    }

    private fun deletePetPhoto(path: String) {

        if (path.isBlank()) return

        val photoDirectory = File(
            filesDir,
            "pet_photos"
        ).canonicalFile

        val photoFile = File(path).canonicalFile

        if (
            photoFile.path.startsWith(
                photoDirectory.path + File.separator
            )
        ) {
            photoFile.delete()
        }
    }

    // ==========================================
    // MEMUAT DATA HEWAN UNTUK EDIT
    // ==========================================

    private fun loadPetData() {

        val petName = intent.getStringExtra("pet_name") ?: ""
        val petType = intent.getStringExtra("pet_type") ?: ""
        val petBreed = intent.getStringExtra("pet_breed") ?: ""
        val petAge = intent.getIntExtra("pet_age", 0)

        val petAgeUnit = intent.getStringExtra(
            "pet_age_unit"
        ) ?: getString(R.string.pet_age_year)

        val petGender = intent.getStringExtra(
            "pet_gender"
        ) ?: ""

        val petNotes = intent.getStringExtra(
            "pet_notes"
        ) ?: ""

        etPetName.setText(petName)
        etPetType.setText(petType)
        etPetBreed.setText(petBreed)
        etPetAge.setText(petAge.toString())
        etPetGender.setText(petGender)
        etPetNotes.setText(petNotes)

        val unitPosition = ageUnits.indexOf(petAgeUnit)

        spPetAgeUnit.setSelection(
            if (unitPosition >= 0) unitPosition else 1
        )
    }

    // ==========================================
    // SIMPAN DATA HEWAN
    // ==========================================

    private fun savePet() {

        val name = etPetName.text.toString().trim()
        val type = etPetType.text.toString().trim()
        val breed = etPetBreed.text.toString().trim()
        val ageText = etPetAge.text.toString().trim()

        val ageUnit = spPetAgeUnit.selectedItem.toString()

        val gender = etPetGender.text.toString().trim()
        val notes = etPetNotes.text.toString().trim()

        if (name.isEmpty()) {
            etPetName.error = getString(R.string.pet_error_name)
            etPetName.requestFocus()
            return
        }

        if (type.isEmpty()) {
            etPetType.error = getString(R.string.pet_error_type)
            etPetType.requestFocus()
            return
        }

        if (breed.isEmpty()) {
            etPetBreed.error = getString(R.string.pet_error_breed)
            etPetBreed.requestFocus()
            return
        }

        if (ageText.isEmpty()) {
            etPetAge.error = getString(R.string.pet_error_age)
            etPetAge.requestFocus()
            return
        }

        val age = ageText.toIntOrNull()

        if (age == null || age <= 0) {
            etPetAge.error = getString(R.string.pet_error_age_invalid)
            etPetAge.requestFocus()
            return
        }

        if (
            ageUnit == getString(R.string.pet_age_month) &&
            age > 11
        ) {
            etPetAge.error =
                getString(R.string.pet_error_age_month_limit)

            etPetAge.requestFocus()
            return
        }

        if (gender.isEmpty()) {
            etPetGender.error = getString(R.string.pet_error_gender)
            etPetGender.requestFocus()
            return
        }

        val pet = Pet(
            id = if (petId == -1) 0 else petId,
            name = name,
            type = type,
            breed = breed,
            age = age,
            ageUnit = ageUnit,
            gender = gender,
            notes = notes,
            photoPath = selectedPhotoPath
        )

        if (petId == -1) {

            // Tambah hewan baru
            val result = databaseHelper.insertPet(pet)

            if (result != -1L) {

                Toast.makeText(
                    this,
                    getString(R.string.pet_form_add_success),
                    Toast.LENGTH_SHORT
                ).show()

                finish()

            } else {

                Toast.makeText(
                    this,
                    getString(R.string.pet_form_add_error),
                    Toast.LENGTH_SHORT
                ).show()
            }

        } else {

            // Perbarui hewan
            val result = databaseHelper.updatePet(pet)

            if (result > 0) {

                // Hapus foto lama hanya setelah update berhasil
                if (
                    originalPhotoPath.isNotBlank() &&
                    originalPhotoPath != selectedPhotoPath
                ) {
                    deletePetPhoto(originalPhotoPath)
                }

                Toast.makeText(
                    this,
                    getString(R.string.pet_form_update_success),
                    Toast.LENGTH_SHORT
                ).show()

                finish()

            } else {

                Toast.makeText(
                    this,
                    getString(R.string.pet_form_update_error),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {

        outState.putString(
            "selected_photo_path",
            selectedPhotoPath
        )

        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        super.onDestroy()

        if (::databaseHelper.isInitialized) {
            databaseHelper.close()
        }
    }
}
