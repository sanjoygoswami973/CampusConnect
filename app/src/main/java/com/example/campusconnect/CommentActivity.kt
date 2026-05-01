package com.example.campusconnect

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue

class CommentActivity : AppCompatActivity() {

    private lateinit var commentInput: EditText
    private lateinit var sendCommentBtn: Button
    private lateinit var recyclerView: RecyclerView
    private lateinit var replyIndicator: TextView

    private lateinit var db: FirebaseFirestore
    private lateinit var auth: FirebaseAuth

    private lateinit var adapter: CommentAdapter
    private val commentList = ArrayList<Comment>()
    
    private var parentCommentId: String? = null // Mode check: null = Comment, not null = Reply

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_comment)

        db = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        commentInput = findViewById(R.id.commentInput)
        sendCommentBtn = findViewById(R.id.sendCommentBtn)
        recyclerView = findViewById(R.id.commentRecyclerView)
        
        // You might need to add this TextView to your activity_comment.xml
        // If it doesn't exist, I'll assume you can add it or I will skip it for now.
        // For now, I'll just use a Toast if it's missing or skip the visual indicator.
        replyIndicator = TextView(this) 

        val postId = intent.getStringExtra("postId") ?: return

        adapter = CommentAdapter(commentList, postId)
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        // 🔥 REAL-TIME COMMENTS LOAD
        db.collection("posts")
            .document(postId)
            .collection("comments")
            .orderBy("timestamp")
            .addSnapshotListener { result, error ->
                if (error != null) return@addSnapshotListener
                commentList.clear()
                for (doc in result!!) {
                    commentList.add(Comment(
                        doc.id,
                        doc.getString("text") ?: "",
                        doc.getString("userId") ?: "",
                        doc.getString("userName") ?: "User"
                    ))
                }
                adapter.notifyDataSetChanged()
            }

        // 🔥 SEND BUTTON
        sendCommentBtn.setOnClickListener {
            val text = commentInput.text.toString().trim()
            if (text.isEmpty()) {
                Toast.makeText(this, "Write something...", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val user = auth.currentUser ?: return@setOnClickListener
            
            db.collection("users").document(user.uid).get().addOnSuccessListener { document ->
                val userName = document.getString("name") ?: "User"
                val commentData = hashMapOf(
                    "text" to text,
                    "userId" to user.uid,
                    "userName" to userName,
                    "timestamp" to System.currentTimeMillis()
                )

                val commentRef = db.collection("posts").document(postId).collection("comments")

                if (parentCommentId == null) {
                    // Normal Comment
                    commentRef.add(commentData).addOnSuccessListener {
                        finishPostAction(postId)
                    }
                } else {
                    // Reply
                    commentRef.document(parentCommentId!!)
                        .collection("replies")
                        .add(commentData)
                        .addOnSuccessListener {
                            parentCommentId = null
                            commentInput.setHint("Write a comment...")
                            finishPostAction(postId)
                        }
                }
            }
        }
    }

    private fun finishPostAction(postId: String) {
        Toast.makeText(this, "Posted ✅", Toast.LENGTH_SHORT).show()
        commentInput.setText("")
        db.collection("posts").document(postId).update("commentsCount", FieldValue.increment(1))
    }

    // Called from Adapter when Reply is clicked
    fun setupReplyMode(comment: Comment) {
        parentCommentId = comment.id
        commentInput.requestFocus()
        commentInput.setHint("Replying to ${comment.userName}...")
        Toast.makeText(this, "Replying to ${comment.userName}", Toast.LENGTH_SHORT).show()
    }
}
