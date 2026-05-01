package com.example.campusconnect

import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue

class PostAdapter(private val postList: List<Post>) :
    RecyclerView.Adapter<PostAdapter.PostViewHolder>() {

    class PostViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val postText: TextView = itemView.findViewById(R.id.postText)
        val postImage: ImageView = itemView.findViewById(R.id.postImage)
        val profileImage: ImageView = itemView.findViewById(R.id.profileImage)
        val likeBtn: Button = itemView.findViewById(R.id.likeBtn)
        val commentBtn: Button = itemView.findViewById(R.id.commentBtn)
        val likeCount: TextView = itemView.findViewById(R.id.likeCount)
        val commentCount: TextView = itemView.findViewById(R.id.commentCount)
        val postUser: TextView = itemView.findViewById(R.id.postUser)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PostViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.post_item, parent, false)
        return PostViewHolder(view)
    }

    override fun onBindViewHolder(holder: PostViewHolder, position: Int) {
        val post = postList[position]

        // 🔹 Text & Username
        holder.postText.text = post.text
        holder.postUser.text = post.userName

        // 🔹 Post Image
        Glide.with(holder.itemView.context)
            .load(post.imageUrl)
            .into(holder.postImage)

        // 🔹 Profile Image load (Updated for fresh fetch)
        Glide.with(holder.itemView.context)
            .clear(holder.profileImage) // Clear previous image
        holder.profileImage.setImageResource(R.drawable.ic_launcher_background) // Placeholder

        FirebaseFirestore.getInstance()
            .collection("users")
            .document(post.userId)
            .get()
            .addOnSuccessListener { document ->
                val imageUrl = document.getString("profileImage")
                if (!imageUrl.isNullOrEmpty()) {
                    Glide.with(holder.itemView.context)
                        .load(imageUrl)
                        .circleCrop()
                        .placeholder(R.drawable.ic_launcher_background)
                        .into(holder.profileImage)
                }
            }

        // 🔹 Like & Comment count
        holder.likeCount.text = "${post.likesCount} Likes"
        holder.commentCount.text = "${post.commentsCount} Comments"

        val db = FirebaseFirestore.getInstance()
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return

        val postRef = db.collection("posts").document(post.id)
        val likeRef = postRef.collection("likes").document(userId)

        // 🔥 Check already liked or not
        likeRef.get().addOnSuccessListener {
            if (it.exists()) {
                holder.likeBtn.text = "❤️ Liked"
            } else {
                holder.likeBtn.text = "🤍 Like"
            }
        }

        // 🔥 BEST LIKE SYSTEM
        holder.likeBtn.setOnClickListener {
            likeRef.get().addOnSuccessListener { doc ->
                if (doc.exists()) {
                    // ❌ Unlike
                    likeRef.delete()
                    postRef.update("likesCount", FieldValue.increment(-1))
                    holder.likeBtn.text = "🤍 Like"
                } else {
                    // ✅ Like
                    likeRef.set(hashMapOf("liked" to true))
                    postRef.update("likesCount", FieldValue.increment(1))
                    holder.likeBtn.text = "❤️ Liked"
                }
            }
        }

        // 🔹 Comment button
        holder.commentBtn.setOnClickListener {
            val intent = Intent(holder.itemView.context, CommentActivity::class.java)
            intent.putExtra("postId", post.id)
            holder.itemView.context.startActivity(intent)
        }
    }

    override fun getItemCount(): Int = postList.size
}
