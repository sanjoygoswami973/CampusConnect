package com.example.campusconnect

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.bumptech.glide.Glide
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class HomeActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private var imageUri: Uri? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        val profileImage = findViewById<ImageView>(R.id.profileImage)
        val adminBtn = findViewById<Button>(R.id.adminBtn)

        val uid = auth.currentUser?.uid

        // 🔥 ADMIN CHECK
        if (uid != null) {
            db.collection("users")
                .document(uid)
                .get()
                .addOnSuccessListener {

                    val role = it.getString("role")

                    if (role == "admin") {
                        adminBtn.visibility = View.VISIBLE
                    }
                }
        }

        // 🔥 IMAGE PICK
        profileImage.setOnClickListener {
            val intent = Intent(Intent.ACTION_GET_CONTENT)
            intent.type = "image/*"

            startActivityForResult(
                Intent.createChooser(intent, "Select Profile Image"),
                100
            )
        }

        // 🔥 LOAD PROFILE IMAGE
        if (uid != null) {
            db.collection("users")
                .document(uid)
                .get()
                .addOnSuccessListener {

                    val imageUrl = it.getString("profileImage")

                    if (!imageUrl.isNullOrEmpty()) {
                        Glide.with(this)
                            .load(imageUrl)
                            .circleCrop()
                            .into(profileImage)
                    }
                }
        }

        // 🔥 RecyclerView setup
        val recyclerView = findViewById<RecyclerView>(R.id.postRecyclerView)

        val postList = ArrayList<Post>()
        val adapter = PostAdapter(postList)

        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        // 🚀 REALTIME POSTS
        db.collection("posts")
            .whereEqualTo("status", "approved")
            .addSnapshotListener { value, error ->

                if (error != null) return@addSnapshotListener

                postList.clear()

                for (doc in value!!) {

                    val text = doc.getString("text") ?: ""
                    val imageUrl = doc.getString("imageUrl") ?: ""
                    val userId = doc.getString("userId") ?: ""
                    val userName = doc.getString("userName") ?: "User"

                    val likes = doc.getLong("likesCount") ?: 0
                    val comments = doc.getLong("commentsCount") ?: 0

                    postList.add(
                        Post(
                            doc.id,
                            text,
                            imageUrl,
                            userId,
                            userName,
                            likes.toInt(),
                            comments.toInt()
                        )
                    )
                }

                adapter.notifyDataSetChanged()
            }

        // UI
        val welcomeText = findViewById<TextView>(R.id.welcomeText)
        val logoutBtn = findViewById<Button>(R.id.logoutBtn)
        val addPostBtn = findViewById<Button>(R.id.addPostBtn)

        // Load name
        if (uid != null) {
            db.collection("users").document(uid)
                .get()
                .addOnSuccessListener {
                    val name = it.getString("name") ?: "User"
                    welcomeText.text = "Welcome $name"
                }
        }

        // Buttons
        addPostBtn.setOnClickListener {
            startActivity(Intent(this, AddPostActivity::class.java))
        }

        logoutBtn.setOnClickListener {
            auth.signOut()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }

    fun openAdmin(view: View) {
        startActivity(Intent(this, AdminActivity::class.java))
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == 100 && resultCode == Activity.RESULT_OK) {

            imageUri = data?.data

            val profileImage = findViewById<ImageView>(R.id.profileImage)
            // Show selected image immediately
            Glide.with(this).load(imageUri).circleCrop().into(profileImage)

            uploadImageToFirebase()
        }
    }

    private fun uploadImageToFirebase() {

        val filePath = FirebaseStorage.getInstance().reference
            .child("profileImages/${auth.currentUser?.uid}.jpg")

        imageUri?.let {

            filePath.putFile(it)
                .addOnSuccessListener {

                    filePath.downloadUrl.addOnSuccessListener { uri ->

                        db.collection("users")
                            .document(auth.currentUser!!.uid)
                            .update("profileImage", uri.toString())
                            .addOnSuccessListener {
                                // 🔥 REFRESH ADAPTER: This triggers re-fetching the profile image in PostAdapter
                                val recyclerView = findViewById<RecyclerView>(R.id.postRecyclerView)
                                recyclerView.adapter?.notifyDataSetChanged()
                                Toast.makeText(this, "Profile Updated", Toast.LENGTH_SHORT).show()
                            }
                    }
                }
        }
    }
}
