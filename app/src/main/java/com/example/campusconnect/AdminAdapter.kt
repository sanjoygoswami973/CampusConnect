package com.example.campusconnect

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.google.firebase.firestore.FirebaseFirestore

class AdminAdapter(private val postList: List<Post>) :
    RecyclerView.Adapter<AdminAdapter.AdminViewHolder>() {

    class AdminViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        val text: TextView = itemView.findViewById(R.id.adminText)
        val image: ImageView = itemView.findViewById(R.id.adminImage)
        val approveBtn: Button = itemView.findViewById(R.id.approveBtn)
        val rejectBtn: Button = itemView.findViewById(R.id.rejectBtn)

        // 🔥 NEW ADDED
        val userNameText: TextView = itemView.findViewById(R.id.adminUser)
        val profileImage: ImageView = itemView.findViewById(R.id.adminProfileImage)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AdminViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.admin_item, parent, false)
        return AdminViewHolder(view)
    }

    override fun onBindViewHolder(holder: AdminViewHolder, position: Int) {

        val post = postList[position]

        // Post text
        holder.text.text = post.text

        // Post image
        Glide.with(holder.itemView.context)
            .load(post.imageUrl)
            .into(holder.image)

        // 🔥 Username set
        holder.userNameText.text = post.userName

        // 🔥 Profile image from users collection
        FirebaseFirestore.getInstance()
            .collection("users")
            .document(post.userId)
            .get()
            .addOnSuccessListener {

                val imgUrl = it.getString("profileImage")

                if (!imgUrl.isNullOrEmpty()) {
                    Glide.with(holder.itemView.context)
                        .load(imgUrl)
                        .into(holder.profileImage)
                }
            }

        val db = FirebaseFirestore.getInstance()
        val postRef = db.collection("posts").document(post.id)

        // APPROVE
        holder.approveBtn.setOnClickListener {
            postRef.update("status", "approved")
                .addOnSuccessListener {
                    Toast.makeText(holder.itemView.context, "Approved ✅", Toast.LENGTH_SHORT).show()
                }
                .addOnFailureListener {
                    Toast.makeText(holder.itemView.context, "Failed ❌", Toast.LENGTH_SHORT).show()
                }
        }

        // REJECT
        holder.rejectBtn.setOnClickListener {
            postRef.delete()
                .addOnSuccessListener {
                    Toast.makeText(holder.itemView.context, "Deleted ❌", Toast.LENGTH_SHORT).show()
                }
                .addOnFailureListener {
                    Toast.makeText(holder.itemView.context, "Failed ❌", Toast.LENGTH_SHORT).show()
                }
        }
    }

    override fun getItemCount(): Int = postList.size
}