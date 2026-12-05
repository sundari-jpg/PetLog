package com.example.petlog

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class ScheduleAdapter(
    private var schedules: ArrayList<CareSchedule>,
    private val onItemClick: (CareSchedule) -> Unit,
    private val onItemLongClick: (CareSchedule) -> Unit
) : RecyclerView.Adapter<ScheduleAdapter.ScheduleViewHolder>() {

    class ScheduleViewHolder(itemView: View) :
        RecyclerView.ViewHolder(itemView) {

        val icon: TextView = itemView.findViewById(R.id.tvScheduleIcon)
        val name: TextView = itemView.findViewById(R.id.tvScheduleName)
        val pet: TextView = itemView.findViewById(R.id.tvSchedulePet)
        val date: TextView = itemView.findViewById(R.id.tvScheduleDate)
        val time: TextView = itemView.findViewById(R.id.tvScheduleTime)
        val notes: TextView = itemView.findViewById(R.id.tvScheduleNotes)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): ScheduleViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_schedule, parent, false)

        return ScheduleViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: ScheduleViewHolder,
        position: Int
    ) {
        val schedule = schedules[position]
        val context = holder.itemView.context

        holder.icon.text = "\uD83D\uDCC5"
        holder.name.text = schedule.title

        holder.pet.text = context.getString(
            R.string.schedule_adapter_pet,
            schedule.petName
        )

        holder.date.text = context.getString(
            R.string.schedule_adapter_date,
            schedule.scheduleDate
        )

        holder.time.text = context.getString(
            R.string.schedule_adapter_time,
            schedule.scheduleTime
        )

        holder.notes.text = if (schedule.notes.isBlank()) {
            context.getString(R.string.schedule_adapter_no_notes)
        } else {
            context.getString(
                R.string.schedule_adapter_notes,
                schedule.notes
            )
        }

        holder.itemView.setOnClickListener {
            onItemClick(schedule)
        }

        holder.itemView.setOnLongClickListener {
            onItemLongClick(schedule)
            true
        }
    }

    override fun getItemCount(): Int {
        return schedules.size
    }

    fun updateSchedules(newSchedules: ArrayList<CareSchedule>) {
        schedules = newSchedules
        notifyDataSetChanged()
    }
}
