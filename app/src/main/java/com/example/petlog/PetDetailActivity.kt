package com.example.petlog

import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.imageview.ShapeableImageView
import com.google.android.material.shape.RelativeCornerSize
import com.google.android.material.shape.ShapeAppearanceModel
import java.io.File

class PetDetailActivity : AppCompatActivity() {

    private lateinit var databaseHelper: PetDatabaseHelper
    private var petId = -1
    private var pet: Pet? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pet_detail)

        databaseHelper = PetDatabaseHelper(this)

        petId = intent.getIntExtra("pet_id", -1)

        if (petId == -1) {
            Toast.makeText(
                this,
                getString(R.string.pet_detail_not_found),
                Toast.LENGTH_SHORT
            ).show()

            finish()
            return
        }

        val btnEditPet = findViewById<MaterialButton>(
            R.id.btnEditPet
        )

        val btnDeletePet = findViewById<MaterialButton>(
            R.id.btnDeletePet
        )

        loadPetDetail()

        btnEditPet.setOnClickListener {
            pet?.let { selectedPet ->
                openEditForm(selectedPet)
            }
        }

        btnDeletePet.setOnClickListener {
            showDeleteConfirmation()
        }
    }

    // MEMUAT DETAIL HEWAN

    private fun loadPetDetail() {
        val allPets = databaseHelper.getAllPets()
        pet = allPets.find { it.id == petId }

        val selectedPet = pet

        if (selectedPet == null) {
            Toast.makeText(
                this,
                getString(R.string.pet_detail_not_found),
                Toast.LENGTH_SHORT
            ).show()

            finish()
            return
        }

        findViewById<TextView>(R.id.tvDetailName).text =
            selectedPet.name

        findViewById<TextView>(R.id.tvDetailType).text =
            selectedPet.type

        findViewById<TextView>(R.id.tvDetailBreed).text =
            if (selectedPet.breed.isBlank()) {
                getString(R.string.pet_detail_not_filled)
            } else {
                selectedPet.breed
            }

        findViewById<TextView>(R.id.tvDetailAge).text =
            getString(
                R.string.pet_detail_age_format,
                selectedPet.age,
                selectedPet.ageUnit
            )

        findViewById<TextView>(R.id.tvDetailGender).text =
            if (selectedPet.gender.isBlank()) {
                getString(R.string.pet_detail_not_filled)
            } else {
                selectedPet.gender
            }

        findViewById<TextView>(R.id.tvDetailNotes).text =
            if (selectedPet.notes.isBlank()) {
                getString(R.string.pet_detail_no_notes)
            } else {
                selectedPet.notes
            }

        loadPetPhoto(selectedPet.photoPath)
    }

    // MEMUAT FOTO HEWAN

    private fun loadPetPhoto(photoPath: String) {
        val photoImage = findViewById<ShapeableImageView>(
            R.id.ivDetailPetPhoto
        )

        val placeholder = findViewById<TextView>(
            R.id.tvDetailPhotoPlaceholder
        )

        photoImage.shapeAppearanceModel =
            ShapeAppearanceModel.builder()
                .setAllCornerSizes(RelativeCornerSize(0.5f))
                .build()

        photoImage.setImageBitmap(null)

        if (photoPath.isBlank()) {
            showPhotoPlaceholder(photoImage, placeholder)
            return
        }

        val photoFile = File(photoPath)

        if (!photoFile.exists()) {
            showPhotoPlaceholder(photoImage, placeholder)
            return
        }

        try {
            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }

            BitmapFactory.decodeFile(photoPath, options)

            var sampleSize = 1
            val maxSize = 900

            while (
                options.outWidth / sampleSize > maxSize ||
                options.outHeight / sampleSize > maxSize
            ) {
                sampleSize *= 2
            }

            val bitmapOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
            }

            val bitmap = BitmapFactory.decodeFile(
                photoPath,
                bitmapOptions
            )

            if (bitmap != null) {
                photoImage.setImageBitmap(bitmap)
                photoImage.visibility = View.VISIBLE
                placeholder.visibility = View.GONE
            } else {
                showPhotoPlaceholder(photoImage, placeholder)
            }

        } catch (e: Exception) {
            showPhotoPlaceholder(photoImage, placeholder)
        }
    }

    private fun showPhotoPlaceholder(
        photoImage: ShapeableImageView,
        placeholder: TextView
    ) {
        photoImage.setImageDrawable(null)
        photoImage.visibility = View.GONE
        placeholder.visibility = View.VISIBLE
    }

    // EDIT DATA HEWAN

    private fun openEditForm(selectedPet: Pet) {
        val intent = Intent(
            this,
            PetFormActivity::class.java
        ).apply {
            putExtra("pet_id", selectedPet.id)
            putExtra("pet_name", selectedPet.name)
            putExtra("pet_type", selectedPet.type)
            putExtra("pet_breed", selectedPet.breed)
            putExtra("pet_age", selectedPet.age)
            putExtra("pet_age_unit", selectedPet.ageUnit)
            putExtra("pet_gender", selectedPet.gender)
            putExtra("pet_notes", selectedPet.notes)
            putExtra("pet_photo_path", selectedPet.photoPath)
        }

        startActivityForResult(intent, 100)
    }

    // KONFIRMASI HAPUS HEWAN

    private fun showDeleteConfirmation() {
        val selectedPet = pet ?: return

        AlertDialog.Builder(this)
            .setTitle(getString(R.string.pet_detail_delete_title))
            .setMessage(
                getString(
                    R.string.pet_detail_delete_message,
                    selectedPet.name
                )
            )
            .setPositiveButton(
                getString(R.string.pet_detail_delete_button)
            ) { _, _ ->

                val result = databaseHelper.deletePet(
                    selectedPet.id
                )

                if (result > 0) {
                    deletePetPhoto(selectedPet.photoPath)

                    Toast.makeText(
                        this,
                        getString(R.string.pet_detail_delete_success),
                        Toast.LENGTH_SHORT
                    ).show()

                    finish()

                } else {
                    Toast.makeText(
                        this,
                        getString(R.string.pet_detail_delete_error),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            .setNegativeButton(
                getString(R.string.pet_detail_cancel_button),
                null
            )
            .show()
    }

    // MENGHAPUS FILE FOTO

    private fun deletePetPhoto(photoPath: String) {
        if (photoPath.isBlank()) return

        try {
            val photoFile = File(photoPath)
            val photoDirectory = File(
                filesDir,
                "pet_photos"
            )

            if (
                photoFile.exists() &&
                photoFile.canonicalFile.parentFile ==
                photoDirectory.canonicalFile
            ) {
                photoFile.delete()
            }

        } catch (e: Exception) {
            // Kegagalan menghapus foto tidak mengganggu data hewan.
        }
    }

    // MEMPERBARUI DETAIL SETELAH EDIT

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(
            requestCode,
            resultCode,
            data
        )

        if (
            requestCode == 100 &&
            resultCode == RESULT_OK
        ) {
            loadPetDetail()
        }
    }

    // MENUTUP DATABASE

    override fun onDestroy() {
        super.onDestroy()
        databaseHelper.close()
    }
}
