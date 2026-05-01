package com.example.campusconnect

import android.net.Uri
import android.os.Bundle
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import java.util.*

class AddPostActivity : AppCompatActivity() {

    private lateinit var imageView: ImageView
    private lateinit var postText: EditText
    private lateinit var selectBtn: Button
    private lateinit var postBtn: Button

    private var imageUri: Uri? = null

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var storage: FirebaseStorage

    private val imagePicker = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            imageUri = uri
            imageView.setImageURI(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_post)

        imageView = findViewById(R.id.imageView)
        postText = findViewById(R.id.postText)
        selectBtn = findViewById(R.id.selectImageBtn)
        postBtn = findViewById(R.id.postBtn)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()
        storage = FirebaseStorage.getInstance()

        // 🔽 Select image
        selectBtn.setOnClickListener {
            imagePicker.launch("image/*")
        }

        // 🔽 Upload post
        postBtn.setOnClickListener {

            val text = postText.text.toString().trim()

            if (text.isEmpty() || imageUri == null) {
                Toast.makeText(this, "Add text & image", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            uploadPost(text)
        }
    }

    private fun uploadPost(text: String) {

        val fileName = UUID.randomUUID().toString()
        val ref = storage.reference.child("post_images/$fileName")

        ref.putFile(imageUri!!)
            .addOnSuccessListener {

                ref.downloadUrl.addOnSuccessListener { uri ->

                    val user = auth.currentUser
                    val uid = user?.uid

                    if (uid == null) {
                        Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show()
                        return@addOnSuccessListener
                    }

                    // 🔥 Fetch user name
                    db.collection("users")
                        .document(uid)
                        .get()
                        .addOnSuccessListener { doc ->

                            val userName = doc.getString("name") ?: "User"

                            // 🔥 FINAL UPDATED MAP
                            val post = hashMapOf(
                                "text" to text,
                                "imageUrl" to uri.toString(),
                                "userId" to uid,
                                "userName" to userName,
                                "status" to "pending", // 🔥 MUST
                                "likesCount" to 0,
                                "commentsCount" to 0, // 🔥 NEW
                                "timestamp" to System.currentTimeMillis()
                            )

                            db.collection("posts")
                                .add(post)
                                .addOnSuccessListener {

                                    Toast.makeText(this, "Post Uploaded (Pending)", Toast.LENGTH_SHORT).show()
                                    finish()
                                }
                                .addOnFailureListener {
                                    Toast.makeText(this, "Database Error", Toast.LENGTH_SHORT).show()
                                }
                        }
                        .addOnFailureListener {
                            Toast.makeText(this, "Failed to fetch user data", Toast.LENGTH_SHORT).show()
                        }
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Upload Failed", Toast.LENGTH_SHORT).show()
            }
    }
}