package com.example.buynow.data.model

import androidx.annotation.Keep
import com.google.firebase.database.PropertyName

@Keep // Prevents ProGuard from stripping this during release
data class Category(
    @get:PropertyName("Name")
    @set:PropertyName("Name")
    var Name: String = "", // Added default value to fix the no-arg constructor crash!

    @get:PropertyName("Image")
    @set:PropertyName("Image")
    var Image: String = ""
)