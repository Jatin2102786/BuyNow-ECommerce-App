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

class SaleProductAdapter(private val saleProductList: ArrayList<Product>, private val ctx: Context):  RecyclerView.Adapter<SaleProductAdapter.ViewHolder>()  {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val productView = LayoutInflater.from(parent.context).inflate(R.layout.single_product, parent, false)
        return ViewHolder(productView)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val product: Product = saleProductList[position]

        // Use safe calls (?.) to prevent crashes if a view is missing in XML
        holder.productBrandName?.text = product.productBrand
        holder.productName?.text = product.productName
        holder.productPrice?.text = "$" + product.productPrice

        product.productRating?.let {
//            holder.productRating?.rating = it
        }

        holder.productImage?.let { imageView ->
            Glide.with(ctx)
                .load(product.productImage)
                .placeholder(R.drawable.bn)
                .into(imageView)
        }

        // Logic for Discount/New Badge
        if (product.productHave == true) {
            holder.discountTv?.text = product.productDisCount
        } else {
            holder.discountTv?.text = "New"
        }

        holder.itemView.setOnClickListener {
            goDetailsPage(position, product.productId)
        }
    }

    override fun getItemCount(): Int = saleProductList.size

    class ViewHolder(itemView: View): RecyclerView.ViewHolder(itemView) {
        // Changed to nullable types to handle the "findViewById must not be null" error
        val productImage: ImageView? = itemView.findViewById(R.id.productImage_singleProduct)
        val productAddToFav: ImageView? = itemView.findViewById(R.id.productAddToFav_singleProduct)
//        val productRating: RatingBar? = itemView.findViewById(R.id.productRating_singleProduct)
        val productBrandName: TextView? = itemView.findViewById(R.id.productBrandName_singleProduct)
        val discountTv: TextView? = itemView.findViewById(R.id.discountTv_singleProduct)
        val productName: TextView? = itemView.findViewById(R.id.productName_singleProduct)
        val productPrice: TextView? = itemView.findViewById(R.id.productPrice_singleProduct)
    }

    private fun goDetailsPage(position: Int, productId: String?) {
        val intent = Intent(ctx, ProductDetailsActivity::class.java)
        intent.putExtra("ProductIndex", position)
        intent.putExtra("ProductFrom", "Sale")
        intent.putExtra("ProductId", productId)
        ctx.startActivity(intent)
    }
}