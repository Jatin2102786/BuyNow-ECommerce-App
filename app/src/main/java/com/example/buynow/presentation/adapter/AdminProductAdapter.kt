package com.example.buynow.presentation.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.RatingBar
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.buynow.R
import com.example.buynow.data.model.Product

class AdminProductAdapter(
    private var productList: List<Product>,
    private val onDeleteClick: (Product) -> Unit
) : RecyclerView.Adapter<AdminProductAdapter.AdminViewHolder>() {

    class AdminViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val img: ImageView = view.findViewById(R.id.imgAdminProduct)
        val name: TextView = view.findViewById(R.id.tvAdminProductName)
        val brand: TextView = view.findViewById(R.id.tvAdminProductBrand)
        val price: TextView = view.findViewById(R.id.tvAdminProductPrice)
        val rating: RatingBar = view.findViewById(R.id.rbAdminProduct)
        val btnDelete: ImageButton = view.findViewById(R.id.btnDeleteProduct)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AdminViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_admin_product, parent, false)
        return AdminViewHolder(view)
    }

    override fun onBindViewHolder(holder: AdminViewHolder, position: Int) {
        val product = productList[position]
        holder.name.text = product.productName
        holder.brand.text = product.productBrand
        holder.price.text = "$${product.productPrice}"
        holder.rating.rating = product.productRating

        Glide.with(holder.itemView.context)
            .load(product.productImage)
            .placeholder(R.drawable.bn)
            .into(holder.img)

        holder.btnDelete.setOnClickListener { onDeleteClick(product) }
    }

    override fun getItemCount() = productList.size

    fun updateList(newList: List<Product>) {
        productList = newList
        notifyDataSetChanged()
    }
}