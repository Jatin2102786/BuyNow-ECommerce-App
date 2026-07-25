package com.example.buynow.presentation.fragment

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.doOnTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.buynow.R
import com.example.buynow.data.model.Tutorial
import com.example.buynow.databinding.FragmentAddTutorialBinding
import com.example.buynow.presentation.adapter.TutorialAdapter
import com.example.buynow.utils.AppwriteManager
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import kotlinx.coroutines.launch

class AddTutorialFragment : Fragment() {

    private var _binding: FragmentAddTutorialBinding? = null
    private val binding get() = _binding!!

    private lateinit var tutorialAdapter: TutorialAdapter
    private var allTutorials = mutableListOf<Tutorial>()
    private val dbRef = FirebaseDatabase.getInstance().getReference("Tutorials")

    private var selectedVideoUri: Uri? = null

    private val pickVideoLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { selectedVideoUri = it }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentAddTutorialBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Adjust for Status Bar
        ViewCompat.setOnApplyWindowInsetsListener(binding.tutorialRoot) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0)
            insets
        }

        setupRecyclerView()
        fetchTutorials()

        binding.fabAddTutorial.setOnClickListener { showAddTutorialDialog() }

        binding.etSearchTutorials.doOnTextChanged { text, _, _, _ ->
            filterTutorials(text.toString())
        }
    }

    private fun setupRecyclerView() {
        tutorialAdapter = TutorialAdapter(
            allTutorials,
            onDeleteClick = { tutorial -> confirmDelete(tutorial) },
            onItemClick = { tutorial -> playVideoExternally(tutorial.videoLink) }
        )
        binding.rvTutorials.layoutManager = LinearLayoutManager(requireContext())
        binding.rvTutorials.adapter = tutorialAdapter
    }

    private fun playVideoExternally(url: String) {
        if (url.isEmpty()) return
        try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(Uri.parse(url), "video/*")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
        } catch (e: Exception) {
            // Fallback to browser if no video player app is found
            val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            startActivity(browserIntent)
        }
    }

    private fun showAddTutorialDialog() {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_add_tutorial, null)
        val etName = dialogView.findViewById<EditText>(R.id.etTutName)
        val btnSelect = dialogView.findViewById<Button>(R.id.btnSelectVideo)

        selectedVideoUri = null

        btnSelect.setOnClickListener { pickVideoLauncher.launch("video/*") }

        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .setPositiveButton("Upload", null)
            .setNegativeButton("Cancel", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val name = etName.text.toString().trim()
                if (name.isNotEmpty() && selectedVideoUri != null) {
                    uploadTutorial(name, selectedVideoUri!!, dialog)
                } else {
                    Toast.makeText(context, "Title and Video are required", Toast.LENGTH_SHORT).show()
                }
            }
        }
        dialog.show()
    }

    private fun uploadTutorial(name: String, uri: Uri, dialog: AlertDialog) {
        val progressDialog = AlertDialog.Builder(requireContext())
            .setMessage("Uploading to Appwrite... Please wait.")
            .setCancelable(false)
            .show()

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val videoUrl = AppwriteManager.getInstance(requireContext()).uploadVideoFromUri(uri)
                val id = dbRef.push().key ?: ""
                val tutorial = Tutorial(id, name, videoUrl, System.currentTimeMillis(), FirebaseAuth.getInstance().currentUser?.uid ?: "")

                dbRef.child(id).setValue(tutorial).addOnSuccessListener {
                    progressDialog.dismiss()
                    dialog.dismiss()
                    Toast.makeText(context, "Tutorial Added!", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                progressDialog.dismiss()
                Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun fetchTutorials() {
        dbRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                allTutorials.clear()
                for (data in snapshot.children) {
                    val t = data.getValue(Tutorial::class.java)
                    t?.let { allTutorials.add(it) }
                }
                tutorialAdapter.updateList(allTutorials)
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun filterTutorials(query: String) {
        val filtered = allTutorials.filter { it.name.contains(query, ignoreCase = true) }
        tutorialAdapter.updateList(filtered.toMutableList())
    }

    private fun confirmDelete(tutorial: Tutorial) {
        AlertDialog.Builder(requireContext())
            .setTitle("Delete Tutorial")
            .setMessage("Remove ${tutorial.name}?")
            .setPositiveButton("Delete") { _, _ -> dbRef.child(tutorial.id).removeValue() }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}