package com.example.buynow.presentation.activity

import android.content.Context
import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.widget.*
import androidx.activity.enableEdgeToEdge
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.example.buynow.presentation.adapter.ProductAdapter
import com.example.buynow.presentation.adapter.ImageCarouselAdapter
import com.example.buynow.R
import com.example.buynow.data.model.Product
import com.example.buynow.utils.DefaultCard.GetDefCard
import com.example.buynow.utils.Extensions.cardXXGen
import com.example.buynow.utils.Extensions.toast
import com.example.buynow.data.local.room.CartViewModel
import com.example.buynow.data.local.room.ProductEntity
import com.example.buynow.databinding.ActivityProductDetailsBinding
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator
import com.google.firebase.database.FirebaseDatabase
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.IOException

class ProductDetailsActivity : AppCompatActivity() {

    private var productIndex: Int = -1
    private lateinit var ProductFrom: String
    private var productId: String? = null

    private lateinit var cartViewModel: CartViewModel

    // Updated view components
    private lateinit var viewPagerProductImages: ViewPager2
    private lateinit var tabLayoutIndicator: TabLayout

    lateinit var backIv_ProfileFrag: ImageView
    lateinit var productName_ProductDetailsPage: TextView
    lateinit var productPrice_ProductDetailsPage: TextView
    lateinit var productBrand_ProductDetailsPage: TextView
    lateinit var productDes_ProductDetailsPage: TextView

    lateinit var RecomRecView_ProductDetailsPage: RecyclerView
    lateinit var newProductAdapter: ProductAdapter
    lateinit var newProduct: ArrayList<Product>

