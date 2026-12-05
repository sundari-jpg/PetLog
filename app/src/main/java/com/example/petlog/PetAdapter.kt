package com.example.petlog

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import java.io.File

class PetAdapter(
    private val pets: ArrayList<Pet>,
    private val onItemClick: (Pet) -> Unit,
    private val onItemLongClick: (Pet) -> Unit
) : RecyclerView.Adapter<PetAdapter.PetViewHolder>() {

    class PetViewHolder(itemView: View) :
        RecyclerView.ViewHolder(itemView) {

        val tvPetIcon: ImageView =
            itemView.findViewById(R.id.tvPetIcon)

        val tvPetName: TextView =
            itemView.findViewById(R.id.tvPetName)

        val tvPetType: TextView =
            itemView.findViewById(R.id.tvPetType)

        val tvPetBreed: TextView =
            itemView.findViewById(R.id.tvPetBreed)

        val tvPetGender: TextView =
            itemView.findViewById(R.id.tvPetGender)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): PetViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_pet, parent, false)

        return PetViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: PetViewHolder,
        position: Int
    ) {
        val pet = pets[position]
        val context = holder.itemView.context

        holder.tvPetName.text = pet.name
        holder.tvPetType.text = pet.type

        holder.tvPetBreed.text = context.getString(
            R.string.pet_item_breed_age_format,
            pet.breed,
            pet.age.toString(),
            pet.ageUnit
        )

        holder.tvPetGender.text = pet.gender

        displayPetPhoto(holder.tvPetIcon, pet.photoPath)

        holder.itemView.setOnClickListener {
            onItemClick(pet)
        }

        holder.itemView.setOnLongClickListener {
            onItemLongClick(pet)
            true
        }
    }

    private fun displayPetPhoto(
        imageView: ImageView,
        photoPath: String
    ) {
        imageView.setImageResource(R.drawable.ic_nav_pets)

        imageView.imageTintList = android.content.res.ColorStateList.valueOf(
            ContextCompat.getColor(
                imageView.context,
                R.color.primary
            )
        )

        imageView.setBackgroundResource(R.color.soft_yellow)

        if (photoPath.isBlank()) return

        val photoFile = File(photoPath)

        if (!photoFile.exists()) return

        try {
            val bounds = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }

            BitmapFactory.decodeFile(
                photoFile.absolutePath,
                bounds
            )

            var sampleSize = 1

            while (
                bounds.outWidth / sampleSize > 400 ||
                bounds.outHeight / sampleSize > 400
            ) {
                sampleSize *= 2
            }

            val options = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
            }

            val bitmap: Bitmap? = BitmapFactory.decodeFile(
                photoFile.absolutePath,
                options
            )

            if (bitmap != null) {
                imageView.imageTintList = null
                imageView.setBackgroundColor(
                    android.graphics.Color.TRANSPARENT
                )
                imageView.setImageBitmap(bitmap)
            }

        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun getItemCount(): Int {
        return pets.size
    }

    fun updatePets(newPets: List<Pet>) {
        pets.clear()
        pets.addAll(newPets)
        notifyDataSetChanged()
    }
}
