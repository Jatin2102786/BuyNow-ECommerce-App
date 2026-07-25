package com.example.buynow.presentation.fragment

import android.content.Context
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.buynow.R
import com.example.buynow.data.model.Product
import com.example.buynow.presentation.adapter.ProductAdapter
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.IOException

class CategoryProductsFragment : Fragment() {

    private lateinit var productRecView: RecyclerView
    private lateinit var productAdapter: ProductAdapter
    private lateinit var productList: ArrayList<Product>
    private lateinit var tvCategoryTitle: TextView
    private var categoryName: String? = null

    // Firebase reference to your "Products" node
    private val dbRef = FirebaseDatabase.getInstance().getReference("Products")

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_category_products, container, false)

        categoryName = arguments?.getString("categoryName")

        tvCategoryTitle = view.findViewById(R.id.tvCategoryTitle)
        productRecView = view.findViewById(R.id.categoryProductRecView)

        tvCategoryTitle.text = categoryName ?: "Products"

        productList = arrayListOf()

        productRecView.layoutManager = GridLayoutManager(requireContext(), 2)
        productAdapter = ProductAdapter(productList, requireContext())
        productRecView.adapter = productAdapter

        loadFilteredProducts()

        return view
    }

    private fun loadFilteredProducts() {
        productList.clear()

        // 1. Load and Filter Static JSON Data
        val jsonFileString = getJsonData(requireContext(), "NewProducts.json")
        if (jsonFileString != null) {
            val gson = Gson()
            val listType = object : TypeToken<List<Product>>() {}.type
            val allStaticProducts: List<Product> = gson.fromJson(jsonFileString, listType)

            for (product in allStaticProducts) {
                if (product.productCategory == categoryName) {
                    productList.add(product)
                }
            }
        }

        // 2. Fetch and Filter Firebase Data
        // Note: Using equalTo(categoryName) allows Firebase to do the filtering for us
        dbRef.orderByChild("productCategory").equalTo(categoryName)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {

                    // We don't clear the whole list here because it contains JSON items.
                    // However, we need to handle updates so we don't duplicate Firebase items.
                    // A simple way is to clear and reload both, or just handle Firebase items:

                    // For simplicity, let's refresh the Firebase portion:
                    val firebaseProducts = mutableListOf<Product>()
                    for (postSnapshot in snapshot.children) {
                        val product = postSnapshot.getValue(Product::class.java)
                        product?.let { firebaseProducts.add(it) }
                    }

                    // Update UI: combine JSON (already in list) with fresh Firebase data
                    // If you want real-time updates without duplicates, re-run the whole logic:
                    updateList(firebaseProducts)
                }

                override fun onCancelled(error: DatabaseError) {
                    Toast.makeText(context, "Firebase Error: ${error.message}", Toast.LENGTH_SHORT).show()
                }
            })
    }

    private fun updateList(firebaseItems: List<Product>) {
        // Logic to merge: Keep JSON items, add/update Firebase items
        // To keep it simple and clean:
        val staticJsonItems = productList.filter { it.productId == null } // Assuming Firebase items have IDs and JSON don't

        productList.clear()

        // Re-add JSON filtered items (you might want to store these in a separate variable for efficiency)
        loadJsonOnly()

        // Add the Firebase items
        productList.addAll(firebaseItems)

        productAdapter.notifyDataSetChanged()
    }

    private fun loadJsonOnly() {
        val jsonFileString = getJsonData(requireContext(), "NewProducts.json")
        jsonFileString?.let {
            val allProducts: List<Product> = Gson().fromJson(it, object : TypeToken<List<Product>>() {}.type)
            productList.addAll(allProducts.filter { p -> p.productCategory == categoryName })
        }
    }

    private fun getJsonData(context: Context, fileName: String): String? {
        return try {
            context.assets.open(fileName).bufferedReader().use { it.readText() }
        } catch (ioException: IOException) {
            ioException.printStackTrace()
            null
        }
    }
}