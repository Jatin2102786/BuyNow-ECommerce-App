package com.example.buynow.presentation.adapter

import android.text.format.DateFormat
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.buynow.R
import com.example.buynow.data.model.Order
import java.util.*

class OrderAdapter(private var fullList: List<Order>) :
    RecyclerView.Adapter<OrderAdapter.OrderViewHolder>() {

    private var displayList: List<Order> = fullList

    class OrderViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvId: TextView = view.findViewById(R.id.tvOrderId)
        val tvDate: TextView = view.findViewById(R.id.tvOrderDate)
        val tvItems: TextView = view.findViewById(R.id.tvOrderItemsList)
        val tvLocation: TextView = view.findViewById(R.id.tvOrderLocation)
        val tvTotal: TextView = view.findViewById(R.id.tvOrderTotal)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OrderViewHolder {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_order, parent, false)
        return OrderViewHolder(v)
    }

    override fun onBindViewHolder(holder: OrderViewHolder, position: Int) {
        val order = displayList[position]

        holder.tvId.text = "Order #${order.orderId?.takeLast(6)}"
        holder.tvLocation.text = order.location
        holder.tvTotal.text = "$${order.totalPrice}"

        // Format Timestamp to Date
        val calendar = Calendar.getInstance(Locale.getDefault())
        calendar.timeInMillis = order.timestamp
        holder.tvDate.text = DateFormat.format("dd MMM yyyy", calendar).toString()

        // Build Product List String
        val productNames = order.items.joinToString(separator = "\n") { item ->
            "• ${item.name} "
        }
        holder.tvItems.text = if (productNames.isNotEmpty()) productNames else "No items found"
    }

    override fun getItemCount() = displayList.size

    fun updateList(newList: List<Order>) {
        fullList = newList
        displayList = newList
        notifyDataSetChanged()
    }

    fun filter(query: String) {
        displayList = if (query.isEmpty()) {
            fullList
        } else {
            fullList.filter {
                it.orderId?.contains(query, true) == true ||
                        it.location.contains(query, true)
            }
        }
        notifyDataSetChanged()
    }
}