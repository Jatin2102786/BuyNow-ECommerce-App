package com.example.buynow.presentation.activity

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.provider.MediaStore
import android.view.LayoutInflater
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.lifecycleScope
import com.example.buynow.R
import com.example.buynow.databinding.VisualPredictBinding
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.content
import kotlinx.coroutines.launch
import java.io.IOException

class VisualSearchActivity : AppCompatActivity() {

    private lateinit var uploadAPhotoBtn_visualSearch: Button
    private lateinit var takeAPhotoBtn_visualSearch: Button
    private var imgBitmap: Bitmap? = null

    private lateinit var bottomSheetDialog: BottomSheetDialog
    private lateinit var visualPredictBinding: VisualPredictBinding

    private val PICK_IMAGE_REQUEST = 71
    private var filePath: Uri? = null

    // Initialize Gemini Model
    // Ensure you have: implementation("com.google.ai.client.generativeai:generativeai:0.9.0") in build.gradle
    private val generativeModel = GenerativeModel(
        modelName = "gemini-pro-vision",
        apiKey = "AIzaSyADmKHLR2mBhUDFCuP_0rs-dac9_RGsqcs"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_visual_search)

        uploadAPhotoBtn_visualSearch = findViewById(R.id.uploadAPhotoBtn_visualSearch)
        takeAPhotoBtn_visualSearch = findViewById(R.id.takeAPhotoBtn_visualSearch)
        val backIv_visualAc: ImageView = findViewById(R.id.backIv_visualAc)

        backIv_visualAc.setOnClickListener { onBackPressed() }

        // Setup Bottom Sheet and Binding
        bottomSheetDialog = BottomSheetDialog(this, R.style.BottomSheetDialogTheme)
        visualPredictBinding = VisualPredictBinding.inflate(LayoutInflater.from(this))
        bottomSheetDialog.setContentView(visualPredictBinding.root)

        uploadAPhotoBtn_visualSearch.setBackgroundColor(Color.TRANSPARENT)

        uploadAPhotoBtn_visualSearch.setOnClickListener {
            val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
                type = "image/*"
            }
            startActivityForResult(intent, PICK_IMAGE_REQUEST)
        }

        takeAPhotoBtn_visualSearch.setOnClickListener {
            Toast.makeText(this, "Camera feature coming soon", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showAnalysisUI() {
        // Reset button state and visibility for a new search
        visualPredictBinding.searchBtnVisualPredict.text = "Search"
        visualPredictBinding.searchBtnVisualPredict.isEnabled = true

        visualPredictBinding.searchBtnVisualPredict.setOnClickListener {
            imgBitmap?.let { bitmap ->
                getStylingRecommendations(bitmap)
            } ?: Toast.makeText(this, "Please select an image first", Toast.LENGTH_SHORT).show()
        }

        bottomSheetDialog.show()
    }

    private fun getStylingRecommendations(bitmap: Bitmap) {
        val searchBtn = visualPredictBinding.searchBtnVisualPredict
        searchBtn.text = "Analyzing Style..."
        searchBtn.isEnabled = false

        lifecycleScope.launch {
            try {
                val stylingPrompt = """
                    Analyze this clothing item and provide:
                    1. Recommended Dressing Style (e.g., Casual, Streetwear, Formal).
                    2. Complementary Color Palette.
                    3. Best Occasions to wear this.
                    4. Specific Styling Tips (pants/shoes/accessories).
                    Keep the response concise and helpful.
                """.trimIndent()

                val response = generativeModel.generateContent(
                    content {
                        image(bitmap)
                        text(stylingPrompt)
                    }
                )

                val resultText = response.text ?: "No analysis available at the moment."

                // Show result in Alert Dialog
                showResultInAlertDialog(resultText)

            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(this@VisualSearchActivity, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                searchBtn.text = "Search"
                searchBtn.isEnabled = true
            }
        }
    }

    private fun showResultInAlertDialog(result: String) {
        // 1. Close the bottom sheet first
        bottomSheetDialog.dismiss()

        // 2. Create the Alert Dialog
        val builder = AlertDialog.Builder(this)
        builder.setTitle("Styling Advice")

        // Create a scrollable text view for the message
        val scrollView = ScrollView(this)
        val textView = TextView(this)
        textView.text = result
        textView.textSize = 16f
        textView.setPadding(60, 40, 60, 40)
        textView.setTextColor(Color.DKGRAY)

        scrollView.addView(textView)
        builder.setView(scrollView)

        builder.setPositiveButton("Got it") { dialog, _ ->
            dialog.dismiss()
        }

        val alertDialog = builder.create()
        alertDialog.show()

        // Customize the button color if needed
        alertDialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(resources.getColor(R.color.primary))
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == PICK_IMAGE_REQUEST && resultCode == Activity.RESULT_OK) {
            filePath = data?.data ?: return
            try {
                imgBitmap = MediaStore.Images.Media.getBitmap(this.contentResolver, filePath)
                visualPredictBinding.imageViewVisualPredict.setImageBitmap(imgBitmap)
                showAnalysisUI()
            } catch (e: IOException) {
                e.printStackTrace()
            }
        }
    }
}