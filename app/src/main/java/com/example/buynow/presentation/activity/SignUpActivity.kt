package com.example.buynow.presentation.activity

import android.app.ProgressDialog
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.buynow.R
import com.example.buynow.data.model.User
import com.example.buynow.utils.Extensions.toast
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class SignUpActivity : AppCompatActivity() {

    private lateinit var fullName: EditText
    private lateinit var emailEt: EditText
    private lateinit var passEt: EditText
    private lateinit var CpassEt: EditText
    private lateinit var progressDialog: ProgressDialog

    // Firebase References
    private val firebaseAuth: FirebaseAuth = FirebaseAuth.getInstance()
    private val firestoreRef = Firebase.firestore.collection("Users")
    private val realtimeRef = FirebaseDatabase.getInstance().getReference("Users")

    private val emailPattern = "[a-zA-Z0-9._-]+@[a-z]+\\.+[a-z]+"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_sign_up)

        initViews()
        textAutoCheck()

        findViewById<TextView>(R.id.signInTv_signUpPage).setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
        }

        findViewById<Button>(R.id.signUpBtn_signUpPage).setOnClickListener {
            checkInput()
        }
    }

    private fun initViews() {
        fullName = findViewById(R.id.nameEt_signUpPage)
        emailEt = findViewById(R.id.emailEt_signUpPage)
        passEt = findViewById(R.id.PassEt_signUpPage)
        CpassEt = findViewById(R.id.cPassEt_signUpPage)
        progressDialog = ProgressDialog(this)
    }

    private fun textAutoCheck() {
        val checkIcon = ContextCompat.getDrawable(applicationContext, R.drawable.ic_check)

        fullName.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable) {
                if (s.length >= 4) fullName.setCompoundDrawablesWithIntrinsicBounds(null, null, checkIcon, null)
                else fullName.setCompoundDrawablesWithIntrinsicBounds(null, null, null, null)
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        emailEt.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable) {
                if (s.toString().matches(emailPattern.toRegex())) emailEt.setCompoundDrawablesWithIntrinsicBounds(null, null, checkIcon, null)
                else emailEt.setCompoundDrawablesWithIntrinsicBounds(null, null, null, null)
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        passEt.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable) {
                if (s.length > 5) passEt.setCompoundDrawablesWithIntrinsicBounds(null, null, checkIcon, null)
                else passEt.setCompoundDrawablesWithIntrinsicBounds(null, null, null, null)
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        CpassEt.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable) {
                if (s.isNotEmpty() && s.toString() == passEt.text.toString()) CpassEt.setCompoundDrawablesWithIntrinsicBounds(null, null, checkIcon, null)
                else CpassEt.setCompoundDrawablesWithIntrinsicBounds(null, null, null, null)
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
    }

    private fun checkInput() {
        val name = fullName.text.toString().trim()
        val email = emailEt.text.toString().trim()
        val pass = passEt.text.toString().trim()
        val cPass = CpassEt.text.toString().trim()

        if (name.isEmpty()) { toast("Name can't be empty!"); return }
        if (!email.matches(emailPattern.toRegex())) { toast("Enter a valid email!"); return }
        if (pass.length < 6) { toast("Password must be at least 6 characters!"); return }
        if (pass != cPass) { toast("Passwords do not match!"); return }

        registerUser(email, pass, name)
    }

    private fun registerUser(email: String, pass: String, name: String) {
        progressDialog.apply {
            setTitle("Please Wait")
            setMessage("Creating Account...")
            show()
        }

        firebaseAuth.createUserWithEmailAndPassword(email, pass)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val uid = firebaseAuth.uid.toString()
                    // Initialize User object with empty strings for phone/address if not provided yet
                    val user = User(name, "", uid, email, "", "")
                    storeUserData(user)
                } else {
                    progressDialog.dismiss()
                    toast("Authentication failed: ${task.exception?.message}")
                }
            }
    }

    private fun storeUserData(user: User) = CoroutineScope(Dispatchers.IO).launch {
        try {
            val uid = user.userUid

            // Parallel save to Firestore and Realtime Database
            val firestoreTask = firestoreRef.document(uid).set(user)
            val realtimeTask = realtimeRef.child(uid).setValue(user)

            // Wait for both to finish
            firestoreTask.await()
            realtimeTask.await()

            withContext(Dispatchers.Main) {
                progressDialog.dismiss()
                toast("Account created successfully!")
                startActivity(Intent(this@SignUpActivity, HomeActivity::class.java))
                finish()
            }
        } catch (e: Exception) {
            withContext(Dispatchers.Main) {
                progressDialog.dismiss()
                toast("Error saving data: ${e.message}")
            }
        }
    }
}