    lateinit var pName: String
    var qua: Int = 1
    var pPrice: Int = 0
    lateinit var pPid: String
    lateinit var pImage: String
    lateinit var cardNumber: String
    private lateinit var binding: ActivityProductDetailsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        binding = ActivityProductDetailsBinding.inflate(layoutInflater)
        setContentView(binding.root)

//        window?.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(v.paddingLeft, systemBars.top, v.paddingRight, v.paddingBottom)
            insets
        }

        productIndex = intent.getIntExtra("ProductIndex", -1)
        ProductFrom = intent.getStringExtra("ProductFrom").toString()
        productId = intent.getStringExtra("ProductId")

        initViews()

        cardNumber = GetDefCard()
        findViewById<TextView>(R.id.cardNumberProduct_Details).text =
            if (cardNumber.isEmpty()) "You Have No Cards" else cardXXGen(cardNumber)

        newProduct = arrayListOf()

        loadProductPriority()

        setupRecommendationRecyclerView()
        setRecData()

        backIv_ProfileFrag.setOnClickListener { onBackPressed() }

        findViewById<Button>(R.id.addToCart_ProductDetailsPage).setOnClickListener {
            showAddToCartBottomSheet()
        }

        findViewById<LinearLayout>(R.id.shippingAddress_productDetailsPage).setOnClickListener {
            startActivity(Intent(this, PaymentMethodActivity::class.java))
        }
    }

    private fun loadProductPriority() {
        if (!productId.isNullOrEmpty() && productId != "null") {
            val dbRef = FirebaseDatabase.getInstance().getReference("Products").child(productId!!)
            dbRef.get().addOnSuccessListener { snapshot ->
                val product = snapshot.getValue(Product::class.java)
                if (product != null) {
                    bindProductToUI(product)
                } else {
                    loadFromLocalJson()
                }
            }.addOnFailureListener {
                loadFromLocalJson()
            }
        } else {
            loadFromLocalJson()
        }
    }

    private fun loadFromLocalJson() {
        val fileJson = when (ProductFrom) {
            "Cover" -> "CoverProducts.json"
            "New" -> "NewProducts.json"
            else -> "NewProducts.json"
        }

        val jsonString = getJsonData(this, fileJson)
        if (jsonString != null) {
            val listType = object : TypeToken<List<Product>>() {}.type
            val products: List<Product> = Gson().fromJson(jsonString, listType)

            if (productIndex != -1 && productIndex < products.size) {
                bindProductToUI(products[productIndex])
            } else {
                toast("Product not found")
            }
        }
    }

    private fun bindProductToUI(product: Product) {
        // Prepare image list: use productImagesList or fallback to single productImage
        val images = if (product.productImagesList.isNotEmpty()) {
            product.productImagesList
        } else {
            listOf(product.productImage)
        }

        // Setup Carousel
        val carouselAdapter = ImageCarouselAdapter(images)
        viewPagerProductImages.adapter = carouselAdapter

        // Attach Dots Indicator
        TabLayoutMediator(tabLayoutIndicator, viewPagerProductImages) { _, _ -> }.attach()

        productName_ProductDetailsPage.text = product.productName
        productPrice_ProductDetailsPage.text = "$" + product.productPrice
        productBrand_ProductDetailsPage.text = product.productBrand
        productDes_ProductDetailsPage.text = product.productDes

        pName = product.productName
        pPrice = try { product.productPrice.toInt() } catch (e: Exception) { 0 }
        pPid = product.productId
        pImage = product.productImage
    }

    private fun initViews() {
        viewPagerProductImages = findViewById(R.id.viewPagerProductImages)
        tabLayoutIndicator = findViewById(R.id.tabLayoutIndicator)

        productName_ProductDetailsPage = findViewById(R.id.productName_ProductDetailsPage)
        productPrice_ProductDetailsPage = findViewById(R.id.productPrice_ProductDetailsPage)
        productBrand_ProductDetailsPage = findViewById(R.id.productBrand_ProductDetailsPage)
        productDes_ProductDetailsPage = findViewById(R.id.productDes_ProductDetailsPage)

        RecomRecView_ProductDetailsPage = findViewById(R.id.RecomRecView_ProductDetailsPage)
        backIv_ProfileFrag = findViewById(R.id.backIv_ProfileFrag)
    }

    // ... Rest of your existing functions (showAddToCartBottomSheet, setupRecommendationRecyclerView, setRecData, getJsonData) stay exactly the same ...

    private fun showAddToCartBottomSheet() {
        val bottomSheetDialog = BottomSheetDialog(this, R.style.BottomSheetDialogTheme)
        val bottomSheetView = layoutInflater.inflate(R.layout.fragment_add_to_bag, null)

        val quantityEt = bottomSheetView.findViewById<EditText>(R.id.quantityEtBottom)
        qua = 1
        quantityEt.setText(qua.toString())

        bottomSheetView.findViewById<View>(R.id.addToCart_BottomSheet).setOnClickListener {
            val finalQuantity = quantityEt.text.toString().toInt()
            val totalPrice = pPrice * finalQuantity

            cartViewModel = ViewModelProvider(this).get(CartViewModel::class.java)
            cartViewModel.insert(ProductEntity(pName, finalQuantity, totalPrice, pPid, pImage))

            toast("Added to Bag Successfully")
            bottomSheetDialog.dismiss()
        }

        bottomSheetView.findViewById<LinearLayout>(R.id.minusLayout).setOnClickListener {
            if (qua > 1) { qua--; quantityEt.setText(qua.toString()) }
        }
        bottomSheetView.findViewById<LinearLayout>(R.id.plusLayout).setOnClickListener {
            if (qua < 10) { qua++; quantityEt.setText(qua.toString()) }
        }

        bottomSheetDialog.setContentView(bottomSheetView)
        bottomSheetDialog.show()
    }

    private fun setupRecommendationRecyclerView() {
        RecomRecView_ProductDetailsPage.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        newProductAdapter = ProductAdapter(newProduct, this)
        RecomRecView_ProductDetailsPage.adapter = newProductAdapter
    }

    private fun setRecData() {
        val fileJson = if (ProductFrom == "Cover") "NewProducts.json" else "CoverProducts.json"
        val jsonString = getJsonData(this, fileJson) ?: return
        val products: List<Product> = Gson().fromJson(jsonString, object : TypeToken<List<Product>>() {}.type)

        newProduct.clear()
        products.take(9).forEach { newProduct.add(it) }
        newProductAdapter.notifyDataSetChanged()
    }

    private fun getJsonData(context: Context, fileName: String): String? {
        return try {
            context.assets.open(fileName).bufferedReader().use { it.readText() }
        } catch (e: IOException) {
            null
        }
    }
}