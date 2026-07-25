package com.example.buynow.presentation.fragment

import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.buynow.data.model.Category
import com.example.buynow.data.model.Product
import com.example.buynow.databinding.FragmentAddProductBinding
import com.example.buynow.presentation.adapter.ImagePreviewAdapter
import com.example.buynow.utils.AppwriteManager
import com.google.firebase.database.*
import kotlinx.coroutines.launch

class AddProductFragment : Fragment() {

    private var _binding: FragmentAddProductBinding? = null
    private val binding get() = _binding!!

    private val imageUriList = mutableListOf<Uri>()
    private lateinit var imageAdapter: ImagePreviewAdapter
    private var selectedCategory: String = ""

    // Multi-image picker
    private val pickImages = registerForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        uris?.let {
            imageUriList.addAll(it)
            imageAdapter.notifyDataSetChanged()
            updateImageVisibility()
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentAddProductBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        setupCategorySpinner()

        binding.btnSelectImage.setOnClickListener { pickImages.launch("image/*") }
        binding.cardSelectImage.setOnClickListener { pickImages.launch("image/*") }

        binding.btnUploadProduct.setOnClickListener { validateAndSave() }
    }

    private fun setupRecyclerView() {
        imageAdapter = ImagePreviewAdapter(imageUriList) { pos ->
            imageUriList.removeAt(pos)
            imageAdapter.notifyDataSetChanged()
            updateImageVisibility()
        }
        binding.rvImagePreviews.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        binding.rvImagePreviews.adapter = imageAdapter
    }

    private fun updateImageVisibility() {
        // If images exist, hide the "Tap to upload" text and show recycler
        if (imageUriList.isNotEmpty()) {
            binding.imgProductPreview.visibility = View.GONE
            binding.rvImagePreviews.visibility = View.VISIBLE
        } else {
            binding.imgProductPreview.visibility = View.VISIBLE
            binding.rvImagePreviews.visibility = View.GONE
        }
    }

    private fun validateAndSave() {
        val name = binding.etProductName.text.toString().trim()
        val price = binding.etProductPrice.text.toString().trim()
        val brand = binding.etProductBrand.text.toString().trim()
        val desc = binding.etProductDescription.text.toString().trim()

        if (name.isEmpty() || price.isEmpty() || selectedCategory.isEmpty() || imageUriList.isEmpty()) {
            Toast.makeText(context, "All fields and at least one image required!", Toast.LENGTH_SHORT).show()
            return
        }

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                binding.btnUploadProduct.isEnabled = false
                val appwrite = AppwriteManager.getInstance(requireContext())
                val uploadedUrls = mutableListOf<String>()

                // Sequential upload
                imageUriList.forEachIndexed { index, uri ->
                    binding.btnUploadProduct.text = "Uploading Image ${index + 1}/${imageUriList.size}..."
                    uploadedUrls.add(appwrite.uploadImageFromUri(uri))
                }

                val dbRef = FirebaseDatabase.getInstance().getReference("Products")
                val id = dbRef.push().key ?: System.currentTimeMillis().toString()

                val product = Product(
                    productName = name,
                    productId = id,
                    productPrice = price,
                    productDes = desc,
                    productBrand = brand,
                    productImage = uploadedUrls[0], // Main display image
                    productImagesList = uploadedUrls, // Full gallery
                    productCategory = selectedCategory,
                    productHave = true
                )

                dbRef.child(id).setValue(product).addOnSuccessListener {
                    Toast.makeText(context, "Product Published Successfully! 🚀", Toast.LENGTH_LONG).show()
                    parentFragmentManager.popBackStack()
                }

            } catch (e: Exception) {
                binding.btnUploadProduct.isEnabled = true
                binding.btnUploadProduct.text = "PUBLISH PRODUCT"
                Toast.makeText(context, "Upload Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun setupCategorySpinner() {
        val dbRef = FirebaseDatabase.getInstance().getReference("Categories")
        dbRef.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val categoryNames = mutableListOf("Select Category")
                for (child in snapshot.children) {
                    val cat = child.getValue(Category::class.java)
                    cat?.Name?.let { categoryNames.add(it) }
                }
                if (isAdded) {
                    val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, categoryNames)
                    binding.spinnerCategories.adapter = adapter
                }
                binding.spinnerCategories.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                    override fun onItemSelected(p0: AdapterView<*>?, p1: View?, pos: Int, p3: Long) {
                        selectedCategory = if (pos == 0) "" else categoryNames[pos]
                    }
                    override fun onNothingSelected(p0: AdapterView<*>?) {}
                }
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}