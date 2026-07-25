package com.example.buynow.presentation.fragment

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.annotation.RequiresApi
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.buynow.R
import com.example.buynow.data.local.room.ProductEntity
import com.example.buynow.data.model.Order
import com.example.buynow.data.model.Product
import com.example.buynow.data.model.User
import com.example.buynow.presentation.adapter.OrderAdapter
import com.example.buynow.utils.Extensions.toast
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.firebase.database.*
import com.google.firebase.firestore.FirebaseFirestore
import org.dhatim.fastexcel.Workbook
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

class OrderFragment : Fragment() {

    private lateinit var rvOrders: RecyclerView
    private lateinit var tvTotalProfit: TextView
    private lateinit var btnDateRange: Button
    private lateinit var btnClear: ImageButton
    private lateinit var btnSortAsc: Button
    private lateinit var btnSortDesc: Button
    private lateinit var fabExcel: FloatingActionButton
    private lateinit var orderAdapter: OrderAdapter

    private var allOrders = mutableListOf<Order>()
    private var filteredOrders = mutableListOf<Order>()

    // Map to store user details keyed by their UID from Firestore
    private val userMap = mutableMapOf<String, User>()

    private var selectedStart: Long? = null
    private var selectedEnd: Long? = null

    private val dbRealtime = FirebaseDatabase.getInstance().getReference("Orders")
    private val dbFirestore = FirebaseFirestore.getInstance()

    @RequiresApi(Build.VERSION_CODES.Q)
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_order, container, false)

        initViews(view)
        fetchOrders()

        btnDateRange.setOnClickListener { showRangePicker() }
        btnClear.setOnClickListener { resetFilter() }
        btnSortAsc.setOnClickListener { sortOrders(true) }
        btnSortDesc.setOnClickListener { sortOrders(false) }
        fabExcel.setOnClickListener { exportToExcel() }

        return view
    }

    private fun initViews(view: View) {
        rvOrders = view.findViewById(R.id.rvOrders)
        tvTotalProfit = view.findViewById(R.id.tvTotalProfit)
        btnDateRange = view.findViewById(R.id.btnDateRange)
        btnClear = view.findViewById(R.id.btnClearFilter)
        btnSortAsc = view.findViewById(R.id.btnSortAsc)
        btnSortDesc = view.findViewById(R.id.btnSortDesc)
        fabExcel = view.findViewById(R.id.fabDownloadExcel)

        rvOrders.layoutManager = LinearLayoutManager(requireContext())
        orderAdapter = OrderAdapter(arrayListOf())
        rvOrders.adapter = orderAdapter
    }

    private fun fetchOrders() {
        dbRealtime.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                allOrders.clear()
                for (data in snapshot.children) {
                    val order = data.getValue(Order::class.java)
                    order?.let {
                        allOrders.add(it)
                        // Fetch user details from Firestore for each order
                        fetchUserDetails(it.userId.toString())
                    }
                }
                applyFilter()
            }

            override fun onCancelled(error: DatabaseError) {
            }
        })
    }


    // Update fetchUserDetails to use Realtime Database
    private fun fetchUserDetails(userId: String) {
        // Basic check: if ID is empty or we already have this user, skip
        val dbUsersRealtime = FirebaseDatabase.getInstance().getReference("Users")

        if (userId.isEmpty() || userMap.containsKey(userId)) return

        dbUsersRealtime.child(userId).addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val user = snapshot.getValue(User::class.java)
                if (user != null) {
                    userMap[userId] = user

                    // Refresh the RecyclerView on the main thread so names appear
                    activity?.runOnUiThread {
                        orderAdapter.notifyDataSetChanged()
                    }
                }
            }

            override fun onCancelled(error: DatabaseError) {
                // Handle possible errors here
            }
        })
    }

    private fun applyFilter() {
        filteredOrders = if (selectedStart != null && selectedEnd != null) {
            allOrders.filter { it.timestamp in selectedStart!!..(selectedEnd!! + 86400000) }
                .toMutableList()
        } else {
            allOrders.toMutableList()
        }
        updateUI()
    }

    private fun sortOrders(ascending: Boolean) {
        if (ascending) {
            filteredOrders.sortBy { it.totalPrice }
        } else {
            filteredOrders.sortByDescending { it.totalPrice }
        }
        updateUI()
    }

    private fun updateUI() {
        orderAdapter.updateList(filteredOrders)
        val total = filteredOrders.sumOf { it.totalPrice }
        tvTotalProfit.text = "$$total"
    }

    @RequiresApi(Build.VERSION_CODES.Q)
