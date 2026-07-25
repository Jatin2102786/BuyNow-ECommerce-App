package com.example.buynow.presentation.fragment

import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.widget.doOnTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.buynow.R
import com.example.buynow.data.model.Category
import com.example.buynow.data.model.Product
import com.example.buynow.databinding.FragmentAdminBinding
import com.example.buynow.presentation.adapter.AdminProductAdapter
import com.example.buynow.utils.AppwriteManager
import com.google.firebase.database.*
import kotlinx.coroutines.launch

class AdminFragment : Fragment() {

    private var _binding: FragmentAdminBinding? = null
    private val binding get() = _binding!!

    private lateinit var adminAdapter: AdminProductAdapter
    private var allProductsList = mutableListOf<Product>()
    private val databaseRef = FirebaseDatabase.getInstance().getReference("Products")

    // Category Dialog variables
    private var categoryImageUri: Uri? = null
    private var dialogImagePreview: ImageView? = null

    private val pickCategoryImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            categoryImageUri = it
            dialogImagePreview?.setImageURI(it)
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentAdminBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        fetchProductsFromFirebase()


        binding.btnAddTutorial.setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.nav_host_fragment, AddTutorialFragment())
                .addToBackStack(null)
                .commit()
        }
        binding.btnAddProduct.setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.nav_host_fragment, AddProductFragment())
                .addToBackStack(null)
                .commit()
        }

        binding.btnAddCategory.setOnClickListener {
            showAddCategoryDialog()
        }

        binding.etSearchProducts.doOnTextChanged { text, _, _, _ ->
            filterProducts(text.toString())
        }
    }

    private fun setupRecyclerView() {
        adminAdapter = AdminProductAdapter(allProductsList) { product ->
            confirmDeleteProduct(product)
        }
        binding.rvAdminProducts.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = adminAdapter
        }
    }

    private fun fetchProductsFromFirebase() {
        databaseRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                allProductsList.clear()
                for (data in snapshot.children) {
                    val product = data.getValue(Product::class.java)
                    product?.let { allProductsList.add(it) }
                }
                adminAdapter.updateList(allProductsList)
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(context, "Database Error: ${error.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun confirmDeleteProduct(product: Product) {
        AlertDialog.Builder(requireContext())
            .setTitle("Delete Product")
            .setMessage("Are you sure you want to remove ${product.productName}?")
            .setPositiveButton("Delete") { _, _ ->
                deleteProduct(product)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun deleteProduct(product: Product) {
        // Uses the productId stored in the model to find the correct node in Firebase
        if (product.productId.isNotEmpty()) {
            databaseRef.child(product.productId).removeValue().addOnSuccessListener {
                Toast.makeText(context, "Product removed successfully", Toast.LENGTH_SHORT).show()
            }.addOnFailureListener {
                Toast.makeText(context, "Delete failed: ${it.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun filterProducts(query: String) {
        val filtered = allProductsList.filter {
            it.productName.contains(query, ignoreCase = true) ||
                    it.productBrand.contains(query, ignoreCase = true)
        }
        adminAdapter.updateList(filtered)
    }

    private fun showAddCategoryDialog() {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_add_category, null)
        val etName = dialogView.findViewById<EditText>(R.id.etCategoryName)
        val btnSelectImg = dialogView.findViewById<Button>(R.id.btnSelectCatImage)
        dialogImagePreview = dialogView.findViewById(R.id.imgCategoryPreview)

        categoryImageUri = null

        btnSelectImg.setOnClickListener { pickCategoryImageLauncher.launch("image/*") }

        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .setPositiveButton("Add", null)
            .setNegativeButton("Cancel", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val name = etName.text.toString().trim()
                if (name.isEmpty()) {
                    etName.error = "Name required"
                } else if (categoryImageUri == null) {
                    Toast.makeText(context, "Select an image", Toast.LENGTH_SHORT).show()
                } else {
                    uploadCategory(name, categoryImageUri!!, dialog)
                }
            }
        }
        dialog.show()
    }

    private fun uploadCategory(name: String, uri: Uri, dialog: AlertDialog) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val appwriteManager = AppwriteManager.getInstance(requireContext())
                val imageUrl = appwriteManager.uploadImageFromUri(uri)

                val category = Category(Name = name, Image = imageUrl)
                FirebaseDatabase.getInstance().getReference("Categories").push().setValue(category)
                    .addOnSuccessListener {
                        Toast.makeText(context, "Category Added!", Toast.LENGTH_SHORT).show()
                        dialog.dismiss()
                    }
            } catch (e: Exception) {
                Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}