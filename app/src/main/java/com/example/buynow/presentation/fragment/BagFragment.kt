package com.example.buynow.presentation.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.airbnb.lottie.LottieAnimationView
import com.example.buynow.R
import com.example.buynow.data.local.room.CartViewModel
import com.example.buynow.data.local.room.ProductEntity
import com.example.buynow.data.model.Order
import com.example.buynow.presentation.adapter.CartAdapter
import com.example.buynow.presentation.adapter.CartItemClickAdapter
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.razorpay.Checkout
import org.json.JSONObject

class BagFragment : Fragment(), CartItemClickAdapter {

    private lateinit var cartRecView: RecyclerView
    private lateinit var cartAdapter: CartAdapter
    private lateinit var animationView: LottieAnimationView
    private lateinit var totalPriceBagFrag: TextView
    private lateinit var btnCheckOut: Button

    private var itemList: ArrayList<ProductEntity> = arrayListOf()
    private var sum: Int = 0

    // Temporary variables to store details while user is on Razorpay screen
    private var tempLocation: String = ""
    private var tempPhone: String = ""

    private lateinit var cartViewModel: CartViewModel
    private val auth = FirebaseAuth.getInstance()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_bag, container, false)

        // View Initialization
        cartRecView = view.findViewById(R.id.cartRecView)
        animationView = view.findViewById(R.id.animationViewCartPage)
        totalPriceBagFrag = view.findViewById(R.id.totalPriceBagFrag)
        val bottomCartLayout: LinearLayout = view.findViewById(R.id.bottomCartLayout)
        val emptyBagMsgLayout: LinearLayout = view.findViewById(R.id.emptyBagMsgLayout)
        val myBagText: TextView = view.findViewById(R.id.MybagText)
        btnCheckOut = view.findViewById(R.id.checkOut_BagPage)

        // Initial UI State
        animationView.playAnimation()
        animationView.loop(true)

        cartRecView.layoutManager = LinearLayoutManager(context)
        cartAdapter = CartAdapter(requireContext(), this)
        cartRecView.adapter = cartAdapter

        cartViewModel = ViewModelProvider(this).get(CartViewModel::class.java)

        cartViewModel.allproducts.observe(viewLifecycleOwner, Observer { list ->
            list?.let {
                cartAdapter.updateList(it)
                itemList.clear()
                itemList.addAll(it)

                sum = 0
                it.forEach { product -> sum += product.price }
                totalPriceBagFrag.text = "$$sum"
            }

            if (list.isNullOrEmpty()) {
                bottomCartLayout.visibility = View.GONE
                myBagText.visibility = View.GONE
                emptyBagMsgLayout.visibility = View.VISIBLE
                animationView.playAnimation()
            } else {
                emptyBagMsgLayout.visibility = View.GONE
                bottomCartLayout.visibility = View.VISIBLE
                myBagText.visibility = View.VISIBLE
                animationView.pauseAnimation()
            }
        })

        btnCheckOut.setOnClickListener {
            if (itemList.isNotEmpty()) {
                showCheckoutDialog()
            } else {
                Toast.makeText(context, "Bag is empty", Toast.LENGTH_SHORT).show()
            }
        }

        return view
    }

    private fun showCheckoutDialog() {
        val builder = AlertDialog.Builder(requireContext())
        val dialogView = layoutInflater.inflate(R.layout.dialog_checkout, null)

        val etLocation = dialogView.findViewById<EditText>(R.id.etLocation)
        val etPhone = dialogView.findViewById<EditText>(R.id.etPhone)
        val rgPayment = dialogView.findViewById<RadioGroup>(R.id.rgPaymentMethod)

        builder.setView(dialogView)
            .setTitle("Checkout Information")
            .setPositiveButton("Place Order") { _, _ ->
                tempLocation = etLocation.text.toString().trim()
                tempPhone = etPhone.text.toString().trim()
                val selectedId = rgPayment.checkedRadioButtonId

                if (tempLocation.isNotEmpty() && tempPhone.isNotEmpty()) {
                    if (selectedId == R.id.rbOnline) {
                        startPaymentGateway(tempLocation, tempPhone)
                    } else {
                        pushOrderToFirebase(tempLocation, tempPhone, isPaid = false)
                    }
                } else {
                    Toast.makeText(context, "Details are required", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Back", null)
            .show()
    }

    private fun startPaymentGateway(location: String, phone: String) {
        val checkout = Checkout()
        checkout.setKeyID("rzp_live_ILgsfZCZoFIKMb") // Replace with your Test Key

        try {
            val options = JSONObject()
            options.put("name", "BuyNow")
            options.put("description", "Order Payment")
            options.put("theme.color", "#F72585")
            options.put("currency", "INR")
            options.put("amount", (sum * 100)) // Razorpay expects amount in Paise
            options.put("prefill.contact", phone)
            options.put("prefill.email", auth.currentUser?.email)

            checkout.open(requireActivity(), options)
        } catch (e: Exception) {
            Toast.makeText(context, "Error in payment: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    // This function will be called by HomeActivity on payment success
    fun onPaymentSuccess() {
        pushOrderToFirebase(tempLocation, tempPhone, isPaid = true)
    }

    private fun pushOrderToFirebase(location: String, phone: String, isPaid: Boolean) {
        val database = FirebaseDatabase.getInstance().getReference("Orders")
        val orderId = database.push().key ?: System.currentTimeMillis().toString()

        val newOrder = Order(
            userId = auth.currentUser?.uid,
            orderId = orderId,
            location = location,
            phoneNumber = phone,
            totalPrice = sum,
            items = itemList,
            timestamp = System.currentTimeMillis(),
            paid = isPaid
        )

        database.child(orderId).setValue(newOrder)
            .addOnSuccessListener {
                Toast.makeText(context, "Order Successful!", Toast.LENGTH_LONG).show()
                // Clear the Room cart database

                for(item in itemList) {
                    cartViewModel.deleteCart(item)
                }

            }
            .addOnFailureListener {
                Toast.makeText(context, "Failed: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }

    override fun onItemDeleteClick(product: ProductEntity) {
        cartViewModel.deleteCart(product)
    }

    override fun onItemUpdateClick(product: ProductEntity) {
        cartViewModel.updateCart(product)
    }
}