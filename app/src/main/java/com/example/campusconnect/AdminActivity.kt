package com.example.campusconnect

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class AdminActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private val postList = ArrayList<Post>()
    private lateinit var adapter: AdminAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin)

        recyclerView = findViewById(R.id.adminRecyclerView)

        adapter = AdminAdapter(postList)
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        checkAdmin()
    }

    private fun checkAdmin() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid

        if (uid == null) {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        FirebaseFirestore.getInstance()
            .collection("users")
            .document(uid)
            .get()
            .addOnSuccessListener {

                if (it.getString("role") == "admin") {
                    loadPosts()
                } else {
                    Toast.makeText(this, "Not Admin", Toast.LENGTH_SHORT).show()
                    finish()
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error checking admin", Toast.LENGTH_SHORT).show()
            }
    }

    // 🔥 FIXED: REALTIME SNAPSHOT LISTENER
    private fun loadPosts() {

        FirebaseFirestore.getInstance()
            .collection("posts")
            .whereEqualTo("status", "pending")
            .addSnapshotListener { value, error ->

                if (error != null) {
                    Toast.makeText(this, "Failed to load posts", Toast.LENGTH_SHORT).show()
                    return@addSnapshotListener
                }

                postList.clear()

                for (doc in value!!) {

                    val text = doc.getString("text") ?: ""
                    val image = doc.getString("imageUrl") ?: ""
                    val userId = doc.getString("userId") ?: ""
                    val userName = doc.getString("userName") ?: ""

                    postList.add(Post(doc.id, text, image, userId, userName))
                }

                adapter.notifyDataSetChanged()
            }
    }
}