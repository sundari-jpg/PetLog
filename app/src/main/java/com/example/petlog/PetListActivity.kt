package com.example.petlog

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton

class PetListActivity : AppCompatActivity() {

    private lateinit var databaseHelper: PetDatabaseHelper
    private lateinit var petAdapter: PetAdapter
    private lateinit var rvPets: RecyclerView
    private lateinit var tvEmptyPets: TextView
    private lateinit var searchPets: SearchView

    private val petList = ArrayList<Pet>()
    private val allPets = ArrayList<Pet>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pet_list)

        databaseHelper = PetDatabaseHelper(this)

        rvPets = findViewById(R.id.rvPets)
        tvEmptyPets = findViewById(R.id.tvEmptyPets)
        searchPets = findViewById(R.id.searchPets)

        rvPets.layoutManager = LinearLayoutManager(this)

        petAdapter = PetAdapter(
            petList,
            onItemClick = { pet ->
                openDetail(pet)
            },
            onItemLongClick = { pet ->
                showDeleteConfirmation(pet)
            }
        )

        rvPets.adapter = petAdapter

        val fabAddPet = findViewById<FloatingActionButton>(
            R.id.fabAddPet
        )

        fabAddPet.setOnClickListener {
            val intent = Intent(
                this,
                PetFormActivity::class.java
            )
            startActivity(intent)
        }

        // Pencarian data hewan
        searchPets.setOnQueryTextListener(
            object : SearchView.OnQueryTextListener {

                override fun onQueryTextSubmit(query: String?): Boolean {
                    filterPets(query)
                    searchPets.clearFocus()
                    return true
                }

                override fun onQueryTextChange(newText: String?): Boolean {
                    filterPets(newText)
                    return true
                }
            }
        )

        loadPets()
    }

    override fun onResume() {
        super.onResume()
        loadPets()
    }

    // ==========================================
    // MEMUAT DATA HEWAN
    // ==========================================

    private fun loadPets() {
        allPets.clear()
        allPets.addAll(databaseHelper.getAllPets())

        filterPets(searchPets.query.toString())
    }

    // ==========================================
    // PENCARIAN DAN EMPTY STATE
    // ==========================================

    private fun filterPets(query: String?) {

        val keyword = query?.trim()?.lowercase() ?: ""

        val filteredPets = if (keyword.isEmpty()) {
            allPets.toList()
        } else {
            allPets.filter { pet ->
                pet.name.lowercase().contains(keyword) ||
                pet.type.lowercase().contains(keyword) ||
                pet.breed.lowercase().contains(keyword)
            }
        }

        petAdapter.updatePets(filteredPets)

        if (filteredPets.isEmpty()) {

            tvEmptyPets.visibility = View.VISIBLE
            rvPets.visibility = View.GONE

            tvEmptyPets.text = if (allPets.isEmpty()) {
                getString(R.string.pet_list_empty)
            } else {
                getString(R.string.pet_list_not_found)
            }

        } else {

            tvEmptyPets.visibility = View.GONE
            rvPets.visibility = View.VISIBLE
        }
    }

    // ==========================================
    // MEMBUKA DETAIL HEWAN
    // ==========================================

    private fun openDetail(pet: Pet) {

        val intent = Intent(
            this,
            PetDetailActivity::class.java
        ).apply {
            putExtra("pet_id", pet.id)
        }

        startActivity(intent)
    }

    // ==========================================
    // KONFIRMASI HAPUS DATA HEWAN
    // ==========================================

    private fun showDeleteConfirmation(pet: Pet) {

        AlertDialog.Builder(this)
            .setTitle(getString(R.string.pet_delete_title))
            .setMessage(
                getString(
                    R.string.pet_delete_confirmation,
                    pet.name
                )
            )
            .setPositiveButton(
                getString(R.string.pet_delete_positive)
            ) { _, _ ->

                val result = databaseHelper.deletePet(pet.id)

                if (result > 0) {

                    Toast.makeText(
                        this,
                        getString(
                            R.string.pet_delete_success,
                            pet.name
                        ),
                        Toast.LENGTH_SHORT
                    ).show()

                    loadPets()

                } else {

                    Toast.makeText(
                        this,
                        getString(R.string.pet_delete_error),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            .setNegativeButton(
                getString(R.string.pet_delete_negative),
                null
            )
            .show()
    }

    override fun onDestroy() {
        super.onDestroy()
        databaseHelper.close()
    }
}
