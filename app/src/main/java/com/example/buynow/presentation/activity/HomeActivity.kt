package com.example.buynow.presentation.activity

import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.buynow.R
import com.example.buynow.presentation.fragment.*
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.razorpay.PaymentResultListener

class HomeActivity : AppCompatActivity(), PaymentResultListener {

    private lateinit var bottomNavigationView: BottomNavigationView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        val toolbar: androidx.appcompat.widget.Toolbar = findViewById(R.id.toolbar)
        setSupportActionBar(toolbar)

        val mainLayout = findViewById<View>(R.id.main)
        ViewCompat.setOnApplyWindowInsetsListener(mainLayout) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0)
            insets
        }

        bottomNavigationView = findViewById(R.id.bottomNavigation)
        bottomNavigationView.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.homeMenu -> replaceFragment(HomeFragment())
                R.id.shopMenu -> replaceFragment(ShopFragment())
                R.id.orderFragment-> replaceFragment(OrderFragment())
                R.id.adminFragment-> replaceFragment(AdminFragment())

//                R.id.bagMenu -> replaceFragment(BagFragment())
//                R.id.videoFragment -> replaceFragment(AddTutorialFragment())
                R.id.profileMenu -> replaceFragment(ProfileFragment())
            }
            true
        }

        if (savedInstanceState == null) {
            bottomNavigationView.selectedItemId = R.id.homeMenu
        }
    }

    private fun replaceFragment(fragment: androidx.fragment.app.Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.nav_host_fragment, fragment)
            .setReorderingAllowed(true)
            .commit()
    }

    // Razorpay Success Callback
    override fun onPaymentSuccess(razorpayPaymentId: String?) {
        val fragment = supportFragmentManager.findFragmentById(R.id.nav_host_fragment)
        if (fragment is BagFragment) {
            fragment.onPaymentSuccess()
        }
        Toast.makeText(this, "Payment Successful: $razorpayPaymentId", Toast.LENGTH_SHORT).show()
    }

    // Razorpay Error Callback
    override fun onPaymentError(code: Int, response: String?) {
        Toast.makeText(this, "Payment Failed: $response", Toast.LENGTH_SHORT).show()
    }
}