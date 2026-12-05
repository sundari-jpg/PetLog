package com.example.petlog

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.imageview.ShapeableImageView
import com.google.android.material.shape.CornerFamily
import com.google.android.material.shape.RelativeCornerSize
import com.google.android.material.shape.ShapeAppearanceModel
import com.google.firebase.auth.FirebaseAuth
import java.io.File

class ProfileActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    private lateinit var tvProfileName: TextView
    private lateinit var tvProfileEmail: TextView
    private lateinit var tvProfileDetailName: TextView
    private lateinit var tvProfileDetailEmail: TextView

    private lateinit var ivProfilePhoto: ShapeableImageView
    private lateinit var tvAddProfilePhoto: TextView
    private lateinit var btnChooseProfilePhoto: MaterialButton
    private lateinit var btnLogout: MaterialButton

    private lateinit var profilePreferences:
        android.content.SharedPreferences

    private lateinit var photoPreferenceKey: String

    private var currentUserUid: String = ""

    private val profilePhotoPicker =
        registerForActivityResult(
            ActivityResultContracts.GetContent()
        ) { uri ->
            uri?.let {
                saveProfilePhoto(it)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        auth = FirebaseAuth.getInstance()

        val user = auth.currentUser

        if (user == null) {
            openLogin()
            return
        }

        currentUserUid = user.uid

        // SharedPreferences untuk setiap akun Firebase
        profilePreferences = getSharedPreferences(
            "profile_preferences",
            MODE_PRIVATE
        )

        photoPreferenceKey = "profile_photo_$currentUserUid"

        // Menghubungkan komponen tampilan
        tvProfileName = findViewById(R.id.tvProfileName)
        tvProfileEmail = findViewById(R.id.tvProfileEmail)
        tvProfileDetailName = findViewById(R.id.tvProfileDetailName)
        tvProfileDetailEmail = findViewById(R.id.tvProfileDetailEmail)

        ivProfilePhoto = findViewById(R.id.ivProfilePhoto)

        ivProfilePhoto.shapeAppearanceModel =
            ShapeAppearanceModel.builder()
                .setAllCorners(CornerFamily.ROUNDED, 0f)
                .setAllCornerSizes(RelativeCornerSize(0.5f))
                .build()

        tvAddProfilePhoto = findViewById(R.id.tvAddProfilePhoto)
        btnChooseProfilePhoto = findViewById(R.id.btnChooseProfilePhoto)
        btnLogout = findViewById(R.id.btnLogout)

        val btnBack = findViewById<TextView>(R.id.btnProfileBack)

        // Mengambil nama dan email Firebase
        val name = user.displayName?.takeIf {
            it.isNotBlank()
        } ?: getString(R.string.profile_default_name)

        val email = user.email
            ?: getString(R.string.profile_value_placeholder)

        tvProfileName.text = name
        tvProfileEmail.text = email

        tvProfileDetailName.text = name
        tvProfileDetailEmail.text = email

        // Memuat foto profil yang pernah disimpan
        loadProfilePhoto()

        // Tombol memilih foto
        btnChooseProfilePhoto.setOnClickListener {
            openPhotoPicker()
        }

        // Tulisan Add Profil juga dapat ditekan
        tvAddProfilePhoto.setOnClickListener {
            openPhotoPicker()
        }

        // Tombol kembali
        btnBack.setOnClickListener {
            finish()
        }

        // Tombol logout
        btnLogout.setOnClickListener {
            showLogoutConfirmation()
        }
    }

    private fun openPhotoPicker() {
        profilePhotoPicker.launch("image/*")
    }

    private fun saveProfilePhoto(uri: Uri) {
        var newPhotoFile: File? = null

        try {
            val photoDirectory = File(
                filesDir,
                "profile_photos"
            )

            if (!photoDirectory.exists()) {
                photoDirectory.mkdirs()
            }

            newPhotoFile = File(
                photoDirectory,
                "profile_${currentUserUid}_${System.currentTimeMillis()}.img"
            )

            val inputStream = contentResolver.openInputStream(uri)
                ?: throw Exception(
                    getString(R.string.profile_photo_open_error)
                )

            inputStream.use { input ->
                newPhotoFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }

            val oldPhotoPath = profilePreferences
                .getString(photoPreferenceKey, "")
                .orEmpty()

            // Simpan lokasi foto berdasarkan UID akun
            profilePreferences.edit()
                .putString(
                    photoPreferenceKey,
                    newPhotoFile.absolutePath
                )
                .apply()

            // Tampilkan foto baru
            displayProfilePhoto(newPhotoFile.absolutePath)

            // Hapus foto lama setelah foto baru tersimpan
            if (oldPhotoPath.isNotBlank()) {
                deleteStoredPhoto(oldPhotoPath)
            }

            Toast.makeText(
                this,
                R.string.profile_photo_success,
                Toast.LENGTH_SHORT
            ).show()

        } catch (e: Exception) {
            newPhotoFile?.let {
                if (it.exists()) {
                    it.delete()
                }
            }

            Toast.makeText(
                this,
                R.string.profile_photo_error,
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun loadProfilePhoto() {
        val photoPath = profilePreferences
            .getString(photoPreferenceKey, "")
            .orEmpty()

        if (photoPath.isBlank()) {
            showProfilePlaceholder()
            return
        }

        val photoFile = File(photoPath)

        if (!photoFile.exists()) {
            showProfilePlaceholder()
            return
        }

        displayProfilePhoto(photoPath)
    }

    private fun displayProfilePhoto(photoPath: String) {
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
                ivProfilePhoto.setImageBitmap(bitmap)
                ivProfilePhoto.visibility = View.VISIBLE
                tvAddProfilePhoto.visibility = View.GONE
            } else {
                showProfilePlaceholder()
            }

        } catch (e: Exception) {
            showProfilePlaceholder()
        }
    }

    private fun showProfilePlaceholder() {
        ivProfilePhoto.setImageBitmap(null)
        ivProfilePhoto.visibility = View.GONE
        tvAddProfilePhoto.visibility = View.VISIBLE
    }

    private fun deleteStoredPhoto(photoPath: String) {
        try {
            val photoFile = File(photoPath)
            val photoDirectory = File(
                filesDir,
                "profile_photos"
            )

            if (
                photoFile.exists() &&
                photoFile.canonicalFile.parentFile ==
                photoDirectory.canonicalFile
            ) {
                photoFile.delete()
            }
        } catch (e: Exception) {
            // Kegagalan menghapus foto lama tidak mengganggu profil.
        }
    }

    private fun showLogoutConfirmation() {
        AlertDialog.Builder(this)
            .setTitle(R.string.profile_logout_title)
            .setMessage(R.string.profile_logout_message)
            .setNegativeButton(R.string.profile_cancel) { dialog, _ ->
                dialog.dismiss()
            }
            .setPositiveButton(R.string.profile_logout_confirm) { _, _ ->
                logoutUser()
            }
            .show()
    }

    private fun logoutUser() {
        // Foto profil tetap disimpan untuk akun ini.
        auth.signOut()

        Toast.makeText(
            this,
            R.string.profile_logout_success,
            Toast.LENGTH_SHORT
        ).show()

        openLogin()
    }

    private fun openLogin() {
        val intent = Intent(
            this,
            LoginActivity::class.java
        ).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        startActivity(intent)
        finish()
    }
}
