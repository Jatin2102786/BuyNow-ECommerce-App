package com.example.buynow.presentation.adapter

import android.content.Context
import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.buynow.data.model.Product
import com.example.buynow.presentation.activity.ProductDetailsActivity
import com.example.buynow.R

class ProductAdapter(private val productList: ArrayList<Product>, private val ctx: Context) :
    RecyclerView.Adapter<ProductAdapter.ViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val productView = LayoutInflater.from(parent.context).inflate(R.layout.single_product, parent, false)
        return ViewHolder(productView)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val product: Product = productList[position]

        // Use safe calls (?) to prevent NullPointerException if IDs don't match exactly
        holder.productBrandName_singleProduct?.text = product.productBrand
        holder.productName_singleProduct?.text = product.productName
        holder.productPrice_singleProduct?.text = "$" + product.productPrice

        // Safety check for RatingBar
        product.productRating?.let { rating ->
//            holder.productRating_singleProduct?.rating = rating
        }

        // Load image with Glide
        holder.productImage_singleProduct?.let { imageView ->
            Glide.with(ctx)
                .load(product.productImage)
                .placeholder(R.drawable.bn) // Ensure 'bn' exists in your drawable folder
                .into(imageView)
        }

        // Logic for Discount/Badge
        if (product.productHave == true) {
            holder.discountTv_singleProduct?.text = product.productDisCount
            holder.discountTv_singleProduct?.visibility = View.VISIBLE
        } else {
            holder.discountTv_singleProduct?.text = "New"
            holder.discountTv_singleProduct?.visibility = View.VISIBLE
        }

        holder.itemView.setOnClickListener {
            goDetailsPage(position)
        }
    }

    override fun getItemCount(): Int = productList.size

    // Updated ViewHolder with Nullable types to prevent the "must not be null" crash
    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val productImage_singleProduct: ImageView? = itemView.findViewById(R.id.productImage_singleProduct)
        val productAddToFav_singleProduct: ImageView? = itemView.findViewById(R.id.productAddToFav_singleProduct)
//        val productRating_singleProduct: RatingBar? = itemView.findViewById(R.id.productRating_singleProduct)
        val productBrandName_singleProduct: TextView? = itemView.findViewById(R.id.productBrandName_singleProduct)
        val discountTv_singleProduct: TextView? = itemView.findViewById(R.id.discountTv_singleProduct)
        val productName_singleProduct: TextView? = itemView.findViewById(R.id.productName_singleProduct)
        val productPrice_singleProduct: TextView? = itemView.findViewById(R.id.productPrice_singleProduct)
    }

    private fun goDetailsPage(position: Int) {
        val intent = Intent(ctx, ProductDetailsActivity::class.java)
        intent.putExtra("ProductIndex", position)
        intent.putExtra("ProductFrom", "New")
        intent.putExtra("ProductId", productList[position].productId)
        ctx.startActivity(intent)
    }
}