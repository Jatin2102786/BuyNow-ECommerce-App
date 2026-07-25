package com.example.buynow.presentation.fragment

import android.content.Context
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Toast
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.buynow.R
import com.example.buynow.data.model.Category
import com.example.buynow.data.model.Product
import com.example.buynow.presentation.adapter.CategoryAdapter
import com.example.buynow.presentation.adapter.CoverProductAdapter
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.IOException

class ShopFragment : Fragment() {

    private lateinit var cateList: ArrayList<Category>
    private lateinit var coverProduct: ArrayList<Product>

    private lateinit var categoryAdapter: CategoryAdapter
    private lateinit var coverProductAdapter: CoverProductAdapter

    private val dbRef = FirebaseDatabase.getInstance().getReference("Categories")

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_shop, container, false)

        val coverRecView_shopFrag: RecyclerView = view.findViewById(R.id.coverRecView_shopFrag)
        val categoriesRecView: RecyclerView = view.findViewById(R.id.categoriesRecView)

        cateList = arrayListOf()
        coverProduct = arrayListOf()

        // 1. Initialize Cover Adapter
        coverProductAdapter = CoverProductAdapter(requireContext(), coverProduct)

        // 2. Initialize Category Adapter with Click Listener
        categoryAdapter = CategoryAdapter(requireContext(), cateList) { category ->
            navigateToCategoryProducts(category)
        }

        coverRecView_shopFrag.layoutManager = LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)
        coverRecView_shopFrag.adapter = coverProductAdapter

        categoriesRecView.layoutManager = GridLayoutManager(context, 2)
        categoriesRecView.adapter = categoryAdapter

        setCoverData()
        fetchCategories()

        return view
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)


    }
    private fun navigateToCategoryProducts(category: Category) {
        val fragment = CategoryProductsFragment()
        val bundle = Bundle()

        // Pass the category name or ID to filter products in the next screen
        bundle.putString("categoryName", category.Name)
        fragment.arguments = bundle

        parentFragmentManager.beginTransaction()
            .replace(R.id.nav_host_fragment, fragment) // Ensure this ID matches your container
            .addToBackStack(null)
            .commit()
    }

    private fun fetchCategories() {
        dbRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                cateList.clear()
//                addStaticCategories()

                for (postSnapshot in snapshot.children) {
                    val category = postSnapshot.getValue(Category::class.java)
                    category?.let { cateList.add(it) }
                }
                categoryAdapter.notifyDataSetChanged()
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(context, "Error: ${error.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

//    private fun addStaticCategories() {
//        cateList.add(Category("Clothing", "https://images.unsplash.com/photo-1434389677669-e08b4cac3105?ixlib=rb-1.2.1&ixid=MnwxMjA3fDB8MHxwaG90by1wYWdlfHx8fGVufDB8fHx8&auto=format&fit=crop&w=649&q=80"))
//        cateList.add(Category("Jewelry", "https://images.unsplash.com/photo-1515562141207-7a88fb7ce338?ixlib=rb-1.2.1&ixid=MnwxMjA3fDB8MHxwaG90by1wYWdlfHx8fGVufDB8fHx8&auto=format&fit=crop&w=1050&q=80"))
//        cateList.add(Category("Hair Accessories", "https://images.unsplash.com/photo-1626954079979-ec4f7b05e032?ixid=MnwxMjA3fDB8MHxwaG90by1wYWdlfHx8fGVufDB8fHx8&ixlib=rb-1.2.1&auto=format&fit=crop&w=634&q=80"))
//        cateList.add(Category("Costume Accessories", "https://images.unsplash.com/photo-1606760227091-3dd870d97f1d?ixid=MnwxMjA3fDB8MHxwaG90by1wYWdlfHx8fGVufDB8fHx8&ixlib=rb-1.2.1&auto=format&fit=crop&w=634&q=80"))
//        cateList.add(Category("Handbag & Wallet Accessories", "https://images.unsplash.com/photo-1601924928357-22d3b3abfcfb?ixid=MnwxMjA3fDB8MHxwaG90by1wYWdlfHx8fGVufDB8fHx8&ixlib=rb-1.2.1&auto=format&fit=crop&w=1050&q=80"))
//        cateList.add(Category("One-Pieces", "https://images.unsplash.com/photo-1529171374461-2ea966dee0f5?ixid=MnwxMjA3fDB8MHxwaG90by1wYWdlfHx8fGVufDB8fHx8&ixlib=rb-1.2.1&auto=format&fit=crop&w=634&q=80"))
//        cateList.add(Category("Masks", "https://images.unsplash.com/photo-1586942593568-29361efcd571?ixid=MnwxMjA3fDB8MHxwaG90by1wYWdlfHx8fGVufDB8fHx8&ixlib=rb-1.2.1&auto=format&fit=crop&w=1050&q=80"))
//        cateList.add(Category("Glasses", "https://images.unsplash.com/photo-1546180245-c59500ad14d0?ixid=MnwxMjA3fDB8MHxwaG90by1wYWdlfHx8fGVufDB8fHx8&ixlib=rb-1.2.1&auto=format&fit=crop&w=675&q=80"))
//    }

    private fun setCoverData() {
        val jsonFileString = context?.let { getJsonData(it, "CoverProducts.json") }
        if (jsonFileString != null) {
            val gson = Gson()
            val listCoverType = object : TypeToken<List<Product>>() {}.type
            val coverD: List<Product> = gson.fromJson(jsonFileString, listCoverType)
            coverProduct.clear()
            coverProduct.addAll(coverD)
            coverProductAdapter.notifyDataSetChanged()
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

    override fun onDestroyView() {
        super.onDestroyView()
        activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS)
    }
}