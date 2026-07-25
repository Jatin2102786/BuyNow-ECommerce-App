package com.example.buynow.presentation.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.buynow.R
import com.example.buynow.data.model.Tutorial
import java.text.SimpleDateFormat
import java.util.*

class TutorialAdapter(
    private var list: MutableList<Tutorial>,
    private val onDeleteClick: (Tutorial) -> Unit,
    private val onItemClick: (Tutorial) -> Unit
) : RecyclerView.Adapter<TutorialAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val name: TextView = view.findViewById(R.id.tvTutorialName)
        val date: TextView = view.findViewById(R.id.tvTimestamp)
        val deleteBtn: ImageButton = view.findViewById(R.id.btnDeleteTutorial)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_tutorial_admin, parent, false)
        return ViewHolder(v)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = list[position]
        holder.name.text = item.name

        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        holder.date.text = sdf.format(Date(item.timestamp))

        // Play video on item click
        holder.itemView.setOnClickListener { onItemClick(item) }

        // Delete on button click
        holder.deleteBtn.setOnClickListener { onDeleteClick(item) }
    }

    override fun getItemCount(): Int = list.size

    fun updateList(newList: List<Tutorial>) {
        list = newList.toMutableList()
        notifyDataSetChanged()
    }
}