package com.example.petlog

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class HealthAdapter(
    private val records: ArrayList<HealthRecord>,
    private val onItemClick: (HealthRecord) -> Unit,
    private val onItemLongClick: (HealthRecord) -> Unit
) : RecyclerView.Adapter<HealthAdapter.HealthViewHolder>() {

    class HealthViewHolder(itemView: View) :
        RecyclerView.ViewHolder(itemView) {

        val tvHealthIcon: TextView =
            itemView.findViewById(R.id.tvHealthIcon)

        val tvHealthType: TextView =
            itemView.findViewById(R.id.tvHealthType)

        val tvHealthPetName: TextView =
            itemView.findViewById(R.id.tvHealthPetName)

        val tvHealthDate: TextView =
            itemView.findViewById(R.id.tvHealthDate)

        val tvHealthVet: TextView =
            itemView.findViewById(R.id.tvHealthVet)

        val tvHealthNotes: TextView =
            itemView.findViewById(R.id.tvHealthNotes)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): HealthViewHolder {

        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_health, parent, false)

        return HealthViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: HealthViewHolder,
        position: Int
    ) {

        val record = records[position]
        val context = holder.itemView.context

        holder.tvHealthType.text = record.recordType

        holder.tvHealthPetName.text = context.getString(
            R.string.health_item_for_pet_format,
            record.petName
        )

        holder.tvHealthDate.text = context.getString(
            R.string.health_item_date_format,
            record.recordDate
        )

        holder.tvHealthVet.text = if (record.vetName.isNotBlank()) {
            context.getString(
                R.string.health_item_vet_format,
                record.vetName
            )
        } else {
            context.getString(R.string.health_item_vet_empty)
        }

        holder.tvHealthNotes.text = if (record.notes.isNotBlank()) {
            context.getString(
                R.string.health_item_notes_format,
                record.notes
            )
        } else {
            context.getString(R.string.health_item_notes_empty)
        }

        holder.tvHealthIcon.text = when (
            record.recordType.lowercase()
        ) {
            "vaksinasi", "vaksin" ->
                context.getString(R.string.health_icon_vaccine)

            "pemeriksaan" ->
                context.getString(R.string.health_icon_checkup)

            "pengobatan", "obat" ->
                context.getString(R.string.health_icon_medicine)

            "vitamin" ->
                context.getString(R.string.health_icon_vitamin)

            else ->
                context.getString(R.string.health_icon_default)
        }

        holder.itemView.setOnClickListener {
            onItemClick(record)
        }

        holder.itemView.setOnLongClickListener {
            onItemLongClick(record)
            true
        }
    }

    override fun getItemCount(): Int {
        return records.size
    }

    fun updateRecords(newRecords: List<HealthRecord>) {
        records.clear()
        records.addAll(newRecords)
        notifyDataSetChanged()
    }
}