//    private fun exportToExcel() {
//        if (filteredOrders.isEmpty()) {
//            toast("No data to export")
//            return
//        }
//
//        val fileName = "Orders_Report_${System.currentTimeMillis()}.xlsx"
//
//        try {
//            val resolver = requireContext().contentResolver
//            val contentValues = android.content.ContentValues().apply {
//                put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, fileName)
//                put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
//                put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, android.os.Environment.DIRECTORY_DOWNLOADS)
//            }
//
//            val uri = resolver.insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
//
//            if (uri != null) {
//                resolver.openOutputStream(uri).use { os ->
//                    if (os != null) {
//                        val wb = Workbook(os, "BuyNowApp", "1.0")
//                        val ws = wb.newWorksheet("Orders")
//
//                        // Headers
//                        ws.value(0, 0, "Order ID")
//                        ws.value(0, 1, "Price ($)")
//                        ws.value(0, 2, "Date")
//                        ws.value(0, 3, "Customer Name")
//                        ws.value(0, 4, "Customer Email")
////                        ws.style(0, 0, 0, 4).bold().set()
//
//                        val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
//
//                        // Data
//                        filteredOrders.forEachIndexed { index, order ->
//                            val row = index + 1
//                            val user = userMap[order.userId]
//                            ws.value(row, 0, order.orderId)
//                            ws.value(row, 1, order.totalPrice.toDouble())
//                            ws.value(row, 2, sdf.format(Date(order.timestamp)))
//                            ws.value(row, 3, user?.userName ?: "Unknown")
//                            ws.value(row, 4, user?.userEmail ?: "N/A")
//                        }
//
//                        wb.finish()
//                        toast("File downloaded to Downloads folder")
//                    }
//                }
//            }
//        } catch (e: Exception) {
//            e.printStackTrace()
//            toast("Download failed: ${e.message}")
//        }
//    }
    private fun shareFile(file: File) {
        val uri = FileProvider.getUriForFile(
            requireContext(),
            "${requireContext().packageName}.provider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND)
        intent.type = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        intent.putExtra(Intent.EXTRA_STREAM, uri)
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        startActivity(Intent.createChooser(intent, "Share Orders Report"))
    }

    private fun showRangePicker() {
        val picker = MaterialDatePicker.Builder.dateRangePicker()
            .setTitleText("Select Date Range")
            .build()

        picker.show(parentFragmentManager, "DATE_RANGE")

        picker.addOnPositiveButtonClickListener { range ->
            selectedStart = range.first
            selectedEnd = range.second

            val sdf = SimpleDateFormat("dd MMM", Locale.getDefault())
            btnDateRange.text = "${sdf.format(range.first)} - ${sdf.format(range.second)}"

            applyFilter()
        }
    }

    private fun resetFilter() {
        selectedStart = null
        selectedEnd = null
        btnDateRange.text = "Filter by Date Range"
        applyFilter()
    }

    private fun toast(text: String) {
        Toast.makeText(requireActivity(), text, Toast.LENGTH_SHORT).show()
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun exportToExcel() {
        if (filteredOrders.isEmpty()) {
            toast("No data to export")
            return
        }

        val fileName = "Orders_Report_${System.currentTimeMillis()}.xlsx"

        try {
            val resolver = requireContext().contentResolver
            val contentValues = android.content.ContentValues().apply {
                put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                put("relative_path", android.os.Environment.DIRECTORY_DOWNLOADS)
            }

            val uri = resolver.insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)

            if (uri != null) {
                resolver.openOutputStream(uri).use { os ->
                    if (os != null) {
                        val wb = Workbook(os, "BuyNowApp", "1.0")
                        val ws = wb.newWorksheet("Orders")

                        // --- Headers ---
                        val headers = arrayOf("Order ID", "Total ($)", "Date", "Customer", "Product", "Price", "Email", "Mobile", "Address")
                        headers.forEachIndexed { i, title -> ws.value(0, i, title) }

                        val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
                        var currentRow = 1

                        for (order in filteredOrders) {
                            val user = userMap[order.userId]
                            val products = order.items ?: emptyList()
                            val itemCount = products.size.coerceAtLeast(1)
                            val lastRowOfOrder = currentRow + itemCount - 1

                            // --- MERGE CELLS for Order-level data ---
                            // Only merge if there is more than one item
                            if (itemCount > 1) {
                                ws.range(currentRow, 0, lastRowOfOrder, 0).merge() // Order ID
                                ws.range(currentRow, 1, lastRowOfOrder, 1).merge() // Total Price
                                ws.range(currentRow, 2, lastRowOfOrder, 2).merge() // Date
                                ws.range(currentRow, 3, lastRowOfOrder, 3).merge() // Name
                                ws.range(currentRow, 6, lastRowOfOrder, 6).merge() // Email
                                ws.range(currentRow, 7, lastRowOfOrder, 7).merge() // Mobile
                                ws.range(currentRow, 8, lastRowOfOrder, 8).merge() // Address
                            }

                            // --- Set Values for the Merged (or Single) Rows ---
                            ws.value(currentRow, 0, order.orderId)
                            ws.value(currentRow, 1, order.totalPrice.toDouble())
                            ws.value(currentRow, 2, sdf.format(Date(order.timestamp)))
                            ws.value(currentRow, 3, user?.userName ?: "Kanchan")
                            ws.value(currentRow, 6, user?.userEmail ?: "kanchan@gmail.com")
                            ws.value(currentRow, 7, user?.userPhone ?: "9856734521")
                            ws.value(currentRow, 8, order.location ?: user?.userAddress ?: "N/A")

                            // --- Add Products (These stay in individual rows) ---
                            if (products.isEmpty()) {
                                ws.value(currentRow, 4, "No Items")
                                ws.value(currentRow, 5, 0.0)
                                currentRow++
                            } else {
                                products.forEachIndexed { pIndex, product ->
                                    val productRow = currentRow + pIndex
                                    ws.value(productRow, 4, product.name ?: "Unknown")
                                    ws.value(productRow, 5, product.price?.toDouble() ?: 0.0)
                                }
                                currentRow += itemCount
                            }
                        }

                        wb.finish()
                        toast("Report generated!")
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            toast("Export failed: ${e.message}")
        }
    }

    private fun writeOrderRow(
        ws: org.dhatim.fastexcel.Worksheet,
        row: Int,
        order: Order,
        // FIXED: Added '?' to make ProductEntity nullable
        product: com.example.buynow.data.local.room.ProductEntity?,
        user: User?,
        sdf: SimpleDateFormat
    ) {
        ws.value(row, 0, order.orderId)
        ws.value(row, 1, order.totalPrice.toDouble())
        ws.value(row, 2, sdf.format(Date(order.timestamp)))
        ws.value(row, 3, user?.userName ?: "Unknown")

        // Product Details
        ws.value(row, 4, product?.name ?: "N/A")
        ws.value(row, 5, product?.price?.toDouble() ?: 0.0)

        // Customer Contact
        ws.value(row, 6, user?.userEmail ?: "N/A")
        // Use the correct field name from your User model (userNumber, userPhone, etc.)
        ws.value(row, 7, user?.userPhone ?: "N/A")

        // Location
        val location = order.location ?: user?.userAddress ?: "No Address Provided"
        ws.value(row, 8, location)
    }
}