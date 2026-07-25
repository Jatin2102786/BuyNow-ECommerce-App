package com.example.buynow.presentation.fragment

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.buynow.R
import com.example.buynow.data.model.Order
import com.example.buynow.presentation.adapter.OrderAdapter
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

class UserOrderFragment : Fragment() {

    private lateinit var rvOrders: RecyclerView
    private lateinit var etSearch: EditText
    private lateinit var orderAdapter: OrderAdapter

    // Firebase Reference
    private val database = FirebaseDatabase.getInstance().getReference("Orders")
    private val auth = FirebaseAuth.getInstance()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_user_order, container, false)

        // Initialize Views
        rvOrders = view.findViewById(R.id.rvOrders)
        etSearch = view.findViewById(R.id.etSearchOrders)

        // Setup RecyclerView
        rvOrders.layoutManager = LinearLayoutManager(requireContext())
        orderAdapter = OrderAdapter(arrayListOf())
        rvOrders.adapter = orderAdapter

        fetchOrdersFromFirebase()
        setupSearchLogic()

        return view
    }

    private fun fetchOrdersFromFirebase() {
        val currentUserId = auth.currentUser?.uid ?: return

        // Filter orders belonging only to the current user
        database
            .orderByChild("userId").equalTo(currentUserId)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val orderList = mutableListOf<Order>()
                    for (data in snapshot.children) {
                        val order = data.getValue(Order::class.java)
                        order?.let { orderList.add(it) }
                    }
                    // Show newest orders at the top
                    orderAdapter.updateList(orderList.reversed())
                }

                override fun onCancelled(error: DatabaseError) {
                    // Handle error if needed
                }
            })
    }

    private fun setupSearchLogic() {
        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                orderAdapter.filter(s.toString())
            }

            override fun afterTextChanged(s: Editable?) {}
        })
    }
}