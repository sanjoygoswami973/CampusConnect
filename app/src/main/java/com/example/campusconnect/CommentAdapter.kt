package com.example.campusconnect

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.google.firebase.firestore.FirebaseFirestore

class CommentAdapter(
    private val commentList: List<Comment>,
    private val postId: String
) : RecyclerView.Adapter<CommentAdapter.CommentViewHolder>() {

    class CommentViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val commentUser: TextView = itemView.findViewById(R.id.commentUser)
        val commentText: TextView = itemView.findViewById(R.id.commentText)
        val profileImage: ImageView = itemView.findViewById(R.id.commentProfileImage)
        val replyBtn: TextView = itemView.findViewById(R.id.replyBtn)
        val replyRecyclerView: RecyclerView = itemView.findViewById(R.id.replyRecyclerView)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CommentViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.comment_item, parent, false)
        return CommentViewHolder(view)
    }

    override fun onBindViewHolder(holder: CommentViewHolder, position: Int) {
        val comment = commentList[position]

        holder.commentText.text = comment.text
        holder.commentUser.text = comment.userName

        // Profile image load
        FirebaseFirestore.getInstance()
            .collection("users")
            .document(comment.userId)
            .get()
            .addOnSuccessListener {
                val imageUrl = it.getString("profileImage")
                if (!imageUrl.isNullOrEmpty()) {
                    Glide.with(holder.itemView.context)
                        .load(imageUrl)
                        .circleCrop()
                        .into(holder.profileImage)
                }
            }

        // Setup Reply mode in Activity
        holder.replyBtn.setOnClickListener {
            val context = holder.itemView.context
            if (context is CommentActivity) {
                context.setupReplyMode(comment)
            }
        }

        // Load Replies
        loadReplies(comment.id, holder.replyRecyclerView)
    }

    private fun loadReplies(commentId: String, recyclerView: RecyclerView) {
        val replyList = ArrayList<Comment>()
        val adapter = CommentAdapter(replyList, postId) // Reuse same adapter logic
        
        recyclerView.layoutManager = LinearLayoutManager(recyclerView.context)
        recyclerView.adapter = adapter

        FirebaseFirestore.getInstance()
            .collection("posts")
            .document(postId)
            .collection("comments")
            .document(commentId)
            .collection("replies")
            .orderBy("timestamp")
            .addSnapshotListener { value, error ->
                if (error != null) return@addSnapshotListener
                
                replyList.clear()
                for (doc in value!!) {
                    replyList.add(Comment(
                        doc.id,
                        doc.getString("text") ?: "",
                        doc.getString("userId") ?: "",
                        doc.getString("userName") ?: "User"
                    ))
                }
                
                if (replyList.isNotEmpty()) {
                    recyclerView.visibility = View.VISIBLE
                    adapter.notifyDataSetChanged()
                } else {
                    recyclerView.visibility = View.GONE
                }
            }
    }

    override fun getItemCount(): Int = commentList.size
}